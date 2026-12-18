package com.sirena.stickers;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.media.*;
import android.net.Uri;
import android.os.SystemClock;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;

/** Decode once from the preceding sync frame, then sample using actual presentation timestamps.
 * The old retriever path remains available for codecs that cannot expose YUV images. */
final class VideoFrames {
    private VideoFrames(){}
    static int value(MediaFormat f,String key,int fallback){return f.containsKey(key)?f.getInteger(key):fallback;}
    static Workshop.Clip read(Context c,Uri uri,int startMs,int durationMs)throws Exception{return read(c,uri,startMs,durationMs,120);}
    static Workshop.Clip read(Context c,Uri uri,int startMs,int durationMs,int requested)throws Exception{
        MediaExtractor ex=new MediaExtractor();MediaCodec codec=null;
        boolean started=false,success=false;
        ArrayList<Workshop.Frame> frames=new ArrayList<>();
        try{
            ex.setDataSource(c,uri,null);
            MediaFormat format=null;String mime=null;int track=-1;
            for(int i=0;i<ex.getTrackCount();i++){
                MediaFormat f=ex.getTrackFormat(i);String m=f.getString(MediaFormat.KEY_MIME);
                if(m!=null&&m.startsWith("video/")){format=f;mime=m;track=i;break;}
            }
            if(format==null)throw new IOException("No hay pista de video");
            int rotation=value(format,MediaFormat.KEY_ROTATION,0);
            int transfer=value(format,MediaFormat.KEY_COLOR_TRANSFER,0);
            if(transfer==MediaFormat.COLOR_TRANSFER_ST2084||transfer==MediaFormat.COLOR_TRANSFER_HLG)throw new IOException("Video HDR: usar decodificador del sistema");
            int w=format.getInteger(MediaFormat.KEY_WIDTH),h=format.getInteger(MediaFormat.KEY_HEIGHT);
            if(w<1||h<1)throw new IOException("Tamaño de video inválido");
            float scale=Math.min(1f,Workshop.SIZE/(float)Math.max(w,h));
            Runtime rt=Runtime.getRuntime();
            int max=VideoSamplePlan.capacity(rt.maxMemory()-(rt.totalMemory()-rt.freeMemory()),Math.round(w*scale),Math.round(h*scale));
            VideoSamplePlan plan=new VideoSamplePlan(startMs,durationMs,Math.min(max,requested),42);
            ex.selectTrack(track);ex.seekTo(startMs*1000L,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
            format.setInteger(MediaFormat.KEY_ROTATION,0);
            format.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
            codec=MediaCodec.createDecoderByType(mime);
            codec.configure(format,null,null,0);codec.start();started=true;
            MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
            boolean inputDone=false,end=false;
            int held=-1;long heldPts=Long.MIN_VALUE;
            MediaFormat colors=format;
            long progress=SystemClock.elapsedRealtime(),deadline=progress+45000;
            while(!end&&!plan.done()){
                if(Thread.currentThread().isInterrupted())throw new InterruptedException();
                long now=SystemClock.elapsedRealtime();
                if(now>deadline||now-progress>4000)throw new IOException("El decodificador no avanzó");
                if(!inputDone){
                    int in=codec.dequeueInputBuffer(0);
                    if(in>=0){
                        ByteBuffer b=codec.getInputBuffer(in);
                        if(b==null)throw new IOException("Entrada de video no disponible");
                        b.clear();int n=ex.readSampleData(b,0);
                        if(n<0){codec.queueInputBuffer(in,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);inputDone=true;}
                        else{
                            if((ex.getSampleFlags()&MediaExtractor.SAMPLE_FLAG_ENCRYPTED)!=0)throw new IOException("Video protegido");
                            codec.queueInputBuffer(in,0,n,ex.getSampleTime(),0);ex.advance();
                        }
                    }
                }
                int out=codec.dequeueOutputBuffer(info,10000);
                if(out==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){colors=codec.getOutputFormat();continue;}
                if(out<0)continue;
                progress=SystemClock.elapsedRealtime();
                end=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;
                if(info.size<=0||(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)!=0){codec.releaseOutputBuffer(out,false);continue;}
                long pts=info.presentationTimeUs;
                if(held>=0){
                    if(pts<heldPts)throw new IOException("Fotogramas fuera de orden");
                    int ms=plan.before(pts);
                    if(ms>0)frames.add(new Workshop.Frame(bitmap(codec,held,colors,rotation),ms));
                    codec.releaseOutputBuffer(held,false);
                }
                held=out;heldPts=pts;
            }
            if(held>=0){
                int ms=plan.finish();
                if(ms>0)frames.add(new Workshop.Frame(bitmap(codec,held,colors,rotation),ms));
                codec.releaseOutputBuffer(held,false);
            }
            if(frames.isEmpty()||Workshop.duration(frames)!=durationMs)throw new IOException("No se pudo reconstruir el tiempo del video");
            // A genuinely low-rate clip may have one sampled frame. Keep it animated so speed/audio/trim retain their meaning.
            if(frames.size()==1&&durationMs>=200){
                Workshop.Frame f=frames.get(0);Bitmap copy=f.image().copy(Bitmap.Config.ARGB_8888,false);
                frames.set(0,new Workshop.Frame(f.image(),durationMs/2));frames.add(new Workshop.Frame(copy,durationMs-durationMs/2));
            }
            success=true;Bitmap first=frames.get(0).image();return new Workshop.Clip(frames,first.getWidth(),first.getHeight());
        }finally{
            if(!success)for(Workshop.Frame f:frames)f.image().recycle();
            if(codec!=null){if(started)try{codec.stop();}catch(Exception ignored){}try{codec.release();}catch(Exception ignored){}}
            ex.release();
        }
    }
    private static Bitmap bitmap(MediaCodec codec,int index,MediaFormat f,int rotation)throws IOException{
        Image image=codec.getOutputImage(index);
        if(image==null)throw new IOException("El decodificador no ofrece imágenes YUV");
        try{
            if(image.getFormat()!=ImageFormat.YUV_420_888||image.getPlanes().length!=3)throw new IOException("Formato de color no compatible");
            Rect crop=image.getCropRect();int sw=crop.width(),sh=crop.height();
            if(sw<=0||sh<=0)throw new IOException("Imagen vacía");
            float scale=Math.min(1f,Workshop.SIZE/(float)Math.max(sw,sh));
            int w=Math.max(1,Math.round(sw*scale)),h=Math.max(1,Math.round(sh*scale));int[] pixels=new int[w*h];
            Image.Plane[] planes=image.getPlanes();
            ByteBuffer y=planes[0].getBuffer(),u=planes[1].getBuffer(),v=planes[2].getBuffer();
            int yp=y.position(),up=u.position(),vp=v.position(),ys=planes[0].getRowStride(),us=planes[1].getRowStride(),vs=planes[2].getRowStride();
            int ystep=planes[0].getPixelStride(),ustep=planes[1].getPixelStride(),vstep=planes[2].getPixelStride();
            boolean full=value(f,MediaFormat.KEY_COLOR_RANGE,0)==MediaFormat.COLOR_RANGE_FULL;
            int standard=value(f,MediaFormat.KEY_COLOR_STANDARD,sw>=1280||sh>=720?MediaFormat.COLOR_STANDARD_BT709:MediaFormat.COLOR_STANDARD_BT601_NTSC);
            // Integer BT.601 / BT.709 / BT.2020 YUV conversion, preserving the track's range.
            int rv,gu,gv,bu;
            if(standard==MediaFormat.COLOR_STANDARD_BT709){rv=full?403:459;gu=full?48:55;gv=full?120:136;bu=full?475:541;}
            else if(standard==MediaFormat.COLOR_STANDARD_BT2020){rv=full?377:430;gu=full?42:48;gv=full?146:167;bu=full?482:548;}
            else{rv=full?359:409;gu=full?88:100;gv=full?183:208;bu=full?454:516;}
            int[] sx=new int[w];for(int x=0;x<w;x++)sx[x]=crop.left+(int)((long)x*sw/w);
            for(int j=0;j<h;j++){
                int sy=crop.top+(int)((long)j*sh/h),yr=yp+sy*ys,ur=up+(sy/2)*us,vr=vp+(sy/2)*vs;
                for(int i=0;i<w;i++){
                    int x=sx[i],l=y.get(yr+x*ystep)&255,d=(u.get(ur+(x/2)*ustep)&255)-128,e=(v.get(vr+(x/2)*vstep)&255)-128;
                    int a=full?256*l:298*Math.max(0,l-16);
                    pixels[j*w+i]=0xff000000|(clamp((a+rv*e+128)>>8)<<16)|(clamp((a-gu*d-gv*e+128)>>8)<<8)|clamp((a+bu*d+128)>>8);
                }
            }
            Bitmap b=Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888);
            if(rotation%360!=0){Matrix m=new Matrix();m.postRotate(rotation);Bitmap turned=Bitmap.createBitmap(b,0,0,w,h,m,true);if(turned!=b)b.recycle();b=turned;}
            return b;
        }finally{image.close();}
    }
    private static int clamp(int n){return Math.max(0,Math.min(255,n));}
}
