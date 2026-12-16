package com.sirena.stickers;

import java.net.URI;
import java.net.URLEncoder;
import java.io.UnsupportedEncodingException;
import java.util.Locale;

final class BrowserLinks {
    static final String HOME="https://www.google.com/";
    static boolean https(String raw){
        try{
            URI u=new URI(raw);String h=u.getHost();
            return "https".equalsIgnoreCase(u.getScheme())&&h!=null&&!h.isEmpty()&&u.getUserInfo()==null
                &&(u.getPort()==-1||u.getPort()==443);
        }catch(Exception ignored){return false;}
    }
    static String address(String raw){
        String s=raw==null?"":raw.trim();
        if(s.isEmpty())return HOME;
        if(https(s))return s;
        if(s.matches("(?i)^[a-z][a-z0-9+.-]*://.*")||s.matches("(?i)^(javascript|intent|file|content|data|blob|http):.*"))return null;
        if(s.matches("(?i)^[a-z0-9-]+(?:\\.[a-z0-9-]+)+(?:[/?#].*)?$")&&https("https://"+s))return "https://"+s;
        try{return "https://www.google.com/search?q="+URLEncoder.encode(s,"UTF-8");}catch(UnsupportedEncodingException impossible){throw new AssertionError(impossible);}
    }
    static boolean host(String actual,String root){return actual.equals(root)||actual.endsWith("."+root);}
    static boolean videoPage(String raw){
        if(!https(raw))return false;
        URI u=URI.create(raw);String h=u.getHost().toLowerCase(Locale.ROOT),p=u.getPath()==null?"":u.getPath(),q=u.getRawQuery()==null?"":u.getRawQuery();
        if(host(h,"youtube.com"))return (p.equals("/watch")&&q.matches(".*(?:^|&)v=[A-Za-z0-9_-]{11}(?:&.*)?$"))||p.matches("/(?:shorts|live)/[A-Za-z0-9_-]{11}/?");
        if(host(h,"youtu.be"))return p.matches("/[A-Za-z0-9_-]{11}/?");
        if(host(h,"instagram.com"))return p.matches("/(?:[A-Za-z0-9._]+/)?(?:p|reel|reels|tv)/(?!audio(?:/|$))[A-Za-z0-9_-]+/?")&&!p.startsWith("/share/");
        if(host(h,"tiktok.com"))return p.matches("/@[^/]+/video/\\d+/?");
        if(host(h,"facebook.com"))return p.matches("/(?:[^/]+/)?(?:reel|videos)/\\d+/?")||(p.equals("/watch/")||p.equals("/watch"))&&q.matches(".*(?:^|&)v=\\d+(?:&.*)?$");
        if(host(h,"x.com")||host(h,"twitter.com"))return p.matches("/[^/]+/status/\\d+/?");
        if(host(h,"vimeo.com"))return p.matches("/\\d+/?");
        if(host(h,"reddit.com"))return p.matches("/r/[^/]+/comments/[^/]+(?:/.*)?");
        if(host(h,"giphy.com"))return p.startsWith("/gifs/");
        return false;
    }
    static boolean directVideo(String raw){return https(raw)&&URI.create(raw).getPath()!=null&&URI.create(raw).getPath().toLowerCase(Locale.ROOT).endsWith(".mp4");}
    static boolean directAudio(String raw){return https(raw)&&URI.create(raw).getPath()!=null&&URI.create(raw).getPath().toLowerCase(Locale.ROOT).matches(".*\\.(mp3|m4a|aac|wav|ogg|opus|flac|webm)");}
    static int startMs(double seconds){
        return !Double.isFinite(seconds)||seconds<0?0:(int)Math.min(Integer.MAX_VALUE-1000,Math.round(seconds*1000));
    }
}
