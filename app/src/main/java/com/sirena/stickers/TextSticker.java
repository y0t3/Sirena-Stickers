package com.sirena.stickers;

import android.graphics.*;
import java.util.*;
import java.io.IOException;

final class TextSticker {
    static final int SIZE=512;
    static final String[] EFFECTS=StickerMotion.NAMES;
    static final String[] LEGACY={"Estático","Pop","Rebote","Pulso","Vibración","Entrada lateral","Brillo"};
    record Options(String phrase,int palette,int position,int size,int effect,int duration,int font,boolean border,boolean depth,boolean shadow,int background,float x,float y,float zoom,int borderStrength,int depthStrength,int shadowStrength){
        Options(String phrase,int palette,int position,int size,int effect,int duration,int font,boolean border,boolean depth,boolean shadow,int background){
            this(phrase,palette,position,size,effect,duration,font,border,depth,shadow,background,Float.NaN,Float.NaN,1,65,65,65);
        }
    }
    static float strength(int v){return Math.max(0,Math.min(100,v))/100f;}
    static Rect bounds(Bitmap b){Rect box=Workshop.bounds(b);if(!box.isEmpty()){box.inset(-2,-2);box.intersect(0,0,SIZE,SIZE);}return box;}
    static RectF placement(Options o,Rect box){
        TextPlacement.Box r=TextPlacement.place(box.width(),box.height(),o.position(),o.effect(),o.x(),o.y(),o.zoom());
        return new RectF(r.left(),r.top(),r.right(),r.bottom());
    }
    static int mix(int a,int b,float t){
        return Color.rgb(Math.round(Color.red(a)*(1-t)+Color.red(b)*t),Math.round(Color.green(a)*(1-t)+Color.green(b)*t),Math.round(Color.blue(a)*(1-t)+Color.blue(b)*t));
    }
    static String[] wrap(String s,Paint p,float limit){
        ArrayList<String> lines=new ArrayList<>();
        for(String paragraph:s.split("\n",-1)){
            if(paragraph.trim().isEmpty()){lines.add("");continue;}
            String line="";
            for(String word:paragraph.trim().split("\\s+")){
                String candidate=line.isEmpty()?word:line+" "+word;
                if(p.measureText(candidate)<=limit){line=candidate;continue;}
                if(!line.isEmpty()){lines.add(line);line="";}
                for(int i=0;i<word.length();){
                    int cp=word.codePointAt(i);String glyph=new String(Character.toChars(cp));i+=Character.charCount(cp);
                    if(!line.isEmpty()&&p.measureText(line+glyph)>limit){lines.add(line);line="";}
                    line+=glyph;
                }
            }
            if(!line.isEmpty())lines.add(line);
        }
        return lines.toArray(new String[0]);
    }
    static Bitmap base(Options o)throws IOException{
        String phrase=o.phrase().trim();if(phrase.isEmpty())throw new IOException("Escribí una frase");
        Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        fill.setTypeface(FontCatalog.face(o.font()));fill.setTextAlign(Paint.Align.CENTER);
        // Use the largest readable text that fits both axes. Long words wrap as needed.
        float target=Math.max(42,Math.min(100,o.size()))/100f;
        // Leave space for the strongest combined styles, before the alpha crop.
        float extra=o.shadow()?22:0;extra+=o.depth()?13:0;extra+=o.border()?8:0;
        float maxW=(o.background()==0?454-extra*2:414-extra*1.4f)*target,maxH=(o.background()==0?430-extra*2:390-extra*1.4f)*target,size=200*target;
        String[] lines;float lineHeight,height;
        while(true){
            fill.setTextSize(size);lines=wrap(phrase,fill,maxW);
            Paint.FontMetrics fm=fill.getFontMetrics();lineHeight=(fm.descent-fm.ascent)*.94f;
            height=(lines.length-1)*lineHeight+fm.descent-fm.ascent;
            float widest=0;for(String l:lines)widest=Math.max(widest,fill.measureText(l));
            if(widest<=maxW&&height<=maxH&&lines.length<=12)break;
            size-=2;if(size<12)throw new IOException("Frase demasiado larga: acortala o reducí los saltos de línea");
        }
        Bitmap b=Bitmap.createBitmap(SIZE,SIZE,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);int[] colors=StickerText.COLORS[Math.max(0,Math.min(StickerText.COLORS.length-1,o.palette()))];
        float borderPower=strength(o.borderStrength()),depthPower=strength(o.depthStrength()),shadowPower=strength(o.shadowStrength());
        float stroke=Math.max(3,Math.min(26,size*(.055f+.20f*borderPower)));
        int steps=Math.round(Math.max(4,Math.min(27,size*(.045f+.21f*depthPower))));
        Paint outline=new Paint(fill);outline.setStyle(Paint.Style.STROKE);outline.setStrokeJoin(Paint.Join.ROUND);outline.setStrokeWidth(stroke);outline.setColor(colors[3]);
        Paint relief=new Paint(fill);
        int dark=mix(colors[3],0xff100b18,.52f),lit=mix(colors[3],colors[1],.40f);
        Paint shade=new Paint(fill);shade.setColor(Color.argb(Math.round(95+125*shadowPower),0,0,0));
        float blur=4+12*shadowPower,offset=5+10*shadowPower;
        shade.setMaskFilter(new BlurMaskFilter(blur,BlurMaskFilter.Blur.NORMAL));
        if(o.border()){shade.setStyle(Paint.Style.FILL_AND_STROKE);shade.setStrokeWidth(stroke);}
        float top=(SIZE-height)/2;float baseline=top-fill.getFontMetrics().ascent;
        if(o.background()!=0){float widest=0;for(String l:lines)widest=Math.max(widest,fill.measureText(l));Paint paper=new Paint(Paint.ANTI_ALIAS_FLAG);paper.setColor(o.background()==1?Color.WHITE:o.background()==2?0xfffff1d5:o.background()==3?0xff161616:0xffffdf51);
            RectF r=new RectF(256-widest/2-24,top-20,256+widest/2+24,top+height+22);c.drawRoundRect(r,o.background()==1?6:18,o.background()==1?6:18,paper);}
        // Render complete shadow and depth passes before any front faces.
        if(o.shadow())for(int i=0;i<lines.length;i++)c.drawText(lines[i],256+offset*.7f+(o.depth()?steps*.45f:0),baseline+i*lineHeight+offset+(o.depth()?steps*.45f:0),shade);
        if(o.depth())for(int d=steps;d>=1;d--){
            relief.setColor(mix(lit,dark,d/(float)steps));
            for(int i=0;i<lines.length;i++)c.drawText(lines[i],256+d*.65f,baseline+i*lineHeight+d,relief);
        }
        for(int i=0;i<lines.length;i++){
            float y=baseline+i*lineHeight;
            if(o.border())c.drawText(lines[i],256,y,outline);
            fill.setShader(new LinearGradient(0,y-size,0,y+3,new int[]{colors[0],colors[1],colors[2]},new float[]{0,.45f,1},Shader.TileMode.CLAMP));
            c.drawText(lines[i],256,y,fill);
        }
        return b;
    }
    static byte[] create(Options o)throws Exception{List<Workshop.Frame> frames=render(o);try{return Workshop.encodeMotion(frames).bytes();}finally{for(Workshop.Frame f:frames)f.image().recycle();}}
    static List<Workshop.Frame> render(Options o)throws Exception{
        Bitmap base=base(o);try{return render(o,base);}finally{base.recycle();}
    }
    static List<Workshop.Frame> render(Options o,Bitmap base)throws Exception{
        ArrayList<Workshop.Frame> frames=new ArrayList<>();
        try{
            Rect box=bounds(base);if(box.isEmpty())throw new IOException("No quedó texto visible");
            RectF placement=placement(o,box);
            int duration=Math.max(1000,Math.min(9800,o.duration()));
            if(o.effect()>=StickerMotion.FIRST){
                return StickerMotion.render(base,box,placement,o.effect(),duration);
            }
            int count=o.effect()==0?1:Math.min(60,duration/100);
            Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
            float bw=placement.width(),bh=placement.height(),centerX=placement.centerX(),centerY=placement.centerY();
            for(int i=0;i<count;i++){
                float t=count==1?0:i/(float)(count-1),wave=(float)Math.sin(2*Math.PI*t),s=1,dx=0,dy=0;
                switch(o.effect()){
                    case 1: s=t<.2f?.7f+.3f*(float)Math.sin(t/.2f*Math.PI/2):t<.4f?1-.09f*(float)Math.sin((t-.2f)/.2f*Math.PI):1;break;
                    case 2: dy=-Math.abs((float)Math.sin(2*Math.PI*t))*Math.min(28,Math.max(0,centerY-bh/2-5));break;
                    case 3: s=.88f+.12f*(.5f+.5f*(float)Math.cos(2*Math.PI*t));break;
                    case 4: dx=13*(float)Math.sin(8*Math.PI*t);dy=3*wave;break;
                    case 5: dx=t<.32f?-(SIZE*.42f)*(1-t/.32f)*(1-t/.32f):0;break;
                }
                Bitmap out=Bitmap.createBitmap(SIZE,SIZE,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(out);
                RectF dest=new RectF(centerX+dx-bw*s/2,centerY+dy-bh*s/2,centerX+dx+bw*s/2,centerY+dy+bh*s/2);
                canvas.drawBitmap(base,box,dest,paint);
                if(o.effect()==6){
                    // A moving light streak clipped to the existing alpha, never an opaque background.
                    Paint shine=new Paint(Paint.ANTI_ALIAS_FLAG);float x=-90+(SIZE+180)*t;
                    shine.setShader(new LinearGradient(x-75,0,x+75,0,new int[]{0x00ffffff,0x9affffff,0x00ffffff},null,Shader.TileMode.CLAMP));
                    shine.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));canvas.drawRect(0,0,SIZE,SIZE,shine);
                }
                frames.add(new Workshop.Frame(out,count==1?100:duration*(i+1)/count-duration*i/count));
            }
            return frames;
        }catch(Exception|OutOfMemoryError e){for(Workshop.Frame frame:frames)frame.image().recycle();throw e;}
    }
}
