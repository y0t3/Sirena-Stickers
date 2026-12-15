package com.sirena.stickers;

import android.content.Context;
import android.text.Html;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

final class LinkImport {
    static final long MAX_FILE=50L*1024*1024;
    static final int MAX_HTML=1024*1024;
    record Candidate(String label,String url,boolean video){}
    record Result(File file,List<Candidate> candidates){}
    static final Pattern LINK=Pattern.compile("https://[^\\s<>\"']+",Pattern.CASE_INSENSITIVE);
    static final Pattern TAG=Pattern.compile("<(meta|video|source|img|a)\\b([^>]{0,8192})>",Pattern.CASE_INSENSITIVE);
    static final Pattern ATTR=Pattern.compile("([\\w:-]+)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))");
    static String extract(String s){if(s==null)return "";Matcher m=LINK.matcher(s.trim());return m.find()?m.group():"";}
    static File root(Context c){File d=new File(c.getCacheDir(),"internet");d.mkdirs();return d;}
    static File file(Context c,String id)throws IOException{
        if(id==null||!id.matches("[a-f0-9]{32}\\.(png|jpg|gif|webp|mp4)"))throw new IOException("Archivo inválido");
        File f=new File(root(c),id);if(!f.isFile())throw new IOException("El archivo temporal ya no está disponible");return f;
    }
    static URL check(String raw)throws Exception{
        URL url=new URL(raw);
        if(!"https".equalsIgnoreCase(url.getProtocol())||url.getUserInfo()!=null||url.getHost().isEmpty())throw new IOException("Solo enlaces públicos HTTPS sin credenciales");
        // This importer is intended for public media, not local network services.
        for(InetAddress address:InetAddress.getAllByName(url.getHost())){
            byte[] ip=address.getAddress();
            boolean uniqueLocal=ip.length==16&&(ip[0]&0xfe)==0xfc;
            if(address.isAnyLocalAddress()||address.isLoopbackAddress()||address.isLinkLocalAddress()||address.isSiteLocalAddress()||address.isMulticastAddress()||uniqueLocal)throw new IOException("El enlace no es público");
        }
        return url;
    }
    static Result fetch(Context c,String raw,boolean allowPage,boolean videoOnly)throws Exception{
        File[] cached=root(c).listFiles();if(cached!=null)for(File f:cached)if(System.currentTimeMillis()-f.lastModified()>24L*60*60*1000)f.delete();
        URL url=check(raw);
        for(int redirects=0;redirects<=5;redirects++){
            HttpURLConnection conn=(HttpURLConnection)url.openConnection();
            conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(12000);conn.setReadTimeout(20000);conn.setRequestProperty("User-Agent","StickerLab/0.8 (Android media importer)");conn.setRequestProperty("Accept",videoOnly?"video/mp4,text/html;q=0.9,*/*;q=0.1":"video/mp4,image/*,text/html;q=0.8,*/*;q=0.1");
            try{
                int code=conn.getResponseCode();
                if(code>=300&&code<400){String loc=conn.getHeaderField("Location");if(loc==null)throw new IOException("Redirección inválida");url=check(new URL(url,loc).toString());continue;}
                if(code<200||code>=300)throw new IOException("El sitio no permite obtener el archivo (HTTP "+code+").");
                long length=conn.getContentLengthLong();if(length>MAX_FILE)throw new IOException("Archivo demasiado grande. Máximo 50 MB.");
                String mime=conn.getContentType();if(mime==null)mime="";
                try(BufferedInputStream in=new BufferedInputStream(conn.getInputStream())){
                    in.mark(128);byte[] head=new byte[32];int n=0,k;while(n<head.length&&(k=in.read(head,n,head.length-n))>0)n+=k;in.reset();
                    String ext=kind(head,n);
                    if(ext!=null){
                        if(videoOnly&&!ext.equals("mp4"))throw new IOException("El enlace devuelve una imagen o GIF, no un video MP4. Probá el enlace directo al video.");
                        String id=UUID.randomUUID().toString().replace("-","");File tmp=new File(root(c),id+".tmp"),dest=new File(root(c),id+"."+ext);
                        try{
                            try(OutputStream out=new FileOutputStream(tmp)){byte[] buf=new byte[65536];long total=0;while((k=in.read(buf))!=-1){total+=k;if(total>MAX_FILE)throw new IOException("Archivo demasiado grande. Máximo 50 MB.");out.write(buf,0,k);}}
                            if(!tmp.renameTo(dest))throw new IOException("No se pudo guardar el archivo temporal");return new Result(dest,Collections.emptyList());
                        }finally{tmp.delete();}
                    }
                    String prefix=new String(head,0,n,StandardCharsets.US_ASCII).trim().toLowerCase(Locale.ROOT);
                    if(allowPage&&(mime.toLowerCase(Locale.ROOT).contains("html")||prefix.startsWith("<!doctype")||prefix.startsWith("<html"))){
                        ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[8192];while(out.size()<MAX_HTML&&(k=in.read(buf,0,Math.min(buf.length,MAX_HTML-out.size())))>0)out.write(buf,0,k);
                        return new Result(null,parse(url,new String(out.toByteArray(),StandardCharsets.UTF_8),videoOnly));
                    }
                    throw new IOException("No es una imagen, GIF, WebP o video MP4 compatible. Probá un enlace directo.");
                }
            }finally{conn.disconnect();}
        }
        throw new IOException("Demasiadas redirecciones");
    }
    static String kind(byte[] h,int n){
        if(n>=12&&Workshop.tag(h,0,"RIFF")&&Workshop.tag(h,8,"WEBP"))return "webp";
        if(n>=6&&Workshop.tag(h,0,"GIF8"))return "gif";
        if(n>=8&&(h[0]&255)==137&&Workshop.tag(h,1,"PNG"))return "png";
        if(n>=3&&(h[0]&255)==255&&(h[1]&255)==216&&(h[2]&255)==255)return "jpg";
        if(n>=12&&Workshop.tag(h,4,"ftyp"))return "mp4";
        return null;
    }
    static void add(Map<String,Candidate> found,URL base,String raw,String label,boolean video){
        if(raw==null||raw.length()>4096)return;
        try{String value=Html.fromHtml(raw,Html.FROM_HTML_MODE_LEGACY).toString().trim();URL u=new URL(base,value);if(!"https".equalsIgnoreCase(u.getProtocol())||u.getUserInfo()!=null)return;String key=u.toString();if(found.size()<24)found.putIfAbsent(key,new Candidate(label,key,video));}catch(Exception ignored){}
    }
    static List<Candidate> parse(URL base,String html,boolean videoOnly){
        LinkedHashMap<String,Candidate> videos=new LinkedHashMap<>(),media=new LinkedHashMap<>(),images=new LinkedHashMap<>();Matcher tags=TAG.matcher(html);
        while(tags.find()){
            String tag=tags.group(1).toLowerCase(Locale.ROOT);Map<String,String> attrs=new HashMap<>();Matcher a=ATTR.matcher(tags.group(2));
            while(a.find()){String value=a.group(2)!=null?a.group(2):a.group(3)!=null?a.group(3):a.group(4);attrs.put(a.group(1).toLowerCase(Locale.ROOT),value);}
            if(tag.equals("meta")){
                String property=attrs.getOrDefault("property",attrs.getOrDefault("name","")).toLowerCase(Locale.ROOT);
                if(property.equals("og:video")||property.equals("og:video:url")||property.equals("og:video:secure_url")||property.equals("twitter:player:stream"))add(videos,base,attrs.get("content"),"Video de la página",true);
                else if(property.equals("og:image")||property.equals("og:image:url")||property.equals("og:image:secure_url")||property.equals("twitter:image"))add(images,base,attrs.get("content"),"Imagen de la página",false);
            }else if(tag.equals("video")||tag.equals("source")){
                String src=attrs.getOrDefault("src",attrs.getOrDefault("data-src",attrs.get("data-video-src"))),type=attrs.getOrDefault("type","");if(src!=null&&(tag.equals("video")||type.startsWith("video/")||src.toLowerCase(Locale.ROOT).matches(".*\\.mp4(?:[?#].*)?")))add(videos,base,src,"Video",true);
            }else if(tag.equals("img")){
                String src=attrs.getOrDefault("data-src",attrs.get("src"));if(src!=null&&src.toLowerCase(Locale.ROOT).matches(".*\\.(gif|webp)(?:[?#].*)?"))add(media,base,src,"GIF / WebP",false);else add(images,base,src,"Imagen",false);
            }else if(tag.equals("a")){
                String href=attrs.get("href");if(href!=null&&href.toLowerCase(Locale.ROOT).matches(".*\\.(mp4|gif|webp|png|jpe?g)(?:[?#].*)?")){boolean mp4=href.toLowerCase(Locale.ROOT).matches(".*\\.mp4(?:[?#].*)?");add(mp4?videos:media,base,href,mp4?"Video MP4":"Archivo enlazado",mp4);}
            }
        }
        // Public URLs exposed in structured data or inline page configuration.
        // Do not execute scripts, fetch manifests, or bypass protected players.
        String decoded=html.replace("\\/","/").replace("\\u0026","&").replace("\\u002F","/").replace("\\u002f","/").replace("&amp;","&");
        Matcher direct=Pattern.compile("https://[^\\s<>\"'\\\\]+?\\.mp4(?:\\?[^\\s<>\"'\\\\]*)?",Pattern.CASE_INSENSITIVE).matcher(decoded);
        LinkedHashMap<String,Candidate> explicit=new LinkedHashMap<>();
        while(direct.find()&&explicit.size()<12)add(explicit,base,direct.group(),"Video MP4 directo",true);
        LinkedHashMap<String,Candidate> ordered=new LinkedHashMap<>(explicit);
        for(Candidate candidate:videos.values())ordered.putIfAbsent(candidate.url(),candidate);
        if(!videoOnly){for(Candidate candidate:media.values())ordered.putIfAbsent(candidate.url(),candidate);for(Candidate candidate:images.values())ordered.putIfAbsent(candidate.url(),candidate);}
        ArrayList<Candidate> result=new ArrayList<>(ordered.values());return result.subList(0,Math.min(16,result.size()));
    }
}
