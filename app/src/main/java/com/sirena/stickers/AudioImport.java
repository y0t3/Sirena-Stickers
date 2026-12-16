package com.sirena.stickers;

import android.content.Context;
import android.media.*;
import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

final class AudioImport {
    static File root(Context c){File f=new File(c.getCacheDir(),"audio-import");f.mkdirs();return f;}
    static File file(Context c,String id)throws IOException{
        if(id==null||!id.matches("[a-f0-9]{32}\\.audio"))throw new IOException("Audio inválido");
        File f=new File(root(c),id);if(!f.isFile())throw new IOException("El audio temporal ya no está disponible");return f;
    }
    static File get(Context c,String raw,boolean advanced,String page,AtomicBoolean stop,AdvancedImport.Status status)throws Exception{
        String id=UUID.randomUUID().toString().replace("-","");
        File temp=new File(root(c),id+".tmp"),out=new File(root(c),id+".audio");
        boolean ok=false;
        try{
            if(advanced){String url=AdvancedImport.audioUrl(c,raw,stop,status);AdvancedImport.copy(url,raw,temp,stop,status,"Descargando audio");}
            else direct(raw,page,temp,stop,status);
            AdvancedImport.canceled(stop);status.update("Separando y comprobando audio…");
            separate(temp,out,stop);
            AdvancedImport.canceled(stop);ok=true;return out;
        }finally{temp.delete();if(!ok)out.delete();}
    }
    static void direct(String raw,String page,File temp,AtomicBoolean stop,AdvancedImport.Status status)throws Exception{
        URL u=LinkImport.check(raw);
        for(int i=0;i<=5;i++){
            AdvancedImport.canceled(stop);HttpURLConnection conn=(HttpURLConnection)u.openConnection();
            conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(15000);conn.setReadTimeout(20000);
            conn.setRequestProperty("Accept-Encoding","identity");conn.setRequestProperty("User-Agent","Y0sTick3r/1.7 (Android audio importer)");
            conn.setRequestProperty("Accept","audio/*,video/mp4,application/octet-stream;q=0.5");
            String ref=LinkImport.referrer(page,u);if(ref!=null)conn.setRequestProperty("Referer",ref);
            try{
                int code=conn.getResponseCode();
                if(code>=300&&code<400){String loc=conn.getHeaderField("Location");if(loc==null)throw new IOException("Redirección inválida");u=LinkImport.check(new URL(u,loc).toString());continue;}
                if(code!=200&&!(code==206&&conn.getHeaderField("Content-Range")!=null&&LinkImport.completeRange(conn.getHeaderField("Content-Range"))))throw new IOException("La fuente no permite obtener el audio (HTTP "+code+")");
                String mime=conn.getContentType();mime=mime==null?"":mime.toLowerCase(Locale.ROOT);
                if(!(mime.startsWith("audio/")||mime.startsWith("video/")||mime.startsWith("application/octet-stream")||BrowserLinks.directAudio(u.toString())||BrowserLinks.directVideo(u.toString()))||mime.contains("mpegurl")||mime.contains("dash+xml")||mime.contains("html"))
                    throw new IOException("Necesitás un archivo de audio/video directo o una publicación compatible.");
                try(InputStream in=conn.getInputStream()){ImportStorage.transfer(in,temp,conn.getContentLengthLong(),stop,status::update,"Descargando audio");}
                return;
            }finally{conn.disconnect();}
        }throw new IOException("Demasiadas redirecciones");
    }
    static void separate(File source,File out,AtomicBoolean stop)throws Exception{
        MediaExtractor e=new MediaExtractor();MediaMuxer mux=null;boolean started=false;
        try{
            e.setDataSource(source.getAbsolutePath());int track=-1;boolean hasVideo=false;
            for(int i=0;i<e.getTrackCount();i++){
                String mime=e.getTrackFormat(i).getString(MediaFormat.KEY_MIME);
                if(mime!=null&&mime.startsWith("video/"))hasVideo=true;
                if(track<0&&mime!=null&&mime.startsWith("audio/"))track=i;
            }
            if(track<0)throw new IOException("El archivo no contiene audio");
            MediaFormat format=e.getTrackFormat(track);e.selectTrack(track);
            if((e.getSampleFlags()&MediaExtractor.SAMPLE_FLAG_ENCRYPTED)!=0)throw new IOException("Audio protegido no compatible");
            if(!hasVideo){
                // Validate every sample's encryption flag before retaining the audio-only file.
                while(e.getSampleTime()>=0){AdvancedImport.canceled(stop);if((e.getSampleFlags()&MediaExtractor.SAMPLE_FLAG_ENCRYPTED)!=0)throw new IOException("Audio protegido");if(!e.advance())break;}
                if(!source.renameTo(out))throw new IOException("No se pudo guardar el audio");return;
            }
            if(!"audio/mp4a-latm".equals(format.getString(MediaFormat.KEY_MIME)))throw new IOException("La pista de este video no es AAC compatible");
            ImportStorage.check(out.getParentFile(),Math.addExact(source.length(),1024L*1024));
            mux=new MediaMuxer(out.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            int dest=mux.addTrack(format);mux.start();started=true;
            int max=format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)?format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE):65536;
            ByteBuffer buf=ByteBuffer.allocateDirect(Math.max(65536,Math.min(max,8*1024*1024)));
            MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();long first=e.getSampleTime();int count=0;
            while(e.getSampleTime()>=0){
                AdvancedImport.canceled(stop);if((e.getSampleFlags()&MediaExtractor.SAMPLE_FLAG_ENCRYPTED)!=0)throw new IOException("Audio protegido");
                buf.clear();int n=e.readSampleData(buf,0);if(n<0)break;if(n>buf.capacity())throw new IOException("Muestra de audio demasiado grande");
                info.set(0,n,Math.max(0,e.getSampleTime()-first),0);buf.position(0);buf.limit(n);mux.writeSampleData(dest,buf,info);count++;if(!e.advance())break;
            }
            if(count==0)throw new IOException("Audio vacío");
            mux.stop();started=false;
        }finally{if(mux!=null){if(started)try{mux.stop();}catch(Exception ignored){}mux.release();}e.release();}
    }
}
