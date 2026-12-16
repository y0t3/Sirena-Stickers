"""Select standard, unencrypted HTTPS MP4/AAC files from public video metadata."""
import json
from urllib.parse import urlsplit

def direct(f):
    u = urlsplit(f.get("url") or "")
    return (u.scheme == "https" and u.hostname and not u.username and not u.password
            and f.get("protocol") == "https" and not f.get("has_drm")
            and not f.get("manifest_url"))

def video(f):
    return (direct(f) and f.get("ext") == "mp4"
            and (f.get("vcodec") or "").lower().startswith(("avc", "h264"))
            and 0 < (f.get("height") or 0) <= 720)

def audio(f):
    return direct(f) and (f.get("acodec") or "").lower().startswith(("mp4a", "aac"))

def select(info):
    if info.get("_type") in ("playlist", "multi_video") or info.get("is_live"):
        raise ValueError("Solo se admite un video individual, no emisiones ni listas.")
    if info.get("availability") in ("private", "premium_only", "subscriber_only", "needs_auth"):
        raise ValueError("El contenido requiere acceso autorizado por la plataforma.")
    duration = info.get("duration")
    if duration is not None and duration > 180:
        raise ValueError("Elegí un video de hasta 3 minutos para crear stickers.")
    formats = info.get("formats") or [info]
    combined = [f for f in formats if video(f) and audio(f)]
    silent = [f for f in formats if video(f) and f.get("acodec") == "none"]
    separate = [f for f in formats if audio(f) and f.get("vcodec") == "none" and f.get("ext") in ("m4a", "mp4")]
    def rank(f):
        return (f.get("height") or 0, f.get("tbr") or 0)
    if combined:
        v = max(combined, key=rank)
        a = None
    elif silent:
        v = max(silent, key=rank)
        a = max(separate, key=lambda f: f.get("abr") or f.get("tbr") or 0) if separate else None
        if not a and any(f.get("acodec") not in (None, "none") for f in formats):
            raise ValueError("El audio disponible no es AAC directo compatible.")
    else:
        raise ValueError("No hay MP4 H.264 directo compatible (hasta 720p).")
    limit = 50 * 1024 * 1024
    if sum((f.get("filesize") or f.get("filesize_approx") or 0) for f in (v, a) if f) > limit:
        raise ValueError("El archivo supera 50 MB.")
    return {"video": v["url"], "audio": a["url"] if a else "", "height": v["height"],
            "has_audio": bool(a or audio(v)), "duration": duration}

ALLOWED_EXTRACTORS = ["(?i)youtube", "(?i)instagram", "(?i)tiktok",
                      "(?i)facebook", "(?i)twitter", "(?i)reddit",
                      "(?i)vimeo", "(?i)giphy"]

def resolve(url):
    import yt_dlp
    # No accounts, cookies imported from browsers, proxy, DRM, or external JS.
    options = {"quiet": True, "no_warnings": True, "noplaylist": True,
               "extract_flat": "in_playlist", "skip_download": True,
               "socket_timeout": 15, "retries": 1, "extractor_retries": 1,
               "cachedir": False, "format": "best/bestvideo/bestaudio",
               "allowed_extractors": ALLOWED_EXTRACTORS,
               "js_runtimes": {}, "remote_components": set()}
    with yt_dlp.YoutubeDL(options) as ydl:
        try:
            info = ydl.extract_info(url, download=False)
        except yt_dlp.utils.DownloadError as exc:
            if "No suitable extractor found" in str(exc):
                raise ValueError("El motor no reconoce este tipo de enlace. Copiá el enlace directo a un video o reel individual.") from None
            raise
        if not info:
            raise ValueError("No se pudo analizar el video.")
        return json.dumps(select(info))
