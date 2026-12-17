package com.sirena.stickers;
import android.graphics.Bitmap;
import android.graphics.Rect;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.*;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;

/** Analyze source frames once. The bundled ML Kit model works without sending images away. */
final class FaceTracking {
    record Analysis(int start,int duration,int width,int height,List<FaceTrackMath.Moment> moments,int anchor,Bitmap thumbnail){
        List<FaceTrackMath.Face> faces(){return moments.get(anchor).faces();}
        int anchorMs(){return start+moments.get(anchor).ms();}
        FaceTrackMath.Path select(int index){return FaceTrackMath.build(start,duration,width,height,moments,anchor,index);}
        void release(){if(thumbnail!=null&&!thumbnail.isRecycled())thumbnail.recycle();}
    }
    static Analysis analyze(Workshop.Clip clip,int start,int duration,int wanted,AtomicBoolean stop,BiConsumer<Integer,Integer> progress)throws Exception{
        if(clip.frames().size()<2)throw new IOException("Elegí un tramo de video o animación.");
        FaceDetector detector=FaceDetection.getClient(new FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setMinFaceSize(.07f).enableTracking().build());
        ArrayList<FaceTrackMath.Moment> moments=new ArrayList<>();int elapsed=0,anchor=-1,nearest=Integer.MAX_VALUE,max=clip.frames().size(),i=0;
        try{
            for(Workshop.Frame f:clip.frames()){
                if(stop.get()||Thread.currentThread().isInterrupted())throw new InterruptedException("Seguimiento cancelado");
                Bitmap b=f.image();int w=b.getWidth(),h=b.getHeight();
                List<Face> found=Tasks.await(detector.process(InputImage.fromBitmap(b,0)),12,TimeUnit.SECONDS);
                ArrayList<FaceTrackMath.Face> faces=new ArrayList<>();
                for(Face face:found){
                    Rect r=face.getBoundingBox();Integer id=face.getTrackingId();
                    FaceTrackMath.Face v=new FaceTrackMath.Face(id==null?-1:id,r.exactCenterX()/w,r.exactCenterY()/h,r.width()/(float)w,r.height()/(float)h,-face.getHeadEulerAngleZ());
                    if(FaceTrackMath.valid(v))faces.add(v);
                }
                // The user's choice is visual, so sort the displayed faces consistently.
                faces.sort(Comparator.comparingDouble(FaceTrackMath.Face::x));
                int ms=Math.min(duration-1,elapsed+f.ms()/2);
                if(!moments.isEmpty()&&ms<=moments.get(moments.size()-1).ms())break;
                moments.add(new FaceTrackMath.Moment(ms,Collections.unmodifiableList(faces)));
                int distance=Math.abs(start+ms-wanted);
                if(!faces.isEmpty()&&distance<nearest){anchor=i;nearest=distance;}
                elapsed+=f.ms();i++;if(progress!=null)progress.accept(i,max);
            }
            if(stop.get()||Thread.currentThread().isInterrupted())throw new InterruptedException("Seguimiento cancelado");
            if(anchor<0)throw new IOException("No detecté rostros en este tramo. Probá una cara más grande, visible y bien iluminada.");
            Bitmap thumb=clip.frames().get(anchor).image().copy(Bitmap.Config.ARGB_8888,false);
            if(thumb==null)throw new IOException("No se pudo preparar la selección de rostro");
            return new Analysis(start,duration,clip.width(),clip.height(),Collections.unmodifiableList(moments),anchor,thumb);
        }finally{detector.close();}
    }
}
