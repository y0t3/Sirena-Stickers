package com.sirena.stickers;
import java.net.URL;
import java.util.Locale;
import java.util.regex.*;

final class InstagramLinks {
    private static final Pattern POST=Pattern.compile("^/(?:[A-Za-z0-9._]+/)?(p|reel|reels|tv)/([A-Za-z0-9_-]+)/?$");
    private static final Pattern SHARE=Pattern.compile("^/share/(?:[A-Za-z0-9_-]+/)?[A-Za-z0-9_-]+/?$");
    static boolean instagram(URL u){
        String h=u.getHost().toLowerCase(Locale.ROOT);
        return "https".equalsIgnoreCase(u.getProtocol())&&u.getUserInfo()==null
            &&(u.getPort()==-1||u.getPort()==443)
            &&(h.equals("instagram.com")||h.equals("www.instagram.com")||h.equals("m.instagram.com"));
    }
    static String canonical(URL u){
        if(!instagram(u)||u.getPath().startsWith("/share/"))return null;
        Matcher m=POST.matcher(u.getPath());
        if(!m.matches()||m.group(2).equals("audio"))return null;
        String kind=m.group(1).equals("reels")?"reel":m.group(1);
        return "https://www.instagram.com/"+kind+"/"+m.group(2)+"/";
    }
    static boolean shared(URL u){return instagram(u)&&SHARE.matcher(u.getPath()).matches();}
}
