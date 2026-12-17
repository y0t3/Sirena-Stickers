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
            and (f.get("vcodec") or "").lower().startswith(("avc", "h264")))

def audio(f):
    return direct(f) and (f.get("acodec") or "").lower().startswith(("mp4a", "aac"))

def instagram_mp4(f):
    # Metadata from Instagram's direct video_versions may omit codecs.
    # A fallback file is checked by Android before opening the editor.
    if not direct(f) or f.get("ext") != "mp4":
        return False
    vc = (f.get("vcodec") or "").lower()
    ac = (f.get("acodec") or "").lower()
    if vc not in ("", "unknown") and not vc.startswith(("avc", "h264")):
        return False
    if ac not in ("", "unknown", "none") and not ac.startswith(("mp4a", "aac")):
        return False
    w, h = f.get("width") or 0, f.get("height") or 0
    if w < 0 or h < 0:
        return False
    return True

def describe_formats(formats):
    # No source URLs, tokens or headers in the report.
    rows = []
    for f in formats[:8]:
        rows.append("{} {}x{} {} / {} {}{}".format(
            f.get("ext") or "?", f.get("width") or "?", f.get("height") or "?",
            f.get("vcodec") or "?", f.get("acodec") or "?",
            f.get("protocol") or "?", " protegido" if f.get("has_drm") else ""))
    return "; ".join(rows) or "sin formatos"

def choose_quality(formats, quality, original_rank):
    limit = {"fast": 480, "balanced": 720}.get(quality)
    if not limit:
        return max(formats, key=original_rank)
    def short(f):
        w, h = f.get("width") or 0, f.get("height") or 0
        return min(w, h) if w and h else (h or w)
    known = [f for f in formats if short(f) > 0]
    if not known:
        return max(formats, key=original_rank)
    under = [f for f in known if short(f) <= limit]
    if under:
        return max(under, key=lambda f: (short(f), f.get("tbr") or 0))
    # If the source has no lower rendition, choose the smallest available.
    return min(known, key=lambda f: (short(f), -(f.get("tbr") or 0)))


def select(info, quality="original"):
    if info.get("_type") in ("playlist", "multi_video") or info.get("is_live"):
        raise ValueError("Solo se admite un video individual, no emisiones ni listas.")
    if info.get("has_drm") or info.get("availability") in ("private", "premium_only", "subscriber_only", "needs_auth"):
        raise ValueError("El contenido requiere acceso autorizado por la plataforma.")
    duration = info.get("duration")
    formats = info.get("formats") or [info]
    instagram = (info.get("extractor_key") or info.get("extractor") or "").lower() == "instagram"
    fallback = False
    combined = [f for f in formats if video(f) and audio(f)]
    silent = [f for f in formats if video(f) and f.get("acodec") == "none"]
    separate = [f for f in formats if audio(f) and f.get("vcodec") == "none" and f.get("ext") in ("m4a", "mp4")]
    def rank(f):
        return (f.get("height") or 0, f.get("tbr") or 0)
    # For Instagram, preserve the normal route when it finds a complete file.
    # Otherwise consider progressive MP4s with missing metadata, regardless of orientation or size.
    progressive = [f for f in formats if instagram and instagram_mp4(f)
                   and (f.get("acodec") or "").lower() != "none"]
    def portrait_rank(f):
        w, h = f.get("width") or 0, f.get("height") or 0
        short = min(w,h) if w and h else 0
        return (bool(short), short, max(w,h), f.get("tbr") or 0)
    if combined:
        v = choose_quality(combined, quality, rank)
        a = None
    elif progressive:
        v = choose_quality(progressive, quality, portrait_rank)
        a = None
        fallback = True
    elif silent:
        v = choose_quality(silent, quality, rank)
        a = max(separate, key=lambda f: f.get("abr") or f.get("tbr") or 0) if separate else None
        if not a and any(f.get("acodec") not in (None, "none") for f in formats):
            raise ValueError("El audio disponible no es AAC directo compatible.")
    else:
        raise ValueError("No hay MP4 directo compatible. Formatos detectados: " + describe_formats(formats))
    return {"video": v["url"], "audio": a["url"] if a else "", "height": v.get("height") or 0, "width": v.get("width") or 0,
            "has_audio": bool(a or audio(v)), "duration": duration, "verify_tracks": fallback or max(v.get("width") or 0,v.get("height") or 0)>1920}

ALLOWED_EXTRACTORS = ["(?i)youtube", "(?i)instagram", "(?i)tiktok",
                      "(?i)facebook", "(?i)twitter", "(?i)reddit",
                      "(?i)vimeo", "(?i)giphy"]

def select_audio(info):
    if info.get("_type") in ("playlist", "multi_video") or info.get("is_live"):
        raise ValueError("Solo se admite contenido individual, no emisiones ni listas.")
    if info.get("has_drm") or info.get("availability") in ("private", "premium_only", "subscriber_only", "needs_auth"):
        raise ValueError("El contenido requiere acceso autorizado por la plataforma.")
    formats = info.get("formats") or [info]
    separate = [f for f in formats if audio(f) and f.get("vcodec") == "none" and f.get("ext") in ("m4a", "mp4")]
    combined = [f for f in formats if audio(f) and f.get("ext") == "mp4"]
    instagram = (info.get("extractor_key") or info.get("extractor") or "").lower() == "instagram"
    fallback = [f for f in formats if instagram and instagram_mp4(f) and f.get("acodec") != "none"]
    if separate:
        chosen = max(separate, key=lambda f: f.get("abr") or f.get("tbr") or 0)
    elif combined or fallback:
        chosen = min(combined or fallback, key=lambda f: (f.get("filesize") or f.get("filesize_approx") or float("inf"), f.get("height") or 0, f.get("tbr") or 0))
    else:
        raise ValueError("No hay una pista AAC/MP4 pública compatible.")
    return {"url": chosen["url"], "audio_only": chosen.get("vcodec") == "none"}

def resolve(url, audio_only=False, quality="balanced"):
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
        return json.dumps(select_audio(info) if audio_only else select(info, quality))

