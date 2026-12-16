package com.sirena.stickers;
import android.graphics.*;
import java.util.*;

final class Timeline {
    record Cue(int start,int end,String text,int style,int position,int size,float x,float y,int font){Cue(int start,int end,String text,int style,int position,int size){this(start,end,text,style,position,size,Float.NaN,Float.NaN,0);} Cue(int start,int end,String text,int style,int position,int size,float x,float y){this(start,end,text,style,position,size,x,y,0);}}
    record Mask(float left,float top,float right,float bottom,int mode){}
    static int active(List<Cue> cues,int ms){for(int i=cues.size()-1;i>=0;i--){Cue c=cues.get(i);if(ms>=c.start()&&ms<c.end())return i;}return -1;}
    static void cover(List<Workshop.Frame> frames,Mask m){for(Workshop.Frame frame:frames)coverFrame(frame.image(),m);}
    static void coverFrame(Bitmap image,Mask m){
        drawMask(new Canvas(image),m);
    }
    static void drawMask(Canvas canvas,Mask m){
        RectF r=new RectF(m.left()*512,m.top()*512,m.right()*512,m.bottom()*512);
        Paint p=new Paint();p.setColor(m.mode()==1?Color.WHITE:Color.BLACK);
        if(m.mode()==2)p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        canvas.drawRect(r,p);
    }
    // scope: 0 = whole animation; 1 = all dialogue intervals; 2 = one selected cue.
    static boolean shouldCover(Mask mask,int scope,int selected,int active){return mask!=null&&(scope==0||(active>=0&&(scope==1||active==selected)));}
    static List<Workshop.Frame> apply(List<Workshop.Frame> frames,List<Cue> cues,Mask mask,int scope,int selected){
        Rect content=new Rect();for(Workshop.Frame f:frames)content.union(Workshop.bounds(f.image()));
        if(content.isEmpty())content.set(0,0,512,512);
        int total=0;for(Workshop.Frame f:frames)total+=f.ms();
        if(frames.size()==1){int id=active(cues,0);if(shouldCover(mask,scope,selected,id))coverFrame(frames.get(0).image(),mask);if(id>=0)draw(frames.get(0).image(),cues.get(id),content);return frames;}
        TreeSet<Integer> edges=new TreeSet<>();for(Cue cue:cues){if(cue.start()>0&&cue.start()<total)edges.add(cue.start());if(cue.end()>0&&cue.end()<total)edges.add(cue.end());}
        ArrayList<Workshop.Frame> out=new ArrayList<>();int elapsed=0;
        for(Workshop.Frame f:frames){
            int end=elapsed+f.ms(),at=elapsed;
            ArrayList<Integer> cuts=new ArrayList<>(edges.subSet(elapsed,false,end,false));cuts.add(end);
            ArrayList<Workshop.Frame> parts=new ArrayList<>();
            for(int i=0;i<cuts.size();i++){int cut=cuts.get(i);Bitmap image=i==0?f.image():f.image().copy(Bitmap.Config.ARGB_8888,true);parts.add(new Workshop.Frame(image,cut-at));at=cut;}
            at=elapsed;for(Workshop.Frame part:parts){int id=active(cues,at+part.ms()/2);if(shouldCover(mask,scope,selected,id))coverFrame(part.image(),mask);if(id>=0)draw(part.image(),cues.get(id),content);out.add(part);at+=part.ms();}
            elapsed=end;
        }
        return out;
    }
    static void draw(Bitmap bitmap,Cue cue,Rect content){
        if(Float.isFinite(cue.x())&&Float.isFinite(cue.y())){VisualLayout.text(new Canvas(bitmap),cue.text(),cue.style(),cue.size(),cue.x(),cue.y(),cue.font());return;}
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(FontCatalog.face(cue.font()));p.setTextAlign(Paint.Align.CENTER);
        float sz=Math.max(18,Math.min(96,cue.size())),width=Math.max(160,Math.min(470,content.width()-14));
        String[] lines;Paint.FontMetrics fm;float lineHeight,height;
        while(true){p.setTextSize(sz);lines=TextSticker.wrap(cue.text(),p,width);fm=p.getFontMetrics();lineHeight=(fm.descent-fm.ascent)*.94f;height=(lines.length-1)*lineHeight+fm.descent-fm.ascent;if(height<=Math.min(220,Math.max(85,content.height()-12))||sz<=18)break;sz-=2;}
        float y=cue.position()==0?content.top+8:cue.position()==1?content.centerY()-height/2:content.bottom-height-8;
        y=Math.max(4,Math.min(508-height,y));float x=content.centerX();x=Math.max(width/2+5,Math.min(507-width/2,x));
        int[] colors=StickerText.COLORS[Math.max(0,Math.min(StickerText.COLORS.length-1,cue.style()))];
        Paint outline=new Paint(p);outline.setStyle(Paint.Style.STROKE);outline.setStrokeJoin(Paint.Join.ROUND);outline.setStrokeWidth(Math.max(2.5f,sz*.085f));outline.setColor(colors[3]);
        Canvas c=new Canvas(bitmap);for(int i=0;i<lines.length;i++){float base=y-fm.ascent+i*lineHeight;c.drawText(lines[i],x,base,outline);p.setShader(new LinearGradient(0,base-sz,0,base+2,new int[]{colors[0],colors[1],colors[2]},null,Shader.TileMode.CLAMP));c.drawText(lines[i],x,base,p);}
    }
}

