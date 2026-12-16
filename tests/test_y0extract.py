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
        self.assertEqual(result["video"],"https://example.com/720")
        self.assertTrue(result["has_audio"])
        self.assertEqual(result["audio"],"")
    def test_separate(self):
        result=select({"formats":[f("v",acodec="none"),f("a",height=0,vcodec="none",ext="m4a")]})
        self.assertEqual(result["audio"],"https://example.com/a")
    def test_extractors_recognize_standard_urls(self):
        import yt_dlp
        with yt_dlp.YoutubeDL({"quiet": True, "allowed_extractors": ALLOWED_EXTRACTORS}) as ydl:
            # Test routing only; no request or download from either platform.
            self.assertTrue(ydl.get_info_extractor("Instagram").suitable("https://www.instagram.com/reel/AbC123_/"))
            self.assertTrue(ydl.get_info_extractor("Instagram").suitable("https://www.instagram.com/p/AbC123_/"))
            self.assertTrue(ydl.get_info_extractor("Youtube").suitable("https://www.youtube.com/watch?v=abcdefghijk"))
    def test_reject(self):
        for info in [{"is_live":True},{"_type":"playlist"},{"availability":"private"},{"duration":181},{"formats":[f("encrypted",has_drm=True)]},{"formats":[f("big",filesize=51*1024*1024)]}]:
            with self.assertRaises(ValueError):select(info)
if __name__=="__main__":unittest.main()
