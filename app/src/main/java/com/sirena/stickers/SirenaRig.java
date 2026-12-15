package com.sirena.stickers;
import android.graphics.*;
import java.util.*;

final class SirenaRig {
    record Options(int motion,int tempo,int smile,boolean blink,boolean head,boolean santa,String phrase,int palette){}
    static final int SKIN=0xffffc5a4,EDGE=0xff9a4b4e,HAIR=0xffa32d32,DEEP=0xff631a32,GOLD=0xffffd16b;
    static void oval(Canvas c,Paint p,float x,float y,float w,float h,int color){p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawOval(x,y,x+w,y+h,p);}
    static void line(Canvas c,Paint p,float x,float y,float xx,float yy,float width,int color){p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(color);c.drawLine(x,y,xx,yy,p);p.setStyle(Paint.Style.FILL);}
    static void path(Canvas c,Paint p,Path q,int color){p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawPath(q,p);}
    static float sin(double x){return (float)Math.sin(x);}
    static void arm(Canvas c,Paint p,float sx,float sy,float ex,float ey,float hx,float hy,boolean santa){
        int sleeve=santa?0xffc9254b:0xffa92e9f;
        line(c,p,sx,sy,ex,ey,58,EDGE);line(c,p,sx,sy,ex,ey,52,sleeve);
        line(c,p,ex,ey,hx,hy,43,EDGE);line(c,p,ex,ey,hx,hy,37,SKIN);
        float angle=(float)Math.toDegrees(Math.atan2(hy-ey,hx-ex))+90;
        c.save();c.translate(hx,hy);c.rotate(angle);
        oval(c,p,-19,-36,38,54,EDGE);oval(c,p,-16,-34,32,48,SKIN);
        oval(c,p,-22,-13,14,22,SKIN);
        for(int i=0;i<3;i++)line(c,p,-9+i*8,-27,-9+i*8,-13,1.5f,0xffdb957d);
        c.restore();
    }
    static void draw(Canvas c,Options o,float phase){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        float t=phase*(float)(2*Math.PI),s=sin(t);
        float clap=.5f+.5f*(float)Math.cos(t*2);float breath=2*sin(t);
        c.save();c.translate(0,breath);
        // Long hair behind the torso, then torso, arms and independent face.
        oval(c,p,114,47,284,376,DEEP);oval(c,p,125,48,260,350,HAIR);
        Path dress=new Path();dress.moveTo(180,285);dress.cubicTo(124,298,133,354,105,474);dress.quadTo(256,508,407,474);dress.cubicTo(379,354,388,298,332,285);dress.close();
        path(c,p,dress,o.santa()?0xffcb2246:0xff9d238f);
        oval(c,p,220,252,72,80,EDGE);oval(c,p,225,252,62,76,SKIN);
        Path collar=new Path();collar.moveTo(174,292);collar.quadTo(256,356,338,292);collar.lineTo(350,316);collar.quadTo(256,380,162,316);collar.close();path(c,p,collar,o.santa()?0xfffff5ee:0xffe766c7);
        float leftX=256-(17+70*(1-clap)),rightX=256+(17+70*(1-clap)),handY=344+5*sin(t*2);
        if(o.motion()==1){leftX=150;rightX=423+16*sin(t*2);handY=225+3*(float)Math.cos(t*2);}
        if(o.motion()==2){leftX=200-8*s;rightX=312+8*s;handY=350;}
        arm(c,p,166,316,112,396,leftX,o.motion()==1?425:handY,o.santa());
        if(o.motion()!=1)arm(c,p,346,316,400,396,rightX,handY,o.santa());
        c.save();c.rotate(o.head()?2.2f*sin(t):0,256,251);
        oval(c,p,147,69,218,222,EDGE);oval(c,p,151,70,210,215,SKIN);
        oval(c,p,142,155,29,48,SKIN);oval(c,p,341,155,29,48,SKIN);
        // Face, brows, independently blinking eyelids and smile.
        float blink=o.blink()?Math.max(0,1-Math.abs(phase-.37f)/.035f):0;
        for(int side=-1;side<=1;side+=2){
            float x=256+side*49;
            line(c,p,x-19,143,x+19,140,5,DEEP);
            if(blink>.75f){line(c,p,x-22,166,x+22,166,4,DEEP);}
            else{float h=30*(1-blink);oval(c,p,x-24,166-h/2,48,h,0xfffff8f3);oval(c,p,x-10,166-h/2,20,h,0xff368967);oval(c,p,x-5,166-h/3,10,h*.66f,0xff252236);oval(c,p,x-5,162-h/3,6,6,Color.WHITE);}
            oval(c,p,x-21,193,42,19,0x35e85b76);
        }
        line(c,p,254,177,249,193,3,0xffd78c79);
        float open=4+o.smile()/100f*(11+7*sin(t+.7));
        Path mouth=new Path();mouth.moveTo(226,218);mouth.quadTo(256,226,286,218);mouth.quadTo(256,231+open,226,218);mouth.close();path(c,p,mouth,0xff8f3046);
        if(open>8){Path tooth=new Path();tooth.moveTo(233,221);tooth.quadTo(256,227,279,221);tooth.quadTo(256,233,233,221);tooth.close();path(c,p,tooth,0xfffffaf4);}
        Path fringe=new Path();fringe.moveTo(142,167);fringe.cubicTo(108,48,203,26,256,56);fringe.cubicTo(334,25,397,89,360,159);fringe.cubicTo(338,106,300,85,277,86);fringe.cubicTo(238,145,194,122,153,177);fringe.close();path(c,p,fringe,HAIR);
        Path shine=new Path();shine.moveTo(149,118);shine.cubicTo(172,64,219,64,247,70);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(8);p.setColor(0xffe96754);p.setStrokeCap(Paint.Cap.ROUND);c.drawPath(shine,p);p.setStyle(Paint.Style.FILL);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(7);p.setColor(GOLD);c.drawOval(142,190,169,232,p);c.drawOval(343,190,370,232,p);p.setStyle(Paint.Style.FILL);
        if(o.santa()){
            Path hat=new Path();hat.moveTo(145,91);hat.cubicTo(153,15,256,7,318,31);hat.quadTo(371,48,377,94);hat.lineTo(332,85);hat.quadTo(241,68,145,91);hat.close();path(c,p,hat,0xffd72b4c);
            line(c,p,145,93,333,84,28,0xfffff4ed);oval(c,p,353,72,44,44,0xfffff4ed);
        }
        c.restore();
        // Wave stays outside the face silhouette; draw the raised arm in front of the hair.
        if(o.motion()==1)arm(c,p,346,316,411,320,rightX,handY,o.santa());
        oval(c,p,244,332,24,23,GOLD);c.restore();
    }
    static byte[] encode(Options o)throws Exception{
        for(int fps:new int[]{15,10,8}){
            ArrayList<Workshop.Frame> frames=new ArrayList<>();
            try{
                int duration=2000, count=fps*2;
                for(int i=0;i<count;i++){
                    Bitmap b=Bitmap.createBitmap(512,512,Bitmap.Config.ARGB_8888);
                    // Tempo controls repetitions, not rendering rate.
                    float phase=(i/(float)count)*o.tempo();
                    draw(new Canvas(b),o,phase-(float)Math.floor(phase));
                    frames.add(new Workshop.Frame(b,Math.round((i+1)*duration/(float)count)-Math.round(i*duration/(float)count)));
                }
                if(!o.phrase().trim().isEmpty())StickerText.apply(frames,new StickerText.Options(o.phrase(),o.palette(),2,72));
                return Workshop.encode(frames);
            }catch(java.io.IOException e){if(fps==8)throw e;}finally{for(Workshop.Frame f:frames)f.image().recycle();}
        }
        throw new java.io.IOException("No se pudo generar");
    }
}
