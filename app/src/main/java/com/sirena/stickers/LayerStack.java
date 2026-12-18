package com.sirena.stickers;

import android.content.Context;
import android.graphics.*;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import org.json.*;
import java.io.*;
import java.util.*;

/** Extra visual layers. The original edit remains the bottom layer; overlays share its coordinate space. */
final class LayerStack {
    static final int MAX_LAYERS=5,MAX_MEDIA_LAYERS=3,MAX_SIDE=320;
    static final class Layer {
        final String id;String title,text;Uri uri;boolean video,visible=true;
        int style=4,font=0,opacity=100,duration;float x=.5f,y=.5f,scale=.48f,rotation=0;
        List<Workshop.Frame> frames;File sessionFile;LayerTracking tracking;KeyframeMotion.Path keys;
        Layer(String title,String text,Uri uri,boolean video,List<Workshop.Frame> frames){
            this(UUID.randomUUID().toString(),title,text,uri,video,frames);
        }
        Layer(String id,String title,String text,Uri uri,boolean video,List<Workshop.Frame> frames){
            this.id=id;this.title=title;this.text=text;this.uri=uri;this.video=video;this.frames=frames;
            for(Workshop.Frame f:frames)duration+=f.ms();
            if(frames.size()<2)duration=0;
        }
        boolean isText(){return uri==null;}
        boolean moving(){return duration>0&&frames.size()>1;}
        Bitmap first(){return frames.isEmpty()?null:frames.get(0).image();}
        Layer snapshot(){
            Layer l=new Layer(id,title,text,uri,video,frames);l.visible=visible;l.style=style;l.font=font;l.opacity=opacity;l.x=x;l.y=y;l.scale=scale;l.rotation=rotation;l.tracking=tracking;l.keys=keys;return l;
        }
        JSONObject json()throws JSONException{
            JSONObject j=new JSONObject().put("id",id).put("title",title).put("text",text).put("video",video).put("visible",visible)
                .put("style",style).put("font",font).put("opacity",opacity).put("x",x).put("y",y).put("scale",scale).put("rotation",rotation);
            if(tracking!=null)j.put("faceTracker",tracking.json());
            if(keys!=null){JSONArray entries=new JSONArray();for(KeyframeMotion.Key k:keys.keys()){KeyframeMotion.Pose p=k.pose();entries.put(new JSONArray().put(k.ms()).put(p.x()).put(p.y()).put(p.scale()).put(p.rotation()).put(p.opacity()));}j.put("animation",new JSONObject().put("duration",keys.duration()).put("points",entries));}
            return j;
        }
        void restore(JSONObject j)throws Exception{visible=j.optBoolean("visible",true);style=j.optInt("style",4);font=j.optInt("font");opacity=Math.max(0,Math.min(100,j.optInt("opacity",100)));
            x=clamp((float)j.optDouble("x",.5),-.5f,1.5f);y=clamp((float)j.optDouble("y",.5),-.5f,1.5f);scale=clamp((float)j.optDouble("scale",.48),.04f,2f);rotation=clamp((float)j.optDouble("rotation",0),-180,180);
            JSONObject tr=j.optJSONObject("faceTracker");tracking=tr==null?null:LayerTracking.read(tr);
            JSONObject animation=j.optJSONObject("animation");if(animation!=null){
                JSONArray items=animation.getJSONArray("points");if(items.length()<1||items.length()>KeyframeMotion.MAX_KEYS)throw new IOException("Animación de capa inválida");
                ArrayList<KeyframeMotion.Key> values=new ArrayList<>();int duration=animation.getInt("duration");
                if(duration<200||duration>KeyframeMotion.MAX_DURATION)throw new IOException("Duración de capa inválida");
                for(int i=0;i<items.length();i++){JSONArray k=items.getJSONArray(i);if(k.length()!=6||k.getInt(0)<0||k.getInt(0)>=duration)throw new IOException("Punto inválido");values.add(new KeyframeMotion.Key(k.getInt(0),new KeyframeMotion.Pose((float)k.getDouble(1),(float)k.getDouble(2),(float)k.getDouble(3),(float)k.getDouble(4),(float)k.getDouble(5))));}
                keys=new KeyframeMotion.Path(duration,values);
            }}
        void release(){for(Workshop.Frame f:frames)if(!f.image().isRecycled())f.image().recycle();frames=Collections.emptyList();if(sessionFile!=null)sessionFile.delete();}
    }
    static float clamp(float n,float min,float max){return Math.max(min,Math.min(max,n));}
    static List<Layer> snapshot(List<Layer> layers){ArrayList<Layer> out=new ArrayList<>();for(Layer l:layers)out.add(l.snapshot());return out;}
    static int mediaCount(List<Layer> layers){int count=0;for(Layer l:layers)if(!l.isText())count++;return count;}
    static boolean active(Layer l){return l.visible&&(l.keys==null?l.opacity>0:l.keys.anyVisible())&&!l.frames.isEmpty();}
    static boolean anyVisible(List<Layer> layers){for(Layer l:layers)if(active(l))return true;return false;}
    static int longest(List<Layer> layers){int ms=0;for(Layer l:layers)if(active(l)||l.visible&&l.keys!=null&&!l.frames.isEmpty())ms=Math.max(ms,Math.max(l.duration,l.keys==null?0:l.keys.duration()));return ms;}
    static Layer words(String text,int style,int font)throws IOException{
        Bitmap b=Bitmap.createBitmap(512,512,Bitmap.Config.ARGB_8888);VisualLayout.text(new Canvas(b),text,style,64,.5f,.5f,font);
        Rect rect=Workshop.bounds(b);if(rect.isEmpty()){b.recycle();throw new IOException("Escribí un texto visible.");}
        Bitmap crop=Bitmap.createBitmap(b,rect.left,rect.top,rect.width(),rect.height());if(crop!=b)b.recycle();
        Layer l=new Layer(text,text,null,false,Collections.singletonList(new Workshop.Frame(crop,100)));l.style=style;l.font=font;l.scale=.65f;return l;
    }
    static Bitmap image(Context c,Uri uri,int side)throws IOException{
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.getContentResolver(),uri),(d,info,source)->{d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);int w=info.getSize().getWidth(),h=info.getSize().getHeight();float q=Math.min(1f,side/(float)Math.max(w,h));d.setTargetSize(Math.max(1,Math.round(w*q)),Math.max(1,Math.round(h*q)));});
    }
    static Layer readMedia(Context c,Uri uri,String title,boolean video)throws Exception{
        byte[] head=new byte[12];try(InputStream in=c.getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("No se pudo abrir la capa");int n,k=0;while(k<head.length&&(n=in.read(head,k,head.length-k))>0)k+=n;}
        Workshop.Clip clip=null;List<Workshop.Frame> result=null;boolean done=false;
        try{
            if(Workshop.tag(head,0,"RIFF")&&Workshop.tag(head,8,"WEBP")||Workshop.tag(head,0,"GIF8")){
                byte[] bytes;try(InputStream in=c.getContentResolver().openInputStream(uri)){bytes=PackStore.read(in,20*1024*1024);}
                if(Workshop.tag(head,0,"GIF8")){Movie m=Movie.decodeByteArray(bytes,0,bytes.length);if(m!=null&&m.duration()>=200)clip=Workshop.gif(bytes,0,LayerTiming.MAX);}
                else if(Workshop.webpDuration(bytes)>0)clip=Workshop.webp(bytes,0,LayerTiming.MAX);
                if(clip==null)result=Collections.singletonList(new Workshop.Frame(image(c,uri,512),100));
            }else if(video){
                result=videoFrames(c,uri);
            }else result=Collections.singletonList(new Workshop.Frame(image(c,uri,512),100));
            if(clip!=null){
                // Limit memory for animated overlays while retaining their exact loop duration.
                ArrayList<Workshop.Frame> sampled=new ArrayList<>();result=sampled;int stride=Math.max(1,(clip.frames().size()+39)/40);
                for(int i=0;i<clip.frames().size();i+=stride){int ms=0;for(int j=i;j<Math.min(i+stride,clip.frames().size());j++)ms+=clip.frames().get(j).ms();Bitmap frame=clip.frames().get(i).image();float q=Math.min(1f,MAX_SIDE/(float)Math.max(frame.getWidth(),frame.getHeight()));Bitmap b=Bitmap.createScaledBitmap(frame,Math.max(1,Math.round(frame.getWidth()*q)),Math.max(1,Math.round(frame.getHeight()*q)),true);if(b==frame)b=frame.copy(Bitmap.Config.ARGB_8888,false);sampled.add(new Workshop.Frame(b,ms));}
            }
            if(result==null||result.isEmpty())throw new IOException("El archivo no tiene imagen");
            Layer l=new Layer(title,"",uri,video,result);done=true;return l;
        }finally{Workshop.release(clip);if(!done&&result!=null)for(Workshop.Frame f:result)f.image().recycle();}
    }
    static List<Workshop.Frame> videoFrames(Context c,Uri uri)throws Exception{
        MediaMetadataRetriever m=new MediaMetadataRetriever();ArrayList<Workshop.Frame> frames=new ArrayList<>();
        try{
            m.setDataSource(c,uri);String duration=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);int end=(int)Math.min(LayerTiming.MAX,Long.parseLong(duration));
            if(end<200)throw new IOException("El video es demasiado corto");
            int width=MAX_SIDE,height=MAX_SIDE;
            try{int w=Integer.parseInt(m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)),h=Integer.parseInt(m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT));int rot=Integer.parseInt(m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION));if(rot==90||rot==270){int swap=w;w=h;h=swap;}float q=MAX_SIDE/(float)Math.max(w,h);width=Math.max(1,Math.round(w*q));height=Math.max(1,Math.round(h*q));}catch(Exception ignored){}
            int step=Math.max(100,(end+39)/40);for(int t=0;t<end;t+=step){Bitmap b=m.getScaledFrameAtTime(t*1000L,MediaMetadataRetriever.OPTION_CLOSEST,width,height);if(b==null)throw new IOException("No se pudo leer el video de la capa");
                frames.add(new Workshop.Frame(Workshop.fit(b,MAX_SIDE),Math.min(step,end-t)));}
            if(frames.size()<2)throw new IOException("El video no tiene suficientes cuadros");
            return frames;
        }catch(Exception e){for(Workshop.Frame f:frames)f.image().recycle();throw e;}finally{m.release();}
    }
    static Bitmap at(Layer layer,int time){
        if(layer.frames.isEmpty())return null;
        int t=LayerTiming.loop(time,layer.duration);
        for(Workshop.Frame f:layer.frames){if(t<f.ms())return f.image();t-=f.ms();}return layer.first();
    }
    static RectF bounds(Bitmap b,float scale){
        float q=512*scale/Math.max(b.getWidth(),b.getHeight()),w=b.getWidth()*q,h=b.getHeight()*q;
        return new RectF(-w/2,-h/2,w/2,h/2);
    }
    record TrackContext(VisualLayout.Spec visual,int start,int duration,float speed,int sourceOverride,TemporalMap temporal){
        TrackContext(VisualLayout.Spec visual,int start,int duration,float speed,int sourceOverride){this(visual,start,duration,speed,sourceOverride,null);}
        int sourceTime(int output){return sourceOverride>=0?sourceOverride:start+(temporal!=null?temporal.sourceAt(output):Math.max(0,Math.min(duration-1,Math.round(output*speed))));}
    }
    static boolean trackingIssue(List<Layer> layers,int start,int duration){
        for(Layer l:layers)if(active(l)&&l.tracking!=null&&!l.tracking.path().covers(start,duration))return true;return false;
    }
    static FaceTrackMath.Pose facePose(Layer l,int time,TrackContext context){
        return l.tracking==null||context==null?null:l.tracking.at(context.sourceTime(time),context.visual());
    }
    static KeyframeMotion.Pose basePose(Layer l){return new KeyframeMotion.Pose(l.x,l.y,l.scale,l.rotation,l.opacity);}
    static KeyframeMotion.Pose localPose(Layer l,int time){return l.keys==null?basePose(l):l.keys.at(time);}
    static void setBase(Layer l,KeyframeMotion.Pose p){l.x=p.x();l.y=p.y();l.scale=p.scale();l.rotation=p.rotation();l.opacity=Math.round(p.opacity());}
    static FaceTrackMath.Transform pose(Layer l,int time,TrackContext context){
        KeyframeMotion.Pose p=localPose(l,time);FaceTrackMath.Transform base=new FaceTrackMath.Transform(p.x(),p.y(),p.scale(),p.rotation());
        if(l.tracking==null)return base;
        FaceTrackMath.Pose current=facePose(l,time,context);
        if(current==null)return null;
        return FaceTrackMath.transform(base,l.tracking.reference(),current,l.tracking.followSize(),l.tracking.followRotation());
    }
    static void draw(Canvas c,List<Layer> layers,int time){draw(c,layers,time,null);}
    static void draw(Canvas c,List<Layer> layers,int time,TrackContext context){
        c.save();c.clipRect(0,0,512,512);Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        for(Layer l:layers)if(active(l)){
            Bitmap b=at(l,time);if(b==null||b.isRecycled())continue;
            FaceTrackMath.Transform v=pose(l,time,context);if(v==null)continue;
            c.save();c.translate(v.x()*512,v.y()*512);c.rotate(v.rotation());paint.setAlpha(Math.round(localPose(l,time).opacity()*255/100f));c.drawBitmap(b,null,bounds(b,v.scale()),paint);c.restore();
        }c.restore();
    }
    static void outline(Canvas c,Layer layer,int time){outline(c,layer,time,null);}
    static void outline(Canvas c,Layer layer,int time,TrackContext context){
        Bitmap b=at(layer,time);if(b==null||b.isRecycled()||!layer.visible)return;
        FaceTrackMath.Transform v=pose(layer,time,context);if(v==null)return;
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(Brand.YELLOW);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setPathEffect(new DashPathEffect(new float[]{7,5},0));
        c.save();c.translate(v.x()*512,v.y()*512);c.rotate(v.rotation());c.drawRect(bounds(b,v.scale()),p);c.restore();
    }
    static List<Workshop.Frame> compose(List<Workshop.Frame> base,List<Layer> layers)throws IOException{return compose(base,layers,null);}
    static List<Workshop.Frame> compose(List<Workshop.Frame> base,List<Layer> layers,TrackContext context)throws IOException{
        if(!anyVisible(layers)||base.isEmpty())return base;
        int total=0;for(Workshop.Frame f:base)total+=f.ms();int longest=longest(layers);boolean animated=longest>0;
        int duration=LayerTiming.duration(total,base.size()>1,longest);
        if(!animated){int elapsed=0;for(Workshop.Frame f:base){draw(new Canvas(f.image()),layers,elapsed+f.ms()/2,context);elapsed+=f.ms();}return base;}
        ArrayList<Workshop.Frame> out=new ArrayList<>();ArrayList<Bitmap> copies=new ArrayList<>();int elapsed=0;
        try{
            for(Workshop.Frame f:base){
                int ms=base.size()==1?duration:f.ms(),parts=LayerTiming.parts(ms,duration,true);
                for(int k=0;k<parts;k++){
                    int a=LayerTiming.edge(ms,k,parts),z=LayerTiming.edge(ms,k+1,parts);Bitmap b;
                    // The original is used only for the last sub-frame; earlier copies see the unpainted frame.
                    if(k+1==parts)b=f.image();else{b=f.image().copy(Bitmap.Config.ARGB_8888,true);copies.add(b);}
                    draw(new Canvas(b),layers,elapsed+a+(z-a)/2,context);out.add(new Workshop.Frame(b,z-a));
                }elapsed+=ms;
            }
            return out;
        }catch(RuntimeException|OutOfMemoryError e){for(Bitmap b:copies)if(b!=null&&!b.isRecycled())b.recycle();throw new IOException("No se pudo componer las capas. Probá menos capas o un tramo más corto.",e);}
    }
}
