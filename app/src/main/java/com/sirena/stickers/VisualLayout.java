package com.sirena.stickers;
import android.graphics.*;
import java.util.*;

final class VisualLayout {
    // The preview and exported frames use the same 512 x 512 coordinate space.
    record Spec(boolean square,float zoom,float x,float y,float[] contour,Bitmap photo){}
    static RectF rect(int w,int h,Spec s){
        float scale=(s.square()?512f/Math.min(w,h):496f/Math.max(w,h))*s.zoom();
        float width=w*scale,height=h*scale;
        return new RectF(s.x()*512-width/2,s.y()*512-height/2,s.x()*512+width/2,s.y()*512+height/2);
    }
    static void image(Canvas c,Bitmap src,Spec s){
        if(src==null||src.isRecycled())return;Bitmap b=s.photo()!=null?s.photo():src;
        RectF r=rect(b.getWidth(),b.getHeight(),s);
        c.save();c.clipRect(0,0,512,512);
        float[] a=s.contour();if(a!=null&&a.length>=6){Path path=new Path();path.moveTo(r.left+a[0]*r.width(),r.top+a[1]*r.height());for(int i=2;i<a.length;i+=2)path.lineTo(r.left+a[i]*r.width(),r.top+a[i+1]*r.height());path.close();c.clipPath(path);}
        c.drawBitmap(b,null,r,new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG));c.restore();
    }
    static List<Workshop.Frame> render(Workshop.Clip clip,boolean green,Spec spec)throws java.io.IOException{
        ArrayList<Workshop.Frame> out=new ArrayList<>();boolean visible=false;
        try{for(Workshop.Frame frame:clip.frames()){
            Bitmap b=Bitmap.createBitmap(512,512,Bitmap.Config.ARGB_8888),src=spec.photo()!=null?spec.photo():frame.image();
            Bitmap k=green?Workshop.keyed(src,true):src;
            try{image(new Canvas(b),k,new Spec(spec.square(),spec.zoom(),spec.x(),spec.y(),spec.contour(),null));}finally{if(k!=src)k.recycle();}
            if(!visible&&!Workshop.bounds(b).isEmpty())visible=true;out.add(new Workshop.Frame(b,frame.ms()));
        }if(!visible)throw new java.io.IOException("No quedó imagen dentro del recuadro. Ajustá posición o zoom.");return out;
        }catch(Exception e){for(Workshop.Frame frame:out)frame.image().recycle();throw e;}
    }
    static float defaultY(int pos){return pos==0?.14f:pos==1?.5f:.84f;}
    static float clamp(float f,float lo,float hi){return Math.max(lo,Math.min(hi,f));}
    static void text(Canvas c,String value,int style,int size,float x,float y){text(c,value,style,size,x,y,0);}
    static void text(Canvas c,String value,int style,int size,float x,float y,int font){
        if(value==null||value.trim().isEmpty())return;
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);p.setTypeface(FontCatalog.face(font));p.setTextAlign(Paint.Align.CENTER);
        float sz=clamp(size,18,160);String[] lines;Paint.FontMetrics fm;float height,line;
        while(true){p.setTextSize(sz);lines=TextSticker.wrap(value.trim(),p,470);fm=p.getFontMetrics();line=(fm.descent-fm.ascent)*.94f;height=(lines.length-1)*line+fm.descent-fm.ascent;if(height<=470||sz<=18)break;sz-=2;}
        int[] colors=StickerText.COLORS[Math.max(0,Math.min(StickerText.COLORS.length-1,style))];Paint edge=new Paint(p);edge.setStyle(Paint.Style.STROKE);edge.setStrokeJoin(Paint.Join.ROUND);edge.setStrokeWidth(Math.max(3,sz*.08f));edge.setColor(colors[3]);
        c.save();c.clipRect(0,0,512,512);float top=y*512-height/2;
        for(int i=0;i<lines.length;i++){float base=top-fm.ascent+i*line;c.drawText(lines[i],x*512,base,edge);p.setShader(new LinearGradient(0,base-sz,0,base+2,new int[]{colors[0],colors[1],colors[2]},null,Shader.TileMode.CLAMP));c.drawText(lines[i],x*512,base,p);}c.restore();
    }
}
