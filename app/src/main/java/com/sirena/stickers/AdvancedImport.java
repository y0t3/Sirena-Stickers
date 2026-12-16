package com.sirena.stickers;
import android.content.Context;
import android.media.*;
import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

final class AdvancedImport {
    interface Status {void update(String text);}
    static final String[] SITES={"youtube.com","youtu.be","instagram.com","tiktok.com","facebook.com","fb.watch","x.com","twitter.com","reddit.com","redd.it","vimeo.com","giphy.com"};
    static boolean supported(String raw){
        try{URL u=new URL(raw);String h=u.getHost().toLowerCase(Locale.ROOT);if(!"https".equalsIgnoreCase(u.getProtocol())||u.getUserInfo()!=null)return false;for(String site:SITES)if(h.equals(site)||h.endsWith("."+site))return true;}catch(Exception ignored){}return false;
    }
    // Resolve ordinary public HTTPS redirects only, not login pages or protected content.
    static String normalizeInstagram(String raw,AtomicBoolean stop)throws Exception{
        URL u=new URL(raw);
        if(!InstagramLinks.instagram(u))return raw;
        String canonical=InstagramLinks.canonical(u);if(canonical!=null)return canonical;
        if(!InstagramLinks.shared(u))throw new IOException("Instagram: usá el enlace de un reel o publicación individual, no un perfil, historia o audio.");
        for(int i=0;i<5;i++){
            canceled(stop);u=LinkImport.check(u.toString());
            HttpURLConnection conn=(HttpURLConnection)u.openConnection();conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(12000);conn.setReadTimeout(12000);
            conn.setRequestProperty("User-Agent","Y0Sticker/1.2.1 (Android media importer)");
            try{
                int code=conn.getResponseCode();
                if(code<300||code>=400)throw new IOException("Instagram no devolvió una redirección pública al reel (HTTP "+code+"). Abrí el enlace en Instagram y copiá el enlace de la publicación.");
                String loc=conn.getHeaderField("Location");if(loc==null)throw new IOException("Instagram: redirección sin destino");
                URL next=new URL(u,loc);
                if(!InstagramLinks.instagram(next))throw new IOException("Instagram: el enlace compartido no lleva a una publicación pública.");
                canonical=InstagramLinks.canonical(next);if(canonical!=null)return canonical;
                if(!InstagramLinks.shared(next))throw new IOException("Instagram: el enlace requiere abrir la publicación o iniciar sesión. No se puede importar directamente.");
                u=next;
            }finally{conn.disconnect();}
        }
        throw new IOException("Instagram: demasiadas redirecciones. Copiá el enlace directo del reel.");
    }
    static void canceled(AtomicBoolean stop)throws IOException{if(stop.get())throw new IOException("Importación cancelada");}
    static File get(Context c,String raw,AtomicBoolean stop,Status status)throws Exception{
        if(!supported(raw))throw new IOException("El extractor experimental admite enlaces de plataformas conocidas. Para otras páginas usá el capturador clásico.");
        LinkImport.check(raw);canceled(stop);status.update("Comprobando enlace…");raw=normalizeInstagram(raw,stop);LinkImport.check(raw);canceled(stop);status.update("Analizando el video…");
        synchronized(AdvancedImport.class){if(!Python.isStarted())Python.start(new AndroidPlatform(c.getApplicationContext()));}
        JSONObject info=new JSONObject(Python.getInstance().getModule("y0extract").callAttr("resolve",raw).toString());
        canceled(stop);
        String id=UUID.randomUUID().toString().replace("-","");
        File v=new File(LinkImport.root(c),id+".video.tmp"),a=new File(LinkImport.root(c),id+".audio.tmp"),out=new File(LinkImport.root(c),id+".mp4");
        boolean ok=false;
        try{
            int h=info.optInt("height",0);status.update(h>0?"Descargando video · altura "+h+" px…":"Descargando video…");
            copy(info.getString("video"),raw,v,LinkImport.MAX_FILE,stop);
            String audio=info.optString("audio","");
            if(!audio.isEmpty()){
                status.update("Descargando pista de audio…");
                copy(audio,raw,a,LinkImport.MAX_FILE-v.length(),stop);
                canceled(stop);status.update("Uniendo video y sonido…");mux(v,a,out,stop);
            }else if(!v.renameTo(out))throw new IOException("No se pudo guardar el video");
            canceled(stop);if(out.length()>LinkImport.MAX_FILE)throw new IOException("El archivo supera 50 MB");
            LinkImport.validateVideo(out);
            if(info.optBoolean("verify_tracks")){status.update("Comprobando formato de Instagram…");verifyInstagramTracks(out,stop); }
            if(info.optBoolean("has_audio")&&!hasAudio(out))throw new IOException("El archivo no contiene la pista de audio esperada");
            MediaMetadataRetriever mm=new MediaMetadataRetriever();
            try{mm.setDataSource(out.getAbsolutePath());String d=mm.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);if(d!=null&&Long.parseLong(d)>180000)throw new IOException("El video supera los 3 minutos");}finally{try{mm.release();}catch(Exception ignored){}}
            ok=true;return out;
        }finally{v.delete();a.delete();if(!ok)out.delete();}
    }
    static void copy(String raw,String page,File dest,long limit,AtomicBoolean stop)throws Exception{
        if(limit<=0)throw new IOException("El archivo supera 50 MB");URL u=LinkImport.check(raw);
        for(int i=0;i<=5;i++){
            canceled(stop);HttpURLConnection conn=(HttpURLConnection)u.openConnection();conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(15000);conn.setReadTimeout(15000);
            conn.setRequestProperty("User-Agent","Y0Sticker/1.2 (Android media importer)");conn.setRequestProperty("Accept-Encoding","identity");String ref=LinkImport.referrer(page,u);if(ref!=null)conn.setRequestProperty("Referer",ref);
            try{int code=conn.getResponseCode();if(code>=300&&code<400){String loc=conn.getHeaderField("Location");if(loc==null)throw new IOException("Redirección inválida");u=LinkImport.check(new URL(u,loc).toString());continue;}
                if(code!=200&&!(code==206&&conn.getHeaderField("Content-Range")!=null&&LinkImport.completeRange(conn.getHeaderField("Content-Range"))))throw new IOException("La fuente no permite descargar el archivo (HTTP "+code+" · "+u.getHost()+")");
                long size=conn.getContentLengthLong();if(size>limit)throw new IOException("El archivo supera 50 MB");
                long count=0;try(InputStream in=conn.getInputStream();OutputStream out=new FileOutputStream(dest)){byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1){canceled(stop);count+=n;if(count>limit)throw new IOException("El archivo supera 50 MB");out.write(buf,0,n);}}
                if(count<12||size>=0&&size!=count)throw new IOException("Descarga incompleta");
                try(InputStream in=new FileInputStream(dest)){byte[] head=new byte[12];if(in.read(head)!=12||!Workshop.tag(head,4,"ftyp"))throw new IOException("La fuente no entregó un MP4/M4A compatible");}
                return;
            }finally{conn.disconnect();}
        }throw new IOException("Demasiadas redirecciones");
    }
    static void verifyInstagramTracks(File file,AtomicBoolean stop)throws Exception{
        MediaExtractor e=new MediaExtractor();
        try{
            e.setDataSource(file.getAbsolutePath());int vi=track(e,"video/avc");
            MediaFormat format=e.getTrackFormat(vi);int w=format.getInteger(MediaFormat.KEY_WIDTH),h=format.getInteger(MediaFormat.KEY_HEIGHT);
            if(w<1||h<1||Math.min(w,h)>1080||Math.max(w,h)>1920)throw new IOException("Instagram: dimensiones fuera de límite ("+w+" × "+h+")");
            for(int i=0;i<e.getTrackCount();i++){
                MediaFormat mf=e.getTrackFormat(i);String mime=mf.getString(MediaFormat.KEY_MIME);
                if(mime!=null&&mime.startsWith("audio/")&&!mime.equals("audio/mp4a-latm"))throw new IOException("Instagram: el audio no es AAC compatible");
                if(mime!=null&&(mime.startsWith("audio/")||mime.startsWith("video/"))){
                    e.selectTrack(i);try{if((e.getSampleFlags()&MediaExtractor.SAMPLE_FLAG_ENCRYPTED)!=0)throw new IOException("Contenido protegido no compatible");}finally{e.unselectTrack(i);}
                }
            }
        }finally{e.release();}
        canceled(stop);MediaMetadataRetriever mm=new MediaMetadataRetriever();
        try{
            mm.setDataSource(file.getAbsolutePath());
            android.graphics.Bitmap frame=mm.getScaledFrameAtTime(0,MediaMetadataRetriever.OPTION_CLOSEST_SYNC,128,128);
            if(frame==null)throw new IOException("Android no pudo decodificar el video de Instagram");
            frame.recycle();
        }finally{try{mm.release();}catch(Exception ignored){}}
    }
    static int track(MediaExtractor e,String kind)throws IOException{for(int i=0;i<e.getTrackCount();i++){String mime=e.getTrackFormat(i).getString(MediaFormat.KEY_MIME);if(mime!=null&&mime.equals(kind))return i;}throw new IOException("Pista incompatible: "+kind);}
    static boolean hasAudio(File file){MediaExtractor e=new MediaExtractor();try{e.setDataSource(file.getAbsolutePath());for(int i=0;i<e.getTrackCount();i++){String mime=e.getTrackFormat(i).getString(MediaFormat.KEY_MIME);if(mime!=null&&mime.startsWith("audio/"))return true;}}catch(Exception ignored){}finally{e.release();}return false;}
    static void mux(File v,File a,File out,AtomicBoolean stop)throws Exception{
        MediaExtractor ve=new MediaExtractor(),ae=new MediaExtractor();MediaMuxer mux=null;boolean started=false;
        try{ve.setDataSource(v.getAbsolutePath());ae.setDataSource(a.getAbsolutePath());int vi=track(ve,"video/avc"),ai=track(ae,"audio/mp4a-latm");MediaFormat vf=ve.getTrackFormat(vi),af=ae.getTrackFormat(ai);
            mux=new MediaMuxer(out.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            if(vf.containsKey(MediaFormat.KEY_ROTATION)){int rotation=vf.getInteger(MediaFormat.KEY_ROTATION);if(rotation==0||rotation==90||rotation==180||rotation==270)mux.setOrientationHint(rotation);}
            int vt=mux.addTrack(vf),at=mux.addTrack(af);ve.selectTrack(vi);ae.selectTrack(ai);mux.start();started=true;
            write(ve,mux,vt,stop);write(ae,mux,at,stop);mux.stop();started=false;
        }finally{ve.release();ae.release();if(mux!=null){if(started)try{mux.stop();}catch(Exception ignored){}mux.release();}}
    }
    static void write(MediaExtractor e,MediaMuxer mux,int track,AtomicBoolean stop)throws Exception{
        ByteBuffer buf=ByteBuffer.allocate(1024*1024);MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
        while(e.getSampleTrackIndex()>=0){canceled(stop);long size=e.getSampleSize();if(size<0)break;if(size>8*1024*1024)throw new IOException("Fotograma demasiado grande");if(size>buf.capacity())buf=ByteBuffer.allocate((int)size);buf.clear();int n=e.readSampleData(buf,0);if(n<0)break;
            long time=e.getSampleTime();int flags=e.getSampleFlags();if((flags&MediaExtractor.SAMPLE_FLAG_ENCRYPTED)!=0)throw new IOException("Contenido protegido no compatible");info.set(0,n,time,(flags&MediaExtractor.SAMPLE_FLAG_SYNC)!=0?MediaCodec.BUFFER_FLAG_KEY_FRAME:0);buf.position(0);buf.limit(n);mux.writeSampleData(track,buf,info);e.advance();
        }
    }
}
