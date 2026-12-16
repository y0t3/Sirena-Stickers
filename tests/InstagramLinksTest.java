package com.sirena.stickers;
import java.net.URL;
public class InstagramLinksTest {
    static void eq(String a,String b){if(!java.util.Objects.equals(a,b))throw new AssertionError(a+" != "+b);}
    public static void main(String[] args)throws Exception{
        eq(InstagramLinks.canonical(new URL("https://m.instagram.com/reel/AbC123_/?igsh=test")),"https://www.instagram.com/reel/AbC123_/");
        eq(InstagramLinks.canonical(new URL("https://www.instagram.com/user/p/xyz/")),"https://www.instagram.com/p/xyz/");
        eq(InstagramLinks.canonical(new URL("https://www.instagram.com/share/reel/xyz/")),null);
        eq(InstagramLinks.canonical(new URL("https://www.instagram.com/accounts/login/")),null);
        eq(InstagramLinks.canonical(new URL("https://www.instagram.com/reels/audio/")),null);
        eq(InstagramLinks.canonical(new URL("https://instagram.com.evil.example/p/xyz/")),null);
        if(!InstagramLinks.shared(new URL("https://www.instagram.com/share/reel/xyz/")))throw new AssertionError("share");
        if(InstagramLinks.shared(new URL("https://example.com/share/reel/xyz/")))throw new AssertionError("foreign share");
        System.out.println("Instagram URL tests OK");
    }
}
