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
        Artwork(Context c,boolean splash){super(c);this.splash=splash;setContentDescription("Y0Sticker. Si hay foto, hay sticker...");}
        void fill(Canvas c,int color,float l,float t,float r,float b){p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRect(l,t,r,b,p);}
        void oval(Canvas c,int color,float l,float t,float r,float b){p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawOval(l,t,r,b,p);}
        void poly(Canvas c,int color,float... xy){Path a=new Path();a.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)a.lineTo(xy[i],xy[i+1]);a.close();p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawPath(a,p);}
        void line(Canvas c,int color,float w,float... xy){p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);Path a=new Path();a.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)a.lineTo(xy[i],xy[i+1]);c.drawPath(a,p);p.setStyle(Paint.Style.FILL);}
        void mascot(Canvas c,float x,float y,float scale,boolean beer){c.save();c.translate(x,y);c.scale(scale,scale);
            if(beer){
                poly(c,WHITE,9,10,92,10,88,91,75,108,26,108,13,91);
                poly(c,0xffffc62d,15,25,86,25,81,91,70,100,31,100,20,91);
                poly(c,0xfff39413,66,34,81,35,76,90,65,97);fill(c,0xffffe895,27,42,32,85);
                for(int i=0;i<5;i++)oval(c,WHITE,11+i*16,8-(i%2)*4,35+i*16,31);oval(c,0xffffe5b6,24,8,51,19);
                line(c,INK,7,10,47,10,26,22,12,76,12,91,27,91,48);oval(c,INK,1,32,20,66);oval(c,INK,81,32,99,66);oval(c,0xff693ab3,4,39,14,58);oval(c,0xff693ab3,87,39,96,58);
                fill(c,INK,19,37,82,43);poly(c,INK,20,40,48,40,44,57,26,57);poly(c,INK,53,40,82,40,76,57,57,57);line(c,WHITE,3,27,43,38,52);line(c,WHITE,3,61,43,72,52);oval(c,INK,35,63,69,83);fill(c,WHITE,39,64,65,69);oval(c,0xffed7290,44,75,60,81);line(c,INK,4,92,61,84,79,69,80);
            }else{
                oval(c,WHITE,2,3,96,109);poly(c,WHITE,8,95,22,69,73,69,99,107,2,107);poly(c,0xffaaa9b1,8,105,22,75,43,69,68,70,94,105);
                oval(c,0xffe4b294,23,13,80,78);poly(c,0xff62423c,18,32,15,16,34,9,30,3,58,10,70,3,82,18,83,48,69,31,56,22,49,38,41,25,30,38);
                line(c,INK,4,29,36,41,35);line(c,INK,4,53,34,64,36);oval(c,INK,32,38,39,45);oval(c,INK,54,38,61,45);
                line(c,0xff4e5068,7,21,39,22,19,40,8,63,8,78,23,78,50);oval(c,0xff394253,67,29,87,58);oval(c,0xff6e8ba5,71,34,83,53);
                c.save();c.rotate(-28,42,62);poly(c,WHITE,24,44,60,44,56,77,29,77);poly(c,0xffffbb30,27,50,57,50,53,74,31,74);fill(c,WHITE,27,44,57,51);c.restore();oval(c,0xffe4b294,13,57,31,77);line(c,0xff5e5d70,4,40,78,47,95);line(c,0xff5e5d70,4,62,78,55,95);
            }c.restore();}
        void wordmark(Canvas c,float center,float baseline,float size){p.setTypeface(DISPLAY);p.setTextSize(size);float a=p.measureText("Y0"),b=p.measureText("Sticker"),x=center-(a+b)/2;
            p.setStrokeJoin(Paint.Join.ROUND);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(size*.20f);p.setColor(INK);c.drawText("Y0Sticker",x+1,baseline+3,p);p.setStrokeWidth(size*.15f);p.setColor(WHITE);c.drawText("Y0Sticker",x,baseline,p);p.setStyle(Paint.Style.FILL);p.setColor(CYAN);c.drawText("Y0",x,baseline,p);p.setColor(PINK);c.drawText("Sticker",x+a,baseline,p);}
        void caption(Canvas c,String s,float center,float y,float size,int color){p.setTypeface(BOLD);p.setTextSize(size);p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawText(s,center-p.measureText(s)/2,y,p);}
        void crown(Canvas c,float x,float y,float scale){c.save();c.translate(x,y);c.scale(scale,scale);line(c,YELLOW,4,0,9,0,0,12,9,23,-4,32,9,43,0,40,18,4,18,0,9);c.restore();}
        @Override protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;float lw=splash?320:400,lh=splash?420:134;c.save();c.scale(w/lw,h/lh);
            Path round=new Path();round.addRoundRect(new RectF(0,0,lw,lh),18,18,Path.Direction.CW);c.clipPath(round);fill(c,INK,0,0,lw,lh);poly(c,0xff8b22b8,0,0,lw*.37f,0,lw*.15f,lh,0,lh);poly(c,PINK,0,0,lw*.17f,0,lw*.02f,lh*.47f);poly(c,0xff6722a2,lw,0,lw*.65f,lh,lw,lh);poly(c,PINK,lw,lh*.47f,lw*.85f,lh,lw,lh);poly(c,CYAN,lw,0,lw*.91f,0,lw*.97f,lh*.24f);
            for(int y=5;y<lh;y+=9)for(int x=5;x<lw;x+=9)if(x<lw*.18f||x>lw*.82f)oval(c,0x66301153,x,y,x+3,y+3);
            if(splash){crown(c,49,71,1.2f);mascot(c,29,110,1.25f,true);mascot(c,169,122,1.16f,false);wordmark(c,160,288,43);poly(c,YELLOW,29,308,291,301,282,333,39,337);caption(c,"Si hay foto, hay sticker..",160,326,17,INK);line(c,CYAN,5,118,358,201,349);caption(c,"by Guiy0t3",160,393,13,WHITE);}
            else{mascot(c,4,37,.78f,true);mascot(c,319,43,.72f,false);crown(c,29,10,.83f);wordmark(c,200,63,36);poly(c,YELLOW,103,80,296,75,290,103,109,106);caption(c,"Si hay foto, hay sticker..",200,96,12.5f,INK);line(c,CYAN,3.5f,170,120,230,115);}c.restore();}
    }
}
