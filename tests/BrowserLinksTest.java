package com.sirena.stickers;
public class BrowserLinksTest {
    static void ok(boolean x){if(!x)throw new AssertionError();}
    public static void main(String[] args){
        ok(BrowserLinks.address("youtube.com").equals("https://youtube.com"));
        ok(BrowserLinks.address("meme gato").equals("https://www.google.com/search?q=meme+gato"));
        ok(BrowserLinks.address("file:///etc/passwd")==null);
        ok(BrowserLinks.address("javascript:alert(1)")==null);
        ok(!BrowserLinks.https("https://user:pass@example.com/"));
        ok(!BrowserLinks.https("https://example.com:8080/"));
        ok(BrowserLinks.videoPage("https://m.youtube.com/watch?v=abcdefghijk"));
        ok(BrowserLinks.videoPage("https://m.youtube.com/watch?feature=share&v=abcdefghijk&x=1"));
        ok(!BrowserLinks.videoPage("https://youtube.com/"));
        ok(!BrowserLinks.videoPage("https://youtube.com.evil.example/watch?v=abcdefghijk"));
        ok(BrowserLinks.videoPage("https://www.instagram.com/reel/ABC123_/"));
        ok(!BrowserLinks.videoPage("https://www.instagram.com/share/reel/ABC123_/"));
        ok(!BrowserLinks.videoPage("https://www.instagram.com/reels/audio/"));
        ok(BrowserLinks.directVideo("https://example.com/clip.MP4?x=1"));
        ok(!BrowserLinks.directVideo("blob:https://example.com/123"));
        ok(BrowserLinks.startMs(14.25)==14250);
        ok(BrowserLinks.startMs(Double.NaN)==0);
        System.out.println("BrowserLinks tests OK");
    }
}
