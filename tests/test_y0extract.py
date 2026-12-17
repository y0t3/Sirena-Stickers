import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"app/src/main/python"))
from y0extract import select, ALLOWED_EXTRACTORS

def f(name, height=480, vcodec="avc1.64001f", acodec="mp4a.40.2", ext="mp4", **kwargs):
    return dict(url="https://example.com/"+name,protocol="https",height=height,vcodec=vcodec,acodec=acodec,ext=ext,**kwargs)

class SelectionTests(unittest.TestCase):
    def test_prefers_compatible_combined(self):
        result=select({"duration":10,"formats":[f("480"),f("1080",1080),f("720",720),f("drm",720,has_drm=True)]})
        self.assertEqual(result["video"],"https://example.com/1080")
        self.assertTrue(result["has_audio"])
        self.assertEqual(result["audio"],"")
    def test_separate(self):
        result=select({"formats":[f("v",acodec="none"),f("a",height=0,vcodec="none",ext="m4a")]})
        self.assertEqual(result["audio"],"https://example.com/a")
    def test_instagram_portrait(self):
        result=select({"extractor_key":"Instagram","formats":[f("1080portrait",1920,width=1080),f("720portrait",1280,width=720)]})
        self.assertEqual(result["video"],"https://example.com/1080portrait")
    def test_instagram_unknown_codecs(self):
        result=select({"extractor_key":"Instagram","formats":[f("unknown",1280,vcodec=None,acodec=None,width=720)]})
        self.assertTrue(result["verify_tracks"])
        self.assertFalse(result["has_audio"])
        result=select({"extractor_key":"Instagram","formats":[f("nodim",None,vcodec=None,acodec=None)]})
        self.assertEqual(result["height"],0)
    def test_instagram_fallback_still_rejects_protection(self):
        for fmt in [f("drm",1280,width=720,has_drm=True),f("manifest",1280,width=720,manifest_url="https://example.com/manifest"),f("hevc",1280,width=720,vcodec="hevc"),f("bad_audio",1280,width=720,acodec="opus")]:
            with self.assertRaises(ValueError):select({"extractor_key":"Instagram","formats":[fmt]})
        with self.assertRaises(ValueError):select({"extractor_key":"Instagram","has_drm":True,"formats":[f("v")]})
    def test_extractors_recognize_standard_urls(self):
        import yt_dlp
        with yt_dlp.YoutubeDL({"quiet": True, "allowed_extractors": ALLOWED_EXTRACTORS}) as ydl:
            # Test routing only; no request or download from either platform.
            self.assertTrue(ydl.get_info_extractor("Instagram").suitable("https://www.instagram.com/reel/AbC123_/"))
            self.assertTrue(ydl.get_info_extractor("Instagram").suitable("https://www.instagram.com/p/AbC123_/"))
            self.assertTrue(ydl.get_info_extractor("Youtube").suitable("https://www.youtube.com/watch?v=abcdefghijk"))
    def test_no_fixed_source_limits(self):
        result=select({"duration":3600,"formats":[f("4k",2160,width=3840,filesize=4*1024**3)]})
        self.assertEqual(result["video"],"https://example.com/4k")
        self.assertEqual(result["duration"],3600)
        self.assertTrue(result["verify_tracks"])
        result=select({"extractor_key":"Instagram","duration":360,"formats":[f("portrait",3840,width=2160,vcodec=None,acodec=None,filesize=200*1024**2)]})
        self.assertEqual(result["height"],3840)
        self.assertTrue(result["verify_tracks"])
    def test_quality_portrait_and_landscape(self):
        formats=[f("480",480,width=854),f("720",720,width=1280),f("1080",1080,width=1920)]
        for mode, name in [("fast","480"),("balanced","720"),("original","1080")]:
            self.assertTrue(select({"formats":formats},mode)["video"].endswith("/"+name))
        portrait=[f("480",854,width=480),f("720",1280,width=720),f("1080",1920,width=1080)]
        self.assertTrue(select({"formats":portrait},"balanced")["video"].endswith("/720"))
        self.assertTrue(select({"formats":portrait},"fast")["video"].endswith("/480"))
    def test_quality_fallback_and_separate(self):
        formats=[f("high",1080,width=1920),f("higher",2160,width=3840)]
        self.assertTrue(select({"formats":formats},"balanced")["video"].endswith("/high"))
        self.assertTrue(select({"formats":[f("unknown",None)]},"balanced")["video"].endswith("/unknown"))
        sep=[f("low",480,acodec="none"),f("high",1080,acodec="none"),f("a",0,vcodec="none",ext="m4a")]
        result=select({"formats":sep},"balanced")
        self.assertTrue(result["video"].endswith("/low"))
        self.assertTrue(result["audio"].endswith("/a"))
    def test_quality_instagram_fallback(self):
        formats=[f("high",1920,width=1080,vcodec=None,acodec=None),f("low",854,width=480,vcodec=None,acodec=None)]
        result=select({"extractor_key":"Instagram","formats":formats},"balanced")
        self.assertTrue(result["video"].endswith("/low"))
        self.assertTrue(result["verify_tracks"])
    def test_reject(self):
        for info in [{"is_live":True},{"_type":"playlist"},{"availability":"private"},{"formats":[f("encrypted",has_drm=True)]}]:
            with self.assertRaises(ValueError):select(info)
if __name__=="__main__":unittest.main()

# Audio-only selection: independent AAC wins; reject protected or live sources.
from y0extract import select_audio
_a={'url':'https://example.org/a.m4a','protocol':'https','ext':'m4a','vcodec':'none','acodec':'mp4a.40.2','abr':128}
_v={'url':'https://example.org/v.mp4','protocol':'https','ext':'mp4','vcodec':'avc1','acodec':'mp4a.40.2','height':720}
assert select_audio({'formats':[_v,_a]})['url']==_a['url']
assert select_audio({'formats':[_v]})['url']==_v['url']
for info in ({'formats':[_a],'is_live':True},{'formats':[_a],'has_drm':True},{'formats':[dict(_a,has_drm=True)]}):
    try: select_audio(info)
    except ValueError: pass
    else: raise AssertionError('Protected or live audio accepted')

