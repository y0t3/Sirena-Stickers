package com.sirena.stickers;

import android.content.Context;
import android.media.*;
import android.net.Uri;
import android.os.Build;
import java.io.*;
import java.nio.*;
import java.util.*;

final class StickerSound {
    static final int MAX=256*1024,RATE=48000;
    static void validate(byte[] data)throws IOException{
        if(data==null)return;
        if(data.length<47||data.length>MAX||!Workshop.tag(data,0,"OggS")||!Workshop.tag(data,28,"Opus")||!Workshop.tag(data,32,"Head"))throw new IOException("Audio Opus no compatible");
        // Ogg Opus final granule position is measured at 48 kHz.
        int preSkip=(data[38]&255)|((data[39]&255)<<8);int pos=0;long last=0;while(pos+27<=data.length){if(!Workshop.tag(data,pos,"OggS"))throw new IOException("Audio Ogg dañado");int n=data[pos+26]&255;if(pos+27+n>data.length)throw new IOException("Audio incompleto");
            long granule=0;for(int i=0;i<8;i++)granule|=(long)(data[pos+6+i]&255)<<(8*i);
            if(granule>=0)last=granule;int size=0;for(int i=0;i<n;i++)size+=data[pos+27+i]&255;pos+=27+n+size;
        }
        if(pos!=data.length||last<=preSkip||last-preSkip>RATE*10L)throw new IOException("Audio fuera del límite de 10 segundos");
    }
    static byte[] create(Context c,Uri uri,int start,int duration)throws Exception{
        if(Build.VERSION.SDK_INT<29)throw new IOException("El audio requiere Android 10 o superior");
        short[] pcm=decode(c,uri,Math.max(0,start),Math.min(9800,Math.max(100,duration)));
        return encodeSound(c,pcm);
    }
    static byte[] createEdited(Context c,Uri uri,int start,int length,int delay,int volume,float speed,int maxSource)throws Exception{
        return createEdited(c,uri,start,length,delay,volume,speed,maxSource,VoiceEffect.ORIGINAL);
    }
    static byte[] createEdited(Context c,Uri uri,int start,int length,int delay,int volume,float speed,int maxSource,VoiceEffect.Settings effect)throws Exception{
        if(Build.VERSION.SDK_INT<29)throw new IOException("El audio requiere Android 10 o superior");
        if(length<100||delay<0||delay>=9800)throw new IOException("El sonido no entra en el tramo. Ajustá su inicio.");
        length=Math.min(length,9800-delay);
        int sourceMs=Math.min(maxSource,Math.max(100,(int)Math.ceil(length*speed)));
        short[] original=decode(c,uri,start,sourceMs);
        int count=Math.min(length*48,Math.round(original.length/speed));
        if(count<4800)throw new IOException("Audio demasiado corto");
        if(effect.kind()==0||effect.strength()==0){
            short[] clean=new short[delay*48+count];
            for(int i=0;i<count;i++){float at=i*speed;int lo=Math.min(original.length-1,(int)at),hi=Math.min(original.length-1,lo+1);float mix=original[lo]+(original[hi]-original[lo])*(at-lo);clean[delay*48+i]=VoiceEffect.clamp(mix*volume/100f);}
            return encodeSound(c,clean);
        }
        short[] clip=new short[count];
        for(int i=0;i<count;i++){float at=i*speed;int lo=Math.min(original.length-1,(int)at),hi=Math.min(original.length-1,lo+1);clip[i]=VoiceEffect.clamp(original[lo]+(original[hi]-original[lo])*(at-lo));}
        clip=VoiceEffect.apply(clip,effect,RATE);
        short[] pcm=new short[delay*48+count];
        for(int i=0;i<count;i++)pcm[delay*48+i]=VoiceEffect.clamp(clip[i]*volume/100f);
        return encodeSound(c,pcm);
    }
    static byte[] createTemporal(Context c,Uri uri,int start,TemporalMap map,int volume,VoiceEffect.Settings effect)throws Exception{
        if(Build.VERSION.SDK_INT<29)throw new IOException("El audio requiere Android 10 o superior");
        if(map.duration>ClipTiming.MAX_STICKER_MS)throw new IOException("Acortá el tramo para que no supere 10 segundos");
        short[] original=decode(c,uri,start,map.sourceDuration);
        short[] pcm=map.audio(original,RATE,9800);
        if(pcm.length<4800)throw new IOException("Audio demasiado corto");
        if(effect.kind()!=0&&effect.strength()!=0)pcm=VoiceEffect.apply(pcm,effect,RATE);
        for(int i=0;i<pcm.length;i++)pcm[i]=VoiceEffect.clamp(pcm[i]*volume/100f);
        return encodeSound(c,pcm);
    }
    static void effect(File file,int kind)throws IOException{
        int n=kind==0?36000:kind==1?43200:kind==2?24000:48000;short[] pcm=new short[n];Random rnd=new Random(73+kind);
        for(int i=0;i<n;i++){double t=i/(double)RATE,v;
            if(kind==0)v=(Math.sin(2*Math.PI*880*t)+.45*Math.sin(2*Math.PI*1320*t))*Math.exp(-6*t)*.40;
            else if(kind==1){double phase=t%0.19;v=(rnd.nextDouble()*2-1)*Math.exp(-45*phase)*.55;}
            else if(kind==2)v=(Math.sin(2*Math.PI*(290*t-180*t*t))*.65+(rnd.nextDouble()*2-1)*.25)*Math.exp(-12*t);
            else{double phase=t%0.25;double freq=new double[]{523.25,659.25,783.99,1046.5}[Math.min(3,(int)(t/.25))];v=Math.sin(2*Math.PI*freq*phase)*Math.exp(-4*phase)*.5;}
            pcm[i]=(short)Math.round(Math.max(-1,Math.min(1,v))*30000);}
        try(DataOutputStream out=new DataOutputStream(new FileOutputStream(file))){out.writeBytes("RIFF");out.writeInt(Integer.reverseBytes(36+n*2));out.writeBytes("WAVEfmt ");out.writeInt(Integer.reverseBytes(16));out.writeShort(Short.reverseBytes((short)1));out.writeShort(Short.reverseBytes((short)1));out.writeInt(Integer.reverseBytes(RATE));out.writeInt(Integer.reverseBytes(RATE*2));out.writeShort(Short.reverseBytes((short)2));out.writeShort(Short.reverseBytes((short)16));out.writeBytes("data");out.writeInt(Integer.reverseBytes(n*2));for(short v:pcm)out.writeShort(Short.reverseBytes(v));}
    }
    static byte[] encodeSound(Context c,short[] pcm)throws Exception{
        File file=File.createTempFile("sticker-sound-",".opus",c.getCacheDir());
        try{encode(pcm,file);byte[] data;try(InputStream in=new FileInputStream(file)){data=PackStore.read(in,MAX);}data=OggTimeline.repair(data,Math.round(pcm.length*1000f/RATE));validate(data);return data;}finally{file.delete();}
    }
    static short[] decode(Context c,Uri uri,int start,int duration)throws Exception{
        MediaExtractor ex=new MediaExtractor();MediaCodec codec=null;boolean started=false;
        long begin=start*1000L,end=begin+duration*1000L;
        short[] pcm=new short[(int)((long)duration*RATE/1000)];int written=0;
        try{
            ex.setDataSource(c,uri,null);int track=-1;MediaFormat format=null;
            for(int i=0;i<ex.getTrackCount();i++){MediaFormat m=ex.getTrackFormat(i);String mime=m.getString(MediaFormat.KEY_MIME);if(mime!=null&&mime.startsWith("audio/")){track=i;format=m;break;}}
            if(track<0||format==null)throw new IOException("El archivo no tiene audio");
            ex.selectTrack(track);ex.seekTo(begin,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
            codec=MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME));
            format.setInteger(MediaFormat.KEY_PCM_ENCODING,AudioFormat.ENCODING_PCM_16BIT);codec.configure(format,null,null,0);codec.start();started=true;
            int rate=format.getInteger(MediaFormat.KEY_SAMPLE_RATE),channels=format.getInteger(MediaFormat.KEY_CHANNEL_COUNT),encoding=AudioFormat.ENCODING_PCM_16BIT;
            boolean inputDone=false,outputDone=false;MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();long deadline=System.nanoTime()+30_000_000_000L;
            while(!outputDone&&System.nanoTime()<deadline){
                if(!inputDone){int i=codec.dequeueInputBuffer(10000);if(i>=0){ByteBuffer in=codec.getInputBuffer(i);in.clear();long time=ex.getSampleTime();int n=time<0||time>end+150000?-1:ex.readSampleData(in,0);
                    if(n<0){codec.queueInputBuffer(i,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);inputDone=true;}
                    else{codec.queueInputBuffer(i,0,n,time,0);ex.advance();}
                }}
                int i=codec.dequeueOutputBuffer(info,10000);
                if(i==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){MediaFormat out=codec.getOutputFormat();rate=out.getInteger(MediaFormat.KEY_SAMPLE_RATE);channels=out.getInteger(MediaFormat.KEY_CHANNEL_COUNT);encoding=out.containsKey(MediaFormat.KEY_PCM_ENCODING)?out.getInteger(MediaFormat.KEY_PCM_ENCODING):AudioFormat.ENCODING_PCM_16BIT;}
                else if(i>=0){
                    if(info.size>0){ByteBuffer out=codec.getOutputBuffer(i);out.position(info.offset);out.limit(info.offset+info.size);out=out.slice().order(ByteOrder.nativeOrder());
                        if(rate<1||channels<1||channels>32||(encoding!=AudioFormat.ENCODING_PCM_16BIT&&encoding!=AudioFormat.ENCODING_PCM_FLOAT))throw new IOException("Formato de audio no compatible");
                        int bytes=encoding==AudioFormat.ENCODING_PCM_FLOAT?4:2,n=info.size/(bytes*channels);
                        long from=Math.round((info.presentationTimeUs-begin)*RATE/1000000.0),to=from+Math.round(n*(double)RATE/rate);
                        for(int j=(int)Math.max(0,from);j<Math.min(pcm.length,to);j++){
                            int sample=(int)Math.min(n-1,Math.max(0,(j-from)*(double)rate/RATE));if(sample<0)continue;float value=0;
                            for(int k=0;k<channels;k++){int off=(sample*channels+k)*bytes;value+=bytes==4?out.getFloat(off)*32767:out.getShort(off);}
                            pcm[j]=(short)Math.max(-32768,Math.min(32767,Math.round(value/channels)));written=Math.max(written,j+1);
                        }
                    }
                    outputDone=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0||written>=pcm.length;
                    codec.releaseOutputBuffer(i,false);
                }
            }
            if(written<4800)throw new IOException("No hay audio en el tramo elegido");
            if(!outputDone)throw new IOException("No se pudo terminar de leer el audio");
            // Keep source time alignment; remove unused tail when the audio file ends early.
            int size=Math.min(pcm.length,((written+959)/960)*960);return Arrays.copyOf(pcm,size);
        }finally{if(codec!=null){try{if(started)codec.stop();}catch(Exception ignored){}codec.release();}ex.release();}
    }
    @android.annotation.TargetApi(29)
    static void encode(short[] pcm,File file)throws Exception{
        MediaCodec codec=null;MediaMuxer mux=null;boolean started=false,muxStarted=false;
        try{
            MediaFormat format=MediaFormat.createAudioFormat("audio/opus",RATE,1);format.setInteger(MediaFormat.KEY_BIT_RATE,32000);format.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE,3840);
            codec=MediaCodec.createEncoderByType("audio/opus");codec.configure(format,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);codec.start();started=true;
            mux=new MediaMuxer(file.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_OGG);
            int pos=0,track=-1;boolean inputDone=false,outputDone=false;MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();long deadline=System.nanoTime()+30_000_000_000L;
            while(!outputDone&&System.nanoTime()<deadline){
                if(!inputDone){int i=codec.dequeueInputBuffer(10000);if(i>=0){ByteBuffer in=codec.getInputBuffer(i);in.clear();in.order(ByteOrder.nativeOrder());int n=Math.min(Math.min(960,in.remaining()/2),pcm.length-pos);long ts=pos*1000000L/RATE;
                    if(n<=0){codec.queueInputBuffer(i,0,0,ts,MediaCodec.BUFFER_FLAG_END_OF_STREAM);inputDone=true;}
                    else{for(int j=0;j<n;j++)in.putShort(pcm[pos+j]);codec.queueInputBuffer(i,0,n*2,ts,0);pos+=n;}
                }}
                int i=codec.dequeueOutputBuffer(info,10000);
                if(i==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){track=mux.addTrack(codec.getOutputFormat());mux.start();muxStarted=true;}
                else if(i>=0){ByteBuffer out=codec.getOutputBuffer(i);if(info.size>0&&(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0){if(!muxStarted)throw new IOException("No se pudo iniciar el audio Opus");out.position(info.offset);out.limit(info.offset+info.size);mux.writeSampleData(track,out,info);}
                    outputDone=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;codec.releaseOutputBuffer(i,false);}
            }
            if(!outputDone||!muxStarted)throw new IOException("No se pudo codificar audio Opus");
            mux.stop();muxStarted=false;
        }finally{if(codec!=null){try{if(started)codec.stop();}catch(Exception ignored){}codec.release();}if(mux!=null){if(muxStarted)try{mux.stop();}catch(Exception ignored){}mux.release();}}
    }
}

