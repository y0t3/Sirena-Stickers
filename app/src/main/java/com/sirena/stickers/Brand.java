package com.sirena.stickers;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.View;
import android.widget.*;
final class Brand {
    static final int BG=0xff171122,CARD=0xff281b3d,PINK=0xffff2d97,VIOLET=0xff6526ac,CYAN=0xff22e4ed,YELLOW=0xffffdf43,WHITE=0xfffff8fb,MUTED=0xffcfbfdc,INK=0xff201031;
    static final Typeface DISPLAY=Typeface.create("sans-serif-black",Typeface.BOLD_ITALIC),BODY=Typeface.create("sans-serif",Typeface.NORMAL),BOLD=Typeface.create("sans-serif-medium",Typeface.NORMAL);
    static int dp(Context c,int x){return Math.round(x*c.getResources().getDisplayMetrics().density);}
    static GradientDrawable panel(Context c,int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,radius));return d;}
    static GradientDrawable outline(Context c,int color,int edge,int radius){GradientDrawable d=panel(c,color,radius);d.setStroke(dp(c,1),edge);return d;}
    static void action(Button b,int color,int ink){b.setAllCaps(false);b.setTextColor(ink);b.setTypeface(BOLD);b.setTextSize(15);b.setMinHeight(0);b.setMinimumHeight(0);b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(b.getContext(),8),dp(b.getContext(),4),dp(b.getContext(),8),dp(b.getContext(),4));b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),panel(b.getContext(),color,13),null));}
    static void type(TextView v,int sp,boolean title){v.setTypeface(title?DISPLAY:BODY);v.setTextSize(sp);}
    static final class Artwork extends View {
        final Paint p=new Paint(3);final boolean splash;
        Artwork(Context c,boolean splash){super(c);this.splash=splash;setContentDescription("StickerLab. Stickers, memes y más.");}
        void fill(Canvas c,int color,float l,float t,float r,float b){p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRect(l,t,r,b,p);}
        void oval(Canvas c,int color,float l,float t,float r,float b){p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawOval(l,t,r,b,p);}
        void poly(Canvas c,int color,float... xy){Path a=new Path();a.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)a.lineTo(xy[i],xy[i+1]);a.close();p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawPath(a,p);}
        void line(Canvas c,int color,float w,float... xy){p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);Path a=new Path();a.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)a.lineTo(xy[i],xy[i+1]);c.drawPath(a,p);p.setStyle(Paint.Style.FILL);}
        void mascot(Canvas c,float x,float y,float scale,boolean cat){c.save();c.translate(x,y);c.scale(scale,scale);
            oval(c,WHITE,-6,10,105,112);
            if(cat){poly(c,WHITE,-5,46,5,-4,43,21,65,18,96,-4,105,50);poly(c,0xffb77f61,0,42,10,4,43,27,65,25,91,4,99,49);poly(c,0xffedabb3,13,12,17,36,34,28);poly(c,0xffedabb3,87,13,69,29,87,35);}
            else{oval(c,WHITE,-9,5,38,78);oval(c,WHITE,63,5,110,78);oval(c,0xffc88c4e,-4,10,32,72);oval(c,0xffc88c4e,69,10,105,72);}
            oval(c,cat?0xffdba282:0xffffbc64,0,19,100,106);oval(c,0xffffe3bf,23,61,77,105);
            if(cat){line(c,0xff8e553d,4,43,23,48,34);line(c,0xff8e553d,4,58,23,54,34);}
            c.save();c.rotate(-8,50,46);fill(c,INK,4,31,96,39);fill(c,INK,9,37,46,59);fill(c,INK,54,37,91,59);
            for(int i=0;i<3;i++){fill(c,WHITE,14+i*6,41+i*4,19+i*6,46+i*4);fill(c,WHITE,59+i*6,41+i*4,64+i*6,46+i*4);}c.restore();
            poly(c,0xff7c3546,43,64,57,64,50,71);
            if(cat){oval(c,INK,35,74,67,103);oval(c,0xffee7795,42,92,60,101);fill(c,WHITE,42,76,60,81);}else{line(c,INK,3,36,80,49,85,64,76);line(c,INK,3,49,85,51,90);}c.restore();}
        void wordmark(Canvas c,float center,float baseline,float size){p.setTypeface(DISPLAY);p.setTextSize(size);float a=p.measureText("Sticker"),b=p.measureText("Lab"),x=center-(a+b)/2;
            p.setStrokeJoin(Paint.Join.ROUND);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(size*.20f);p.setColor(INK);c.drawText("StickerLab",x+1,baseline+3,p);p.setStrokeWidth(size*.15f);p.setColor(WHITE);c.drawText("StickerLab",x,baseline,p);p.setStyle(Paint.Style.FILL);p.setColor(INK);c.drawText("Sticker",x,baseline,p);p.setColor(PINK);c.drawText("Lab",x+a,baseline,p);}
        void caption(Canvas c,String s,float center,float y,float size,int color){p.setTypeface(BOLD);p.setTextSize(size);p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawText(s,center-p.measureText(s)/2,y,p);}
        void crown(Canvas c,float x,float y,float scale){c.save();c.translate(x,y);c.scale(scale,scale);line(c,YELLOW,4,0,9,0,0,12,9,23,-4,32,9,43,0,40,18,4,18,0,9);c.restore();}
        @Override protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;float lw=splash?320:400,lh=splash?420:134;c.save();c.scale(w/lw,h/lh);
            Path round=new Path();round.addRoundRect(new RectF(0,0,lw,lh),18,18,Path.Direction.CW);c.clipPath(round);fill(c,INK,0,0,lw,lh);poly(c,0xff8b22b8,0,0,lw*.37f,0,lw*.15f,lh,0,lh);poly(c,PINK,0,0,lw*.17f,0,lw*.02f,lh*.47f);poly(c,0xff6722a2,lw,0,lw*.65f,lh,lw,lh);poly(c,PINK,lw,lh*.47f,lw*.85f,lh,lw,lh);poly(c,CYAN,lw,0,lw*.91f,0,lw*.97f,lh*.24f);
            for(int y=5;y<lh;y+=9)for(int x=5;x<lw;x+=9)if(x<lw*.18f||x>lw*.82f)oval(c,0x66301153,x,y,x+3,y+3);
            if(splash){crown(c,49,71,1.2f);mascot(c,29,110,1.25f,true);mascot(c,169,122,1.16f,false);wordmark(c,160,288,43);poly(c,YELLOW,29,308,291,301,282,333,39,337);caption(c,"Stickers, memes y más",160,326,17,INK);line(c,CYAN,5,118,358,201,349);caption(c,"by Guiy0t3",160,393,13,WHITE);}
            else{mascot(c,4,37,.78f,true);mascot(c,319,43,.72f,false);crown(c,29,10,.83f);wordmark(c,200,63,36);poly(c,YELLOW,103,80,296,75,290,103,109,106);caption(c,"Stickers, memes y más",200,96,12.5f,INK);line(c,CYAN,3.5f,170,120,230,115);}c.restore();}
    }
}
