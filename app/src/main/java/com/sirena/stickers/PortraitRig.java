package com.sirena.stickers;
import android.graphics.*;
import java.util.*;
import java.io.IOException;

/** Experimental 2D rig calibrated to the supplied classic 512px portrait. */
final class PortraitRig {
    static final int SIZE=512,MESH=36;
    static final float PI=(float)Math.PI;
    static float sin(float t){return (float)Math.sin(t);}
    static float cos(float t){return (float)Math.cos(t);}
    static float influence(float x,float y,float cx,float cy,float rx,float ry){
        float dx=(x-cx)/rx,dy=(y-cy)/ry,v=1-dx*dx-dy*dy;
        return v>0?v*v:0;
    }
    static float smooth(float x){x=Math.max(0,Math.min(1,x));return x*x*(3-2*x);}
    static void draw(Canvas c,Bitmap art,SirenaRig.Options o,float phase){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        float t=phase*2*PI, armT=t*o.tempo();
        float blink=o.blink()?Math.max(0,1-Math.abs(phase-.42f)/.065f):0;
        blink=smooth(blink);
        float smile=o.smile()/100f;
        float tilt=o.head()?1.15f*PI/180f*sin(t):0;
        float[] verts=new float[(MESH+1)*(MESH+1)*2];int k=0;
        for(int row=0;row<=MESH;row++)for(int col=0;col<=MESH;col++){
            float x=SIZE*col/(float)MESH,y=SIZE*row/(float)MESH,dx=x,dy=y;
            // Local eyelid compression and subtle lip movement. The neck and clothing stay intact.
            float left=influence(x,y,227,139,34,20),right=influence(x,y,306,109,32,20);
            dy-=(y-139)*left*blink*.87f+(y-109)*right*blink*.87f;
            float mouth=influence(x,y,285,195,38,25);
            float opening=smile*(.35f+.65f*sin(t+.6f));
            dy+=(y-195)*mouth*opening*.28f;
            dy-=mouth*smile*1.7f*cos(t);
            // Feather tiny head rotation into the neck instead of moving a cut-out head.
            float w=smooth((278-y)/100f)*smooth((y-12)/30f);
            float angle=tilt*w,px=dx-286,py=dy-242;
            dx=286+px*cos(angle)-py*sin(angle);dy=242+px*sin(angle)+py*cos(angle);
            verts[k++]=dx;verts[k++]=dy;
        }
        c.drawBitmapMesh(art,MESH,MESH,verts,0,null,0,p);
        // Two independent articulated arms, both in front of the portrait, never through the face.
        float clap=.5f+.5f*cos(armT*2),gap=20+54*(1-clap);
        float wristY=341+4*sin(armT*2);
        arm(c,p,127,296,122+10*clap,392,256-gap,wristY,false);
        arm(c,p,430,309,422-12*clap,392,256+gap,wristY,true);
    }
    static void segment(Canvas c,Paint p,float ax,float ay,float bx,float by,float width){
        float dx=bx-ax,dy=by-ay,len=(float)Math.hypot(dx,dy);if(len<1)return;
        float nx=-dy/len,ny=dx/len;
        p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(width+1);
        p.setShader(null);p.setColor(0xffa55348);c.drawLine(ax,ay,bx,by,p);
        p.setStrokeWidth(width);
        p.setShader(new LinearGradient(ax+nx*width/2,ay+ny*width/2,ax-nx*width/2,ay-ny*width/2,new int[]{0xffb96b58,0xffffc4a2,0xffe38d73},new float[]{0,.43f,1},Shader.TileMode.CLAMP));
        c.drawLine(ax,ay,bx,by,p);p.setShader(null);p.setStyle(Paint.Style.FILL);
    }
    static void arm(Canvas c,Paint p,float sx,float sy,float ex,float ey,float wx,float wy,boolean right){
        segment(c,p,sx,sy,ex,ey,40);segment(c,p,ex,ey,wx,wy,31);
        c.save();c.translate(wx,wy);
        // Palms converge with the fingers pointing up, then separate with a small wrist rotation.
        float angle=(right?-1:1)*Math.min(17,Math.abs(wx-256)/5);c.rotate(angle);
        if(right)c.scale(-1,1);
        p.setShader(new LinearGradient(-18,0,18,0,new int[]{0xffb96556,0xffffc7a4,0xffe58f75},new float[]{0,.45f,1},Shader.TileMode.CLAMP));
        Path hand=new Path();hand.moveTo(-14,8);hand.cubicTo(-17,-2,-17,-10,-22,-21);
        hand.cubicTo(-27,-32,-22,-37,-17,-28);hand.lineTo(-12,-19);
        hand.lineTo(-11,-51);hand.quadTo(-7,-60,-4,-51);hand.lineTo(-4,-58);
        hand.quadTo(0,-65,3,-58);hand.lineTo(4,-56);
        hand.quadTo(8,-62,11,-53);hand.lineTo(12,-49);
        hand.quadTo(16,-53,18,-45);hand.lineTo(18,-15);
        hand.quadTo(17,0,12,8);hand.close();c.drawPath(hand,p);
        p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(1.15f);p.setColor(0xffc97967);
        c.drawLine(-4,-50,-4,-30,p);c.drawLine(4,-51,4,-29,p);c.drawLine(11,-46,11,-26,p);
        p.setStyle(Paint.Style.FILL);c.restore();
    }
    static byte[] encode(Bitmap art,SirenaRig.Options o)throws Exception{
        for(int fps:new int[]{15,12,10,8}){
            ArrayList<Workshop.Frame> frames=new ArrayList<>();
            try{
                int count=fps*2;
                for(int i=0;i<count;i++){
                    Bitmap b=Bitmap.createBitmap(SIZE,SIZE,Bitmap.Config.ARGB_8888);
                    draw(new Canvas(b),art,o,i/(float)count);
                    frames.add(new Workshop.Frame(b,Math.round((i+1)*2000f/count)-Math.round(i*2000f/count)));
                }
                if(!o.phrase().trim().isEmpty())StickerText.apply(frames,new StickerText.Options(o.phrase(),o.palette(),2,72));
                return Workshop.encode(frames);
            }catch(IOException e){if(fps==8)throw e;}finally{for(Workshop.Frame frame:frames)frame.image().recycle();}
        }
        throw new IOException("No se pudo generar el sticker");
    }
}
