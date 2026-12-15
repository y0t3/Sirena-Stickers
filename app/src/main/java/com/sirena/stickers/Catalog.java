package com.sirena.stickers;
import android.content.Context;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
final class Catalog {
    static final String ROOT="https://api.github.com/repos/y0t3/Sirena-Stickers/contents/catalog/packs?ref=main";
    static final String RAW="https://raw.githubusercontent.com/y0t3/Sirena-Stickers/main/catalog/packs/";
    static final int MAX_ZIP=20*1024*1024;
    record Entry(String name,String url,String sha,long size,String id){}
    static byte[] download(String url,int max)throws Exception{
        URL u=new URL(url);
        if(!"https".equals(u.getProtocol())||!("api.github.com".equals(u.getHost())||"raw.githubusercontent.com".equals(u.getHost())))throw new IOException("Dirección no permitida");
        HttpURLConnection conn=(HttpURLConnection)u.openConnection();conn.setConnectTimeout(10000);conn.setReadTimeout(20000);
        conn.setInstanceFollowRedirects(false);conn.setRequestProperty("User-Agent","Sirena-Stickers/0.2.0");
        try{
            int code=conn.getResponseCode();if(code!=200)throw new IOException("GitHub respondió "+code);
            if(conn.getContentLengthLong()>max)throw new IOException("Archivo demasiado grande");
            try(InputStream in=conn.getInputStream()){return PackStore.read(in,max);}
        }finally{conn.disconnect();}
    }
    static List<Entry> list()throws Exception{
        JSONArray json=new JSONArray(new String(download(ROOT,1024*1024),StandardCharsets.UTF_8));List<Entry> out=new ArrayList<>();
        for(int i=0;i<json.length();i++){
            JSONObject j=json.getJSONObject(i);String file=j.optString("name"),sha=j.optString("sha");long size=j.optLong("size");
            if(!"file".equals(j.optString("type"))||!file.matches("[A-Za-z0-9_-]{1,100}\\.zip")||!sha.matches("[a-f0-9]{40}")||size<1||size>MAX_ZIP)continue;
            String name=file.substring(0,file.length()-4).replace('-',' ').replace('_',' ');
            String id=UUID.nameUUIDFromBytes(("catalog:"+file+":"+sha).getBytes(StandardCharsets.UTF_8)).toString().replace("-","");
            out.add(new Entry(name,RAW+file,sha,size,id));
        }
        out.sort(Comparator.comparing(Entry::name));return out;
    }
    static PackStore.Pack install(Context c,Entry e)throws Exception{
        byte[] zip=download(e.url(),MAX_ZIP);
        MessageDigest digest=MessageDigest.getInstance("SHA-1");digest.update(("blob "+zip.length+"\0").getBytes(StandardCharsets.UTF_8));byte[] h=digest.digest(zip);
        StringBuilder sha=new StringBuilder();for(byte b:h)sha.append(String.format(Locale.ROOT,"%02x",b&255));
        if(!e.sha().equals(sha.toString())||zip.length!=e.size())throw new IOException("La colección cambió; actualizá el catálogo");
        return PackStore.importZip(c,e.name(),new ByteArrayInputStream(zip),e.id());
    }
}
