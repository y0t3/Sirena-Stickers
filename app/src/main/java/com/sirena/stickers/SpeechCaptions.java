package com.sirena.stickers;

import android.content.Context;
import android.net.Uri;
import org.json.*;
import org.vosk.Model;
import org.vosk.Recognizer;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.zip.*;

/** Only the fixed public Spanish model is downloaded; recognition never uploads media. */
final class SpeechCaptions {
    static final String MODEL="vosk-model-small-es-0.42";
    static final String URL="https://alphacephei.com/vosk/models/"+MODEL+".zip";
    static final long MAX_DOWNLOAD=64L*1024*1024,MAX_EXPANDED=160L*1024*1024;
    record Request(Uri uri,int start,int sourceLength,float speed,int delay,int limit,TemporalMap temporal){
        Request(Uri uri,int start,int sourceLength,float speed,int delay,int limit){this(uri,start,sourceLength,speed,delay,limit,null);}
    }
    static File root(Context c){return new File(c.getNoBackupFilesDir(),"speech-models");}
    static final String[] REQUIRED={"am/final.mdl","conf/mfcc.conf","conf/model.conf","graph/HCLr.fst","graph/Gr.fst","graph/phones/word_boundary.int"};
    static boolean valid(File model){for(String name:REQUIRED){File f=new File(model,name);if(!f.isFile()||f.length()==0)return false;}return true;}
    static boolean installed(Context c){return valid(new File(root(c),MODEL));}
    static void cancel(AtomicBoolean stop)throws InterruptedIOException{if(stop.get()||Thread.currentThread().isInterrupted())throw new InterruptedIOException("Operación cancelada");}
    static synchronized File install(Context c,AtomicBoolean stop,Consumer<String> progress)throws Exception{
        File parent=root(c),model=new File(parent,MODEL);if(valid(model))return model;
        if(!parent.isDirectory()&&!parent.mkdirs())throw new IOException("No se pudo preparar la carpeta de subtítulos");
        if(parent.getUsableSpace()<MAX_EXPANDED+MAX_DOWNLOAD)throw new IOException("Liberá espacio para instalar el idioma español");
        File zip=File.createTempFile("spanish-", ".zip",parent),stage=new File(parent,"install-"+UUID.randomUUID());
        try{
            progress.accept("Descargando español · 0%");HttpURLConnection conn=(HttpURLConnection)new URL(URL).openConnection();
            conn.setConnectTimeout(15000);conn.setReadTimeout(15000);conn.setInstanceFollowRedirects(false);conn.setRequestProperty("Accept-Encoding","identity");
            try{
                int code=conn.getResponseCode();if(code!=200)throw new IOException("No se pudo descargar el idioma (HTTP "+code+")");
                long expected=conn.getContentLengthLong();if(expected>MAX_DOWNLOAD)throw new IOException("Modelo demasiado grande");
                try(InputStream in=conn.getInputStream();OutputStream out=new FileOutputStream(zip)){
                    byte[] b=new byte[65536];int n,last=-1;long total=0;
                    while((n=in.read(b))!=-1){cancel(stop);total+=n;if(total>MAX_DOWNLOAD)throw new IOException("Modelo demasiado grande");out.write(b,0,n);
                        int pct=expected>0?(int)(100*total/expected):(int)(total/(1024*1024));if(pct!=last){last=pct;progress.accept("Descargando español · "+pct+(expected>0?"%":" MB"));}}
                    if(expected>0&&total!=expected)throw new IOException("Descarga incompleta");
                }
            }finally{conn.disconnect();}
            progress.accept("Instalando español…");cancel(stop);
            if(!stage.mkdirs())throw new IOException("No se pudo instalar el idioma");
            long extracted=0;int entries=0;String prefix=stage.getCanonicalPath()+File.separator;
            try(ZipInputStream in=new ZipInputStream(new BufferedInputStream(new FileInputStream(zip)))){
                byte[] b=new byte[65536];ZipEntry e;
                while((e=in.getNextEntry())!=null){
                    cancel(stop);if(++entries>256)throw new IOException("Modelo inválido");
                    String name=e.getName();if(!name.equals(MODEL)&&!name.startsWith(MODEL+"/"))throw new IOException("Modelo inválido");
                    File f=new File(stage,name);if(!f.getCanonicalPath().startsWith(prefix))throw new IOException("Modelo inválido");
                    if(e.isDirectory()){if(!f.isDirectory()&&!f.mkdirs())throw new IOException("No se pudo instalar el idioma");}
                    else{File dir=f.getParentFile();if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("No se pudo instalar el idioma");try(OutputStream out=new FileOutputStream(f)){int n;while((n=in.read(b))!=-1){cancel(stop);extracted+=n;if(extracted>MAX_EXPANDED)throw new IOException("Modelo demasiado grande");out.write(b,0,n);}}}
                    in.closeEntry();
                }
            }
            File unpacked=new File(stage,MODEL);if(!valid(unpacked))throw new IOException("Modelo de español incompleto");cancel(stop);
            delete(model);if(!unpacked.renameTo(model))throw new IOException("No se pudo guardar el idioma");return model;
        }finally{zip.delete();delete(stage);}
    }
    static void delete(File f){if(f.isDirectory()){File[] files=f.listFiles();if(files!=null)for(File x:files)delete(x);}f.delete();}
    static void append(String json,List<CaptionTiming.Word> words)throws JSONException{
        JSONArray a=new JSONObject(json).optJSONArray("result");if(a==null)return;
        for(int i=0;i<a.length();i++){JSONObject w=a.getJSONObject(i);double start=w.optDouble("start",Double.NaN),end=w.optDouble("end",Double.NaN);
            if(Double.isFinite(start)&&Double.isFinite(end)&&start>=0&&end<=30)words.add(new CaptionTiming.Word((int)Math.round(start*1000),(int)Math.round(end*1000),w.optString("word")));}
    }
    static List<CaptionTiming.Cue> recognize(Context c,Request request,AtomicBoolean stop,Consumer<String> progress)throws Exception{
        cancel(stop);progress.accept("Leyendo audio original…");
        short[] input=StickerSound.decode(c,request.uri(),request.start(),request.sourceLength());
        if(request.temporal()!=null)input=request.temporal().audio(input,StickerSound.RATE,Math.min(9800,request.limit()));cancel(stop);
        short[] pcm=CaptionTiming.downsample48to16(input);File model=install(c,stop,progress);cancel(stop);
        progress.accept("Abriendo reconocimiento de español…");
        ArrayList<CaptionTiming.Word> words=new ArrayList<>();
        try(Model m=new Model(model.getAbsolutePath());Recognizer r=new Recognizer(m,16000)){
            r.setWords(true);short[] block=new short[1600];int last=-1;
            for(int offset=0;offset<pcm.length;offset+=block.length){
                cancel(stop);int n=Math.min(block.length,pcm.length-offset);System.arraycopy(pcm,offset,block,0,n);
                if(r.acceptWaveForm(block,n))append(r.getResult(),words);
                int pct=100*(offset+n)/pcm.length;if(pct/10!=last){last=pct/10;progress.accept("Reconociendo diálogo · "+pct+"%");}
            }
            cancel(stop);append(r.getFinalResult(),words);
        }
        return CaptionTiming.group(words,request.speed(),request.delay(),request.limit());
    }
}
