package com.sirena.stickers;
import java.util.*;

public class FaceTrackMathTest {
    static FaceTrackMath.Face face(int id,float x,float size,float angle){return new FaceTrackMath.Face(id,x,.5f,size,size,angle);}
    static FaceTrackMath.Moment m(int ms,FaceTrackMath.Face... faces){return new FaceTrackMath.Moment(ms,Arrays.asList(faces));}
    static void ok(boolean v){if(!v)throw new AssertionError("Tracking invariant");}
    static void close(float actual,float wanted){if(Math.abs(actual-wanted)>.001f)throw new AssertionError(actual+" != "+wanted);}
    public static void main(String[] args){
        // Two people cross; only the selected detector ID is retained in and after the crossing.
        List<FaceTrackMath.Moment> multi=Arrays.asList(m(50,face(1,.2f,.2f,0),face(2,.8f,.2f,0)),m(150,face(1,.3f,.2f,5),face(2,.7f,.2f,0)),
            m(250,face(2,.55f,.2f,0),face(1,.45f,.2f,10)),m(350,face(2,.4f,.2f,0)),m(450,face(2,.3f,.2f,0)),
            m(550,face(2,.2f,.2f,0)),m(650,face(1,.7f,.2f,15),face(2,.15f,.2f,0)));
        FaceTrackMath.Path path=FaceTrackMath.build(1000,700,512,288,multi,0,0);
        ok(path.covers(1000,700)&&path.covers(1100,500)&&!path.covers(900,900)&&!path.covers(1000,701));
        close(path.at(1050).x(),.2f);ok(path.at(1250).x()<.55f);ok(path.at(1450)==null&&path.at(1550)==null);close(path.at(1650).x(),.7f);
        ok(path.at(999)==null&&path.at(1700)==null);
        // Interpolate a short occlusion, including reverse traversal from a middle reference.
        List<FaceTrackMath.Moment> shortGap=Arrays.asList(m(50,face(4,.3f,.2f,175)),m(150),m(250,face(4,.5f,.2f,-175)),m(350,face(4,.6f,.2f,-165)));
        FaceTrackMath.Path b=FaceTrackMath.build(0,400,512,512,shortGap,2,0);
        close(b.at(150).x(),.4f);ok(Math.abs(b.at(150).angle())>170);close(b.at(250).x(),.5f);
        // One-person local ID reset; no ambiguous re-assignment in multi-person clips.
        List<FaceTrackMath.Moment> single=Arrays.asList(m(50,face(3,.4f,.2f,0)),m(150,face(9,.43f,.2f,0)),m(250,face(9,.46f,.2f,0)));
        ok(FaceTrackMath.build(0,300,100,100,single,0,0).visible()==3);
        ok(FaceTrackMath.match(Arrays.asList(face(8,.4f,.2f,0),face(9,.41f,.2f,0)),7,face(7,.4f,.2f,0),100,false)==null);
        FaceTrackMath.Pose ref=FaceTrackMath.project(face(1,.5f,.25f,0),0,.25f,1,.5f);
        close(ref.x(),.5f);close(ref.y(),.5f);close(ref.size(),.25f);
        FaceTrackMath.Pose current=new FaceTrackMath.Pose(.6f,.4f,.5f,90);
        FaceTrackMath.Transform original=new FaceTrackMath.Transform(.6f,.5f,.4f,5);
        FaceTrackMath.Transform mapped=FaceTrackMath.transform(original,ref,current,true,true);
        close(mapped.x(),.6f);close(mapped.y(),.6f);close(mapped.scale(),.8f);close(mapped.rotation(),95);
        float[] delta=FaceTrackMath.inverseDrag(0,.2f,ref,current,true,true);close(delta[0],.1f);close(delta[1],0);
        FaceTrackMath.Transform fixed=FaceTrackMath.transform(original,ref,current,false,false);close(fixed.x(),.7f);close(fixed.y(),.4f);close(fixed.scale(),.4f);close(fixed.rotation(),5);
        System.out.println("Face path selection, loss recovery, projection and layer calibration OK");
    }
}
