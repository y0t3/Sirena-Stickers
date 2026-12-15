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
