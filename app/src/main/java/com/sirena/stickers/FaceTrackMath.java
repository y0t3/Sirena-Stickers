package com.sirena.stickers;

import java.util.*;

/** Local 2D tracking only. IDs are temporary detector IDs, never face recognition. */
final class FaceTrackMath {
    static final int SHORT_GAP_MS=280;
    record Face(int id,float x,float y,float w,float h,float angle){}
    record Moment(int ms,List<Face> faces){}
    record Sample(int ms,Face face){}
    record Pose(float x,float y,float size,float angle){}
    record Transform(float x,float y,float scale,float rotation){}
    record Path(int start,int duration,int width,int height,List<Sample> samples){
        Path{samples=Collections.unmodifiableList(new ArrayList<>(samples));}
        boolean covers(int offset,int length){return offset>=start&&length>0&&(long)offset+length<=(long)start+duration;}
        Face at(int absolute){
            int t=absolute-start;if(t<0||t>=duration||samples.isEmpty())return null;
            int low=0,high=samples.size()-1;
            while(low<high){int mid=(low+high)/2;if(samples.get(mid).ms()<t)low=mid+1;else high=mid;}
            Sample b=samples.get(low);if(low==0||b.ms()<=t)return b.face();
            Sample a=samples.get(low-1);
            if(a.face()==null||b.face()==null)return t-a.ms()<=b.ms()-t?a.face():b.face();
            return lerp(a.face(),b.face(),(t-a.ms())/(float)(b.ms()-a.ms()));
        }
        int visible(){int n=0;for(Sample s:samples)if(s.face()!=null)n++;return n;}
    }
    static boolean valid(Face f){return f!=null&&Float.isFinite(f.x())&&Float.isFinite(f.y())&&Float.isFinite(f.w())&&Float.isFinite(f.h())&&Float.isFinite(f.angle())&&f.x()>=-.5f&&f.x()<=1.5f&&f.y()>=-.5f&&f.y()<=1.5f&&f.w()>.005f&&f.w()<=2&&f.h()>.005f&&f.h()<=2;}
    static float clamp(float x,float lo,float hi){return Math.max(lo,Math.min(hi,x));}
    static float angle(float a){return ((a+180)%360+360)%360-180;}
    static float mix(float a,float b,float t){return a+(b-a)*t;}
    static Face lerp(Face a,Face b,float t){
        t=clamp(t,0,1);return new Face(a.id(),mix(a.x(),b.x(),t),mix(a.y(),b.y(),t),mix(a.w(),b.w(),t),mix(a.h(),b.h(),t),angle(a.angle()+angle(b.angle()-a.angle())*t));
    }
    static float distance(Face a,Face b){
        float dx=(a.x()-b.x())/Math.max(.04f,(a.w()+b.w())/2),dy=(a.y()-b.y())/Math.max(.04f,(a.h()+b.h())/2);
        float ratio=(float)Math.abs(Math.log(Math.max(.001,b.w()*b.h())/Math.max(.001,a.w()*a.h())));
        return (float)Math.hypot(dx,dy)+ratio*.35f;
    }
    static Face match(List<Face> faces,int id,Face last,int gap,boolean singleSubject){
        Face known=null;float knownDistance=Float.POSITIVE_INFINITY;
        for(Face f:faces)if(valid(f)&&id>=0&&f.id()==id){float d=distance(last,f);if(d<knownDistance){known=f;knownDistance=d;}}
        // An ID may return after leaving the frame, but don't accept impossible one-frame jumps.
        if(known!=null&&knownDistance<Math.max(1.8f,Math.min(10f,gap/120f)))return known;
        if(gap>SHORT_GAP_MS)return null;
        // In an uncomplicated one-face clip, a short and spatially continuous ID reset
        // can be recovered. In multi-person clips never adopt a different explicit ID.
        if(singleSubject&&faces.size()==1&&valid(faces.get(0))&&distance(last,faces.get(0))<.55f)return faces.get(0);
        Face best=null;float first=Float.POSITIVE_INFINITY,second=Float.POSITIVE_INFINITY;
        for(Face f:faces){
            if(!valid(f)||(id>=0&&f.id()>=0&&f.id()!=id))continue;
            float d=distance(last,f);
            if(d<first){second=first;first=d;best=f;}else if(d<second)second=d;
        }
        // Do not drift to another nearby person when the match is ambiguous.
        return first<=.8f&&second-first>=.28f?best:null;
    }
    static void walk(List<Moment> moments,Face[] chosen,int anchor,Face face,int step,boolean singleSubject){
        int id=face.id(),lastIndex=anchor;Face prior=face;
        for(int i=anchor+step;i>=0&&i<moments.size();i+=step){
            Face f=match(moments.get(i).faces(),id,prior,Math.abs(moments.get(i).ms()-moments.get(lastIndex).ms()),singleSubject);
            if(f==null)continue;
            chosen[i]=f;prior=f;lastIndex=i;if((id<0||singleSubject)&&f.id()>=0)id=f.id();
        }
    }
    static Path build(int start,int duration,int width,int height,List<Moment> moments,int anchor,int selected){
        if(moments.isEmpty()||anchor<0||anchor>=moments.size()||selected<0||selected>=moments.get(anchor).faces().size())throw new IllegalArgumentException("Elegí un rostro");
        Face face=moments.get(anchor).faces().get(selected);if(!valid(face))throw new IllegalArgumentException("Rostro inválido");
        Face[] chosen=new Face[moments.size()];chosen[anchor]=face;
        boolean singleSubject=true;for(Moment m:moments)if(m.faces().size()>1){singleSubject=false;break;}
        walk(moments,chosen,anchor,face,1,singleSubject);walk(moments,chosen,anchor,face,-1,singleSubject);
        // Interpolate short occlusions only when the selected track returns.
        int prev=-1;
        for(int i=0;i<chosen.length;i++)if(chosen[i]!=null){
            if(prev>=0&&i>prev+1&&moments.get(i).ms()-moments.get(prev).ms()<=SHORT_GAP_MS){
                for(int k=prev+1;k<i;k++)chosen[k]=lerp(chosen[prev],chosen[i],(moments.get(k).ms()-moments.get(prev).ms())/(float)(moments.get(i).ms()-moments.get(prev).ms()));
            }
            prev=i;
        }
        // Mild offline smoothing, never across an extended loss or at the chosen anchor.
        Face[] stable=chosen.clone();
        for(int i=1;i+1<chosen.length;i++){
            if(i==anchor||chosen[i-1]==null||chosen[i]==null||chosen[i+1]==null)continue;
            if(moments.get(i+1).ms()-moments.get(i-1).ms()>350)continue;
            Face between=lerp(chosen[i-1],chosen[i+1],(moments.get(i).ms()-moments.get(i-1).ms())/(float)(moments.get(i+1).ms()-moments.get(i-1).ms()));
            stable[i]=lerp(chosen[i],between,.24f);
        }
        ArrayList<Sample> samples=new ArrayList<>();
        for(int i=0;i<stable.length;i++)samples.add(new Sample(moments.get(i).ms(),stable[i]));
        return new Path(start,duration,width,height,samples);
    }
    static Pose project(Face face,float left,float top,float width,float height){
        if(!valid(face))return null;
        return new Pose(left+face.x()*width,top+face.y()*height,Math.max(face.w()*width,face.h()*height),face.angle());
    }
    static Transform transform(Transform base,Pose reference,Pose current,boolean size,boolean rotate){
        float ratio=size?current.size()/Math.max(.005f,reference.size()):1;
        float delta=rotate?angle(current.angle()-reference.angle()):0;
        double rad=Math.toRadians(delta);float dx=(base.x()-reference.x())*ratio,dy=(base.y()-reference.y())*ratio;
        return new Transform(current.x()+dx*(float)Math.cos(rad)-dy*(float)Math.sin(rad),current.y()+dx*(float)Math.sin(rad)+dy*(float)Math.cos(rad),clamp(base.scale()*ratio,.015f,5f),angle(base.rotation()+delta));
    }
    static float[] inverseDrag(float dx,float dy,Pose ref,Pose current,boolean size,boolean rotation){
        float ratio=size?current.size()/Math.max(.005f,ref.size()):1;double rad=Math.toRadians(rotation?-angle(current.angle()-ref.angle()):0);
        return new float[]{(dx*(float)Math.cos(rad)-dy*(float)Math.sin(rad))/Math.max(.005f,ratio),(dx*(float)Math.sin(rad)+dy*(float)Math.cos(rad))/Math.max(.005f,ratio)};
    }
}
