package com.sirena.stickers;
import android.media.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
final class RangeClip {
    record Result(File file,int start,int end){}
    static Result cut(File source,int from,int until,AtomicBoolean stop)throws Exception{
        if(until-from<200)throw new IOException("Tramo corto");
        MediaExtractor e=new MediaExtractor();MediaMuxer mux=null;boolean started=false,ok=false;
        File out=new File(source.getParentFile(),UUID.randomUUID().toString().replace("-","")+".mp4");
        try{
            e.setDataSource(source.getAbsolutePath());int video=-1,audio=-1;
            for(int i=0;i<e.getTrackCount();i++){String m=e.getTrackFormat(i).getString(MediaFormat.KEY_MIME);if(video<0&&"video/avc".equals(m))video=i;else if(audio<0&&"audio/mp4a-latm".equals(m))audio=i;else if(m!=null&&(m.startsWith("video/")||m.startsWith("audio/")))throw new IOException("Pista no compatible con recorte directo");}
            if(video<0)throw new IOException("Sin video AVC");MediaFormat vf=e.getTrackFormat(video);
            e.selectTrack(video);e.seekTo(from*1000L,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
            long base=e.getSampleTime();if(base<0||base>from*1000L||(e.getSampleFlags()&MediaExtractor.SAMPLE_FLAG_SYNC)==0)throw new IOException("Sin cuadro de inicio");
            e.unselectTrack(video);
            ImportStorage.check(out.getParentFile(),Math.addExact(source.length(),1024L*1024));
            mux=new MediaMuxer(out.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            if(vf.containsKey(MediaFormat.KEY_ROTATION)){int rot=vf.getInteger(MediaFormat.KEY_ROTATION);if(rot==0||rot==90||rot==180||rot==270)mux.setOrientationHint(rot);}
            int vt=mux.addTrack(vf),at=audio<0?-1:mux.addTrack(e.getTrackFormat(audio));mux.start();started=true;
            e.selectTrack(video);e.seekTo(base,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
            long last=write(e,mux,vt,base,until*1000L,stop);e.unselectTrack(video);
            if(last<from*1000L)throw new IOException("Tramo sin video suficiente");
            if(audio>=0){e.selectTrack(audio);e.seekTo(base,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);write(e,mux,at,base,until*1000L,stop);e.unselectTrack(audio);}
            mux.stop();started=false;mux.release();mux=null;
            AdvancedImport.canceled(stop);LinkImport.validateVideo(out);
            if(audio>=0&&!AdvancedImport.hasAudio(out))throw new IOException("Se perdió el sonido");
            int origin=(int)(base/1000),low=Math.max(0,from-origin),high=until-origin;
            MediaMetadataRetriever mm=new MediaMetadataRetriever();try{mm.setDataSource(out.getAbsolutePath());String d=mm.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);if(d==null||Long.parseLong(d)<high-100L)throw new IOException("El recorte no conserva el final");android.graphics.Bitmap frame=mm.getScaledFrameAtTime(low*1000L,MediaMetadataRetriever.OPTION_CLOSEST,96,96);if(frame==null)throw new IOException("No se pudo decodificar el recorte");frame.recycle();}finally{try{mm.release();}catch(Exception ignored){}}
            ok=true;return new Result(out,low,high);
        }finally{e.release();if(mux!=null){if(started)try{mux.stop();}catch(Exception ignored){}mux.release();}if(!ok)out.delete();}
    }
    static long write(MediaExtractor e,MediaMuxer mux,int track,long base,long end,AtomicBoolean stop)throws Exception{
        ByteBuffer buf=ByteBuffer.allocate(1024*1024);MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();long last=-1;
        while(e.getSampleTrackIndex()>=0){AdvancedImport.canceled(stop);long t=e.getSampleTime();if(t<0||t>=end)break;
            int flags=e.getSampleFlags();if((flags&MediaExtractor.SAMPLE_FLAG_ENCRYPTED)!=0)throw new IOException("Contenido protegido");
            if(t>=base){long size=e.getSampleSize();if(size<0||size>8*1024*1024)throw new IOException("Muestra no compatible");if(size>buf.capacity())buf=ByteBuffer.allocate((int)size);buf.clear();int n=e.readSampleData(buf,0);if(n<0)break;info.set(0,n,t-base,(flags&MediaExtractor.SAMPLE_FLAG_SYNC)!=0?MediaCodec.BUFFER_FLAG_KEY_FRAME:0);buf.position(0);buf.limit(n);mux.writeSampleData(track,buf,info);last=Math.max(last,t);}
            if(!e.advance())break;
        }return last;
    }
}
