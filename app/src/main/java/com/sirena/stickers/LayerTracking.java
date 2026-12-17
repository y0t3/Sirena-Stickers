package com.sirena.stickers;
import android.graphics.RectF;
import org.json.*;
import java.util.*;
import java.io.IOException;

/** A saved source-time path plus reference calibration; no model inference during composition. */
record LayerTracking(FaceTrackMath.Path path,FaceTrackMath.Pose reference,boolean followSize,boolean followRotation){
    static FaceTrackMath.Pose project(FaceTrackMath.Path path,FaceTrackMath.Face face,VisualLayout.Spec visual){
        if(visual==null||face==null)return null;RectF r=VisualLayout.rect(path.width(),path.height(),visual);
        return FaceTrackMath.project(face,r.left/512,r.top/512,r.width()/512,r.height()/512);
    }
    FaceTrackMath.Pose at(int sourceMs,VisualLayout.Spec spec){return project(path,path.at(sourceMs),spec);}
    LayerTracking options(boolean size,boolean rotation){return new LayerTracking(path,reference,size,rotation);}
    JSONObject json()throws JSONException{
        JSONArray samples=new JSONArray();for(FaceTrackMath.Sample s:path.samples()){
            JSONArray a=new JSONArray().put(s.ms());FaceTrackMath.Face f=s.face();if(f!=null)a.put(f.x()).put(f.y()).put(f.w()).put(f.h()).put(f.angle());samples.put(a);
        }
        return new JSONObject().put("start",path.start()).put("duration",path.duration()).put("width",path.width()).put("height",path.height()).put("samples",samples)
            .put("refX",reference.x()).put("refY",reference.y()).put("refSize",reference.size()).put("refAngle",reference.angle()).put("size",followSize).put("rotate",followRotation);
    }
    static LayerTracking read(JSONObject j)throws IOException,JSONException{
        int start=j.getInt("start"),duration=j.getInt("duration"),width=j.getInt("width"),height=j.getInt("height");JSONArray samples=j.getJSONArray("samples");
        if(start<0||duration<200||duration>21000||width<1||height<1||width>1024||height>1024||samples.length()<2||samples.length()>120)throw new IOException("Seguimiento inválido");
        ArrayList<FaceTrackMath.Sample> out=new ArrayList<>();int previous=-1,visible=0;
        for(int i=0;i<samples.length();i++){
            JSONArray a=samples.getJSONArray(i);int ms=a.getInt(0);if(ms<=previous||ms>=duration||(a.length()!=1&&a.length()!=6))throw new IOException("Tiempo del seguimiento inválido");
            previous=ms;FaceTrackMath.Face face=null;
            if(a.length()==6){face=new FaceTrackMath.Face(-1,(float)a.getDouble(1),(float)a.getDouble(2),(float)a.getDouble(3),(float)a.getDouble(4),(float)a.getDouble(5));if(!FaceTrackMath.valid(face))throw new IOException("Rostro del seguimiento inválido");visible++;}
            out.add(new FaceTrackMath.Sample(ms,face));
        }
        FaceTrackMath.Pose ref=new FaceTrackMath.Pose((float)j.getDouble("refX"),(float)j.getDouble("refY"),(float)j.getDouble("refSize"),(float)j.getDouble("refAngle"));
        if(visible==0||!Float.isFinite(ref.x())||!Float.isFinite(ref.y())||!Float.isFinite(ref.size())||!Float.isFinite(ref.angle())||ref.size()<=.005f||ref.size()>20)throw new IOException("Referencia del seguimiento inválida");
        return new LayerTracking(new FaceTrackMath.Path(start,duration,width,height,out),ref,j.optBoolean("size",true),j.optBoolean("rotate",true));
    }
}
