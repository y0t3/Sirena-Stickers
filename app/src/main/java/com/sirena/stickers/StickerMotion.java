package com.sirena.stickers;

import android.graphics.*;
import java.util.*;

/** Shared effects for text and still images; all drawing stays on transparent 512px frames. */
final class StickerMotion {
    static final String[] NAMES=MotionCatalog.NAMES;
    static final int FIRST=MotionCatalog.FIRST;
    static final String[] DESCRIPTIONS={"Sin movimiento.","Golpe de escala y líneas de impacto.","Canales de color y cortes digitales.","Halo eléctrico rosa y turquesa.","La figura aparece de lado a lado.","Gira sobre su eje y vuelve al frente.","Rastro de siluetas en movimiento.","Se desarma en piezas y se vuelve a unir.","Nace pequeño, crece, vibra con fuerza brevemente y queda quieto. El grito no se alarga con el sonido."};
    static String[] choices(int legacyId,String oldName){return MotionCatalog.choices(legacyId,oldName);}
    static int selectedId(int index,int legacyId){return MotionCatalog.selectedId(index,legacyId);}
    static int selectedIndex(int id){return MotionCatalog.selectedIndex(id);}
    static float clamp(float f){return Math.max(0,Math.min(1,f));}
    static float smooth(float f){f=clamp(f);return f*f*(3-2*f);}
    static float wave(float t){return (float)Math.sin(t*2*Math.PI);}
    static float pulse(float t,float center,float width){return 1-smooth(Math.abs(t-center)/width);}
    static Paint paint(){return new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);}
    static RectF placed(RectF base,float dx,float dy,float sx,float sy){
        float x=base.centerX()+dx,y=base.centerY()+dy,w=base.width()*sx/2,h=base.height()*sy/2;
        return new RectF(x-w,y-h,x+w,y+h);
    }
    static void tint(Canvas c,Bitmap b,Rect box,RectF dest,int color,int alpha){
        Paint p=paint();p.setAlpha(alpha);p.setColorFilter(new PorterDuffColorFilter(color,PorterDuff.Mode.SRC_IN));c.drawBitmap(b,box,dest,p);
    }
    static void image(Canvas c,Bitmap b,Rect box,RectF dest,Paint p){c.drawBitmap(b,box,dest,p);}
    static void effect(Canvas c,Bitmap b,Rect box,RectF base,int id,float t){
        Paint p=paint();float wave=wave(t);
        switch(id){
            case 10: { // squash, stretch, anticipation and a short comic impact burst
                float impact=pulse(t,.22f,.16f),settle=pulse(t,.46f,.16f),anticipation=pulse(t,.07f,.07f);
                RectF d=placed(base,0,-10*impact,1+.12f*impact-.07f*settle,1-.19f*anticipation+.12f*impact-.06f*settle);
                if(impact>.05f){
                    Paint rays=paint();rays.setStrokeWidth(5);rays.setStrokeCap(Paint.Cap.ROUND);
                    for(int k=0;k<12;k++){double a=k*Math.PI/6;float dx=(float)Math.cos(a),dy=(float)Math.sin(a);float x=256+dx*220,y=base.centerY()+dy*(base.height()/2+14);rays.setColor((k%2==0?0x00ffe43c:0x00ff488f)|((int)(190*impact)<<24));c.drawLine(x,y,x+dx*18*impact,y+dy*16*impact,rays);}
                }
                image(c,b,box,d,p);break;
            }
            case 11: { // irregular, brief channel splits and torn scanlines; the clean text returns
                float g=Math.max(pulse(t,.23f,.10f),pulse(t,.66f,.085f)),shift=19*g;
                if(g>.05f){tint(c,b,box,placed(base,-shift,2,1,1),0xff00e6ed,(int)(190*g));tint(c,b,box,placed(base,shift,-2,1,1),0xffff2ea1,(int)(190*g));}
                if(g>.2f){int bands=9;for(int k=0;k<bands;k++){c.save();float y=base.top+base.height()*k/bands;float z=base.top+base.height()*(k+1)/bands;c.clipRect(0,y,512,z);image(c,b,box,placed(base,((k%3)-1)*shift*.65f,0,1,1),p);c.restore();}}
                else image(c,b,box,base,p);break;
            }
            case 12: { // colored illuminated silhouette around the original alpha
                float power=.42f+.58f*(.5f+.5f*wave);float radius=4+7*power;
                for(int k=0;k<8;k++){double a=k*Math.PI/4;float x=(float)Math.cos(a)*radius,y=(float)Math.sin(a)*radius;
                    tint(c,b,box,placed(base,x,y,1,1),k<4?0xff26e9ff:0xffff31bb,(int)(38+42*power));}
                image(c,b,box,base,p);break;
            }
            case 13: { // moving geometric reveal, clipped to the artwork; no fill behind it
                float reveal=t<.12f?1:t<.24f?1-.86f*smooth((t-.12f)/.12f):.14f+.86f*smooth((t-.24f)/.40f);
                float edge=base.left+base.width()*reveal;
                c.save();c.clipRect(base.left,base.top,edge,base.bottom);image(c,b,box,base,p);c.restore();
                if(reveal<.995f){c.save();c.clipRect(Math.max(base.left,edge-16),base.top,edge,base.bottom);tint(c,b,box,base,0xff78f8ff,170);c.restore();}break;
            }
            case 14: { // perspective-style vertical-axis turn, always returns legible
                float turn=pulse(t,.24f,.23f),turn2=pulse(t,.76f,.23f);
                float k=Math.max(turn,turn2),sx=Math.max(.13f,1-.87f*k);
                c.save();c.translate(base.centerX(),base.centerY());c.skew(0,(turn>turn2?1:-1)*.12f*k);c.translate(-base.centerX(),-base.centerY());
                RectF d=placed(base,0,0,sx,1-.06f*k);image(c,b,box,d,p);
                if(k>.12f)tint(c,b,box,d,0xff171327,(int)(95*k));c.restore();break;
            }
            case 15: { // colorful ghost frames trail a small figure-eight
                for(int k=3;k>=1;k--){float delay=k*.055f,dx=24*wave(t-delay),dy=13*wave(2*(t-delay));
                    tint(c,b,box,placed(base,dx,dy,1,1),k%2==0?0xffff36ad:0xff1de9e0,90/k);}
                image(c,b,box,placed(base,24*wave,13*wave(2*t),1,1),p);break;
            }
            case 16: { // pixels briefly break apart and reassemble, retaining transparent areas
                float amount=pulse(t,.22f,.22f);if(amount<.025f){image(c,b,box,base,p);break;}
                final int rows=6,cols=6;
                for(int y=0;y<rows;y++)for(int x=0;x<cols;x++){
                    int l=box.left+box.width()*x/cols,r=box.left+box.width()*(x+1)/cols,top=box.top+box.height()*y/rows,bot=box.top+box.height()*(y+1)/rows;
                    if(r<=l||bot<=top)continue;
                    Rect part=new Rect(l,top,r,bot);
                    float dx=(x-2.5f)*12*amount,dy=(y-2.5f)*12*amount;
                    RectF d=new RectF(base.left+base.width()*x/cols+dx,base.top+base.height()*y/rows+dy,base.left+base.width()*(x+1)/cols+dx,base.top+base.height()*(y+1)/rows+dy);
                    p.setAlpha(255-(int)(75*amount));image(c,b,part,d,p);
                }break;
            }
            default:image(c,b,box,base,p);
        }
    }
    static void scream(Canvas c,Bitmap source,Rect box,RectF base,int frame,int elapsed,int duration){
        MotionCatalog.Scream m=MotionCatalog.scream(frame,elapsed,duration);
        float angle=m.rotation(),r=(float)Math.toRadians(angle),cs=Math.abs((float)Math.cos(r)),sn=Math.abs((float)Math.sin(r));
        float scale=Math.min(m.scale(),Math.min(466/(base.width()*cs+base.height()*sn),466/(base.height()*cs+base.width()*sn)));
        float halfW=(base.width()*cs+base.height()*sn)*scale/2,halfH=(base.height()*cs+base.width()*sn)*scale/2;
        float cx=Math.max(halfW+4,Math.min(508-halfW,base.centerX()+m.dx())),cy=Math.max(halfH+4,Math.min(508-halfH,base.centerY()+m.dy()));
        RectF dest=new RectF(cx-base.width()*scale/2,cy-base.height()*scale/2,cx+base.width()*scale/2,cy+base.height()*scale/2);
        c.save();c.rotate(angle,cx,cy);image(c,source,box,dest,paint());c.restore();
    }
    static List<Workshop.Frame> render(Bitmap source,Rect box,RectF placement,int effect,int duration){
        ArrayList<Workshop.Frame> frames=new ArrayList<>();
        int[] edges=effect==MotionCatalog.SCREAM?MotionCatalog.screamEdges(duration):null;
        int count=edges==null?MotionCatalog.frames(duration):edges.length-1;
        try{
            for(int i=0;i<count;i++){
                if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();
                Bitmap out=Bitmap.createBitmap(512,512,Bitmap.Config.ARGB_8888);
                int a=edges==null?MotionCatalog.edge(duration,count,i):edges[i],z=edges==null?MotionCatalog.edge(duration,count,i+1):edges[i+1];
                frames.add(new Workshop.Frame(out,z-a));if(effect==MotionCatalog.SCREAM)scream(new Canvas(out),source,box,placement,i,a,duration);else effect(new Canvas(out),source,box,placement,effect,i/(float)count);
            }
            return frames;
        }catch(RuntimeException|OutOfMemoryError e){for(Workshop.Frame f:frames)f.image().recycle();throw e;}
    }
}
