package com.sirena.stickers;

import android.content.Context;
import android.graphics.*;
import android.media.*;
import android.net.Uri;
import java.io.*;
import java.util.*;
import java.util.function.Consumer;

/** Assemble a private, editable source. No WhatsApp size compression at this stage. */
final class MontageRender {
    record Part(Uri uri,String title,int start,int length,boolean sound){}
    record Output(File image,File audio,int duration,int frames){}
    static Output create(Context c,List<Part> parts,Consumer<String> progress)throws Exception{
        int[] lengths=parts.stream().mapToInt(Part::length).toArray();
        int duration=MontageTiming.total(lengths);
        Runtime rt=Runtime.getRuntime();
        int capacity=VideoSamplePlan.capacity(rt.maxMemory()-(rt.totalMemory()-rt.freeMemory()),512,512);
        int[] budgets=MontageTiming.budgets(lengths,capacity);
        File image=null,audio=null;
        boolean done=false,hasSound=false;
        int offset=0,count=0;
        short[] pcm=new short[duration*48];
        ByteArrayOutputStream body=new ByteArrayOutputStream();
        Workshop.put(body,Workshop.vp8x(18,512,512));
        Workshop.put(body,Workshop.chunk("ANIM",new byte[6]));
        Bitmap canvas=Bitmap.createBitmap(512,512,Bitmap.Config.ARGB_8888);
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        Canvas draw=new Canvas(canvas);
        try{
            for(int j=0;j<parts.size();j++){
                if(Thread.currentThread().isInterrupted())throw new InterruptedException();
                Part p=parts.get(j);progress.accept("Uniendo clip "+(j+1)+" de "+parts.size()+"…");
                Workshop.Clip clip=Workshop.video(c,p.uri(),p.start(),p.length(),budgets[j]);
                try{
                    int[] intervals=clip.frames().stream().mapToInt(Workshop.Frame::ms).toArray();
                    int actual=Arrays.stream(intervals).sum();
                    if(actual!=p.length())throw new IOException("Cambió la duración del clip "+(j+1)+". Volvé a elegir su tramo.");
                    // Each segment keeps its own aspect ratio in a transparent square.
                    int[] times=FrameTiming.preserve(intervals);
                    for(int k=0;k<times.length;k++){
                        Bitmap frame=clip.frames().get(k).image();
                        float scale=512f/Math.max(frame.getWidth(),frame.getHeight());
                        float w=frame.getWidth()*scale,h=frame.getHeight()*scale;
                        canvas.eraseColor(Color.TRANSPARENT);
                        draw.drawBitmap(frame,null,new RectF((512-w)/2,(512-h)/2,(512+w)/2,(512+h)/2),paint);
                        ByteArrayOutputStream data=new ByteArrayOutputStream();
                        Workshop.number(data,0,6);Workshop.number(data,511,3);Workshop.number(data,511,3);
                        Workshop.number(data,times[k],3);data.write(2);
                        Workshop.put(data,Workshop.payload(Workshop.still(canvas,86)));
                        Workshop.put(body,Workshop.chunk("ANMF",data.toByteArray()));
                        if(body.size()>19*1024*1024)throw new IOException("El montaje es demasiado pesado. Probá tramos más cortos.");
                        count++;
                    }
                }finally{Workshop.release(clip);}
                if(p.sound()&&hasAudio(c,p.uri())){
                    progress.accept("Uniendo sonido · clip "+(j+1)+"…");
                    short[] samples;
                    try{samples=StickerSound.decode(c,p.uri(),p.start(),p.length());}
                    catch(IOException ex){
                        if("No hay audio en el tramo elegido".equals(ex.getMessage()))samples=null;
                        else throw new IOException("No se pudo leer el sonido del clip "+(j+1)+". Podés silenciarlo y reintentar.",ex);
                    }
                    if(samples!=null){MontageTiming.place(pcm,offset,p.length(),samples,StickerSound.RATE);hasSound=true;}
                }
                offset+=p.length();
            }
            byte[] bytes=Workshop.riff(body.toByteArray());
            int[] verified=WebpTiming.durations(bytes);
            if(verified.length!=count||Arrays.stream(verified).sum()!=duration)throw new IOException("No se pudo verificar la duración del montaje");
            image=File.createTempFile("montage-",".webp",c.getCacheDir());PackStore.write(image,bytes);
            if(hasSound){audio=File.createTempFile("montage-",".wav",c.getCacheDir());writeWav(audio,pcm);}
            done=true;
            return new Output(image,audio,duration,count);
        }finally{
            canvas.recycle();
            if(!done){if(image!=null)image.delete();if(audio!=null)audio.delete();}
        }
    }
    static boolean hasAudio(Context c,Uri uri)throws IOException{
        MediaExtractor e=new MediaExtractor();
        try{
            e.setDataSource(c,uri,null);
            for(int i=0;i<e.getTrackCount();i++){String mime=e.getTrackFormat(i).getString(MediaFormat.KEY_MIME);if(mime!=null&&mime.startsWith("audio/"))return true;}
            return false;
        }finally{e.release();}
    }
    static void writeWav(File file,short[] pcm)throws IOException{
        try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(file)))){
            int n=pcm.length*2,rate=StickerSound.RATE;
            out.writeBytes("RIFF");out.writeInt(Integer.reverseBytes(36+n));out.writeBytes("WAVEfmt ");
            out.writeInt(Integer.reverseBytes(16));out.writeShort(Short.reverseBytes((short)1));out.writeShort(Short.reverseBytes((short)1));
            out.writeInt(Integer.reverseBytes(rate));out.writeInt(Integer.reverseBytes(rate*2));
            out.writeShort(Short.reverseBytes((short)2));out.writeShort(Short.reverseBytes((short)16));
            out.writeBytes("data");out.writeInt(Integer.reverseBytes(n));
            for(short s:pcm)out.writeShort(Short.reverseBytes(s));
        }
    }
}
