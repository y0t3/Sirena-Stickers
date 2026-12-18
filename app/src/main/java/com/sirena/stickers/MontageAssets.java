package com.sirena.stickers;

import android.app.Activity;
import android.content.*;
import android.graphics.Bitmap;
import android.net.Uri;
import java.io.*;
import java.util.*;

/** Internal, temporary handoff from either editor. Never writes to the user's library. */
final class MontageAssets {
    static final String PICK="for_montage";
    static boolean picking(Activity a){return a.getIntent().getBooleanExtra(PICK,false);}
    static final int LIMIT=20*1024*1024;
    static File file(Context c,String id,String ext)throws IOException{
        if(id==null||!id.matches("[0-9a-f]{32}"))throw new IOException("Identificador de clip inválido");
        return new File(c.getCacheDir(),"part-"+id+"."+ext);
    }
    static void discard(Context c,String id){
        try{file(c,id,"webp").delete();file(c,id,"opus").delete();}catch(IOException ignored){}
    }
    static void appendFrame(ByteArrayOutputStream body,Bitmap image,int ms)throws Exception{
        if(image.getWidth()!=512||image.getHeight()!=512||ms<8)throw new IOException("Cuadro de montaje inválido");
        ByteArrayOutputStream data=new ByteArrayOutputStream();
        Workshop.number(data,0,6);Workshop.number(data,511,3);Workshop.number(data,511,3);
        Workshop.number(data,ms,3);data.write(2);
        Workshop.put(data,Workshop.payload(Workshop.still(image,86)));
        Workshop.put(body,Workshop.chunk("ANMF",data.toByteArray()));
        if(body.size()>LIMIT-12)throw new IOException("El montaje es demasiado pesado. Probá tramos más cortos.");
    }
    static byte[] intermediate(List<Workshop.Frame> frames)throws Exception{
        if(frames==null||frames.isEmpty())throw new IOException("Generá la vista previa del clip.");
        if(frames.size()==1)return Workshop.still(frames.get(0).image(),90);
        int[] times=FrameTiming.preserve(frames.stream().mapToInt(Workshop.Frame::ms).toArray());
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        Workshop.put(out,Workshop.vp8x(18,512,512));Workshop.put(out,Workshop.chunk("ANIM",new byte[6]));
        for(MotionSampling.Sample s:MotionSampling.plan(times,120)){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            appendFrame(out,frames.get(s.source()).image(),s.ms());
        }
        byte[] bytes=Workshop.riff(out.toByteArray());
        if(Arrays.stream(WebpTiming.durations(bytes)).sum()!=Workshop.duration(frames))throw new IOException("Duración del clip inválida");
        return bytes;
    }
    static void deliver(Activity a,String title,byte[] existing,List<Workshop.Frame> frames,byte[] audio)throws Exception{
        String id=DraftStore.newId();boolean success=false;
        try{
            byte[] b=existing!=null?existing:intermediate(frames);
            PackStore.write(file(a,id,"webp"),b);
            if(audio!=null){StickerSound.validate(audio);PackStore.write(file(a,id,"opus"),audio);}
            Intent result=new Intent().putExtra("part",id).putExtra("title",title);
            a.runOnUiThread(()->{
                if(a.isDestroyed()||a.isFinishing()){discard(a,id);return;}
                a.setResult(Activity.RESULT_OK,result);a.finish();
            });
            success=true;
        }finally{if(!success)discard(a,id);}
    }
    static byte[] read(Context c,Uri uri)throws IOException{
        try(InputStream in=c.getContentResolver().openInputStream(uri)){
            if(in==null)throw new IOException("No se pudo abrir el sticker.");
            return PackStore.read(in,LIMIT);
        }
    }
    static Workshop.Clip frames(Context c,Uri source,int start,int length,int side)throws Exception{
        byte[] data=read(c,source);
        int[] durations=WebpTiming.durations(data);
        if(durations.length==0){
            Workshop.Clip still=Workshop.webp(data,0,100,side);
            Bitmap image=still.frames().get(0).image();
            return new Workshop.Clip(Collections.singletonList(new Workshop.Frame(image,length)),image.getWidth(),image.getHeight());
        }
        if(start<0||length<=0||start+(long)length>Arrays.stream(durations).sum())throw new IOException("Revisá el recorte del sticker.");
        // Bound memory for unusually dense imports, while keeping normal exported clips exact.
        if(durations.length>160)return Workshop.webp(data,start,length);
        Runtime rt=Runtime.getRuntime();
        long room=rt.maxMemory()-(rt.totalMemory()-rt.freeMemory());
        int edge=Math.min(side,FrameTiming.previewSide(durations.length,room));
        if(side==512&&durations.length<=VideoSamplePlan.capacity(room,512,512))edge=512;
        return Workshop.webp(data,start,length,edge);
    }
}
