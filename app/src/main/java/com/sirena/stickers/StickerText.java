package com.sirena.stickers;
import android.graphics.*;
import java.util.*;

final class StickerText {
    record Options(String phrase,int style,int position,int size,float x,float y,int font){Options(String phrase,int style,int position,int size){this(phrase,style,position,size,Float.NaN,Float.NaN,0);} Options(String phrase,int style,int position,int size,float x,float y){this(phrase,style,position,size,x,y,0);}}
    static final String[] STYLES={"Rosa + violeta","Violeta","Fucsia","Dorado","Blanco con borde negro","Negro","Amarillo","Rojo","Azul","Verde"};
    static final int[][] COLORS={{0xffffd3fa,0xfff13caa,0xff8423c8,0xff3e125f},{0xfff2deff,0xffad6aff,0xff7939d5,0xff351157},{0xfffff1ff,0xffff76bd,0xffd72783,0xff69194b},{0xfffff6d4,0xffffcb66,0xffee923c,0xff61351e},{0xffffffff,0xffffffff,0xffffffff,0xff111111},{0xff111111,0xff111111,0xff111111,0xffffffff},{0xfffff278,0xffffdf38,0xffffdf38,0xff161616},{0xffff8989,0xffe42e2e,0xffa91010,0xff222222},{0xffb2dbff,0xff3992ff,0xff1855b7,0xff142940},{0xffc9ff98,0xff62dd47,0xff279b35,0xff173a24}};
    static void apply(List<Workshop.Frame> frames,Options opt){
        if(opt.phrase().trim().isEmpty())return;
        if(Float.isFinite(opt.x())&&Float.isFinite(opt.y())){for(Workshop.Frame frame:frames)VisualLayout.text(new Canvas(frame.image()),opt.phrase(),opt.style(),opt.size(),opt.x(),opt.y(),opt.font());return;}
        String phrase=opt.phrase().trim();
        if(phrase.length()>140)phrase=phrase.substring(0,140);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(FontCatalog.face(opt.font()));p.setTextAlign(Paint.Align.CENTER);
        float size=Math.max(28,Math.min(96,opt.size()));
        String[] lines;
        while(true){
            p.setTextSize(size);lines=TextSticker.wrap(phrase,p,462);
            float widest=0;for(String line:lines)widest=Math.max(widest,p.measureText(line));
            if((lines.length<=3&&widest<=462&&lines.length*size*1.08<=210)||size<=18)break;size-=2;
        }
        int[] colors=COLORS[Math.max(0,Math.min(COLORS.length-1,opt.style()))];
        float lineH=size*1.08f, block=lines.length*lineH;
        float y=opt.position()==0?10:opt.position()==1?256-block/2:502-block;
        if(opt.position()==3){Rect union=new Rect();for(Workshop.Frame frame:frames)union.union(Workshop.bounds(frame.image()));if(!union.isEmpty())y=Math.max(8,Math.min(502-block,union.bottom-block-12));}
        float baseline=y-p.getFontMetrics().ascent;
        Paint outline=new Paint(p);outline.setStyle(Paint.Style.STROKE);outline.setStrokeJoin(Paint.Join.ROUND);outline.setStrokeWidth(Math.max(3,size*.075f));outline.setColor(colors[3]);
        Paint depth=new Paint(p);depth.setColor(colors[3]);depth.setStyle(Paint.Style.FILL);
        Paint fill=new Paint(p);Paint draw=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        for(Workshop.Frame frame:frames){
            Bitmap b=frame.image();Canvas c=new Canvas(b);
            if(opt.position()==0||opt.position()==2){
                // Reserve a text band. Keep the full movement inside its remaining area.
                float available=512-block-18, scale=Math.min(1f,available/512f);
                Bitmap original=b.copy(Bitmap.Config.ARGB_8888,false);
                c.drawColor(Color.TRANSPARENT,PorterDuff.Mode.CLEAR);
                float w=512*scale, top=opt.position()==0?block+13:5;
                c.drawBitmap(original,null,new RectF((512-w)/2,top,(512+w)/2,top+w),draw);original.recycle();
            }
            for(int i=0;i<lines.length;i++){
                float base=baseline+i*lineH;
                fill.setShader(new LinearGradient(0,base-size,0,base+2,new int[]{colors[0],colors[1],colors[2]},new float[]{0,.46f,1},Shader.TileMode.CLAMP));
                if(opt.style()<4)for(int d=5;d>=1;d--)c.drawText(lines[i],256,base+d,depth);
                c.drawText(lines[i],256,base+1,outline);c.drawText(lines[i],256,base,fill);
            }
        }
    }
    static String[] wrap(String text,Paint p,float max){
        ArrayList<String> out=new ArrayList<>();
        for(String paragraph:text.split("\n",-1)){
            String line="";
            for(String word:paragraph.trim().split("\\s+")){
                if(word.isEmpty())continue;
                String candidate=line.isEmpty()?word:line+" "+word;
                if(!line.isEmpty()&&p.measureText(candidate)>max){out.add(line);line=word;}else line=candidate;
            }
            if(!line.isEmpty())out.add(line);
        }
        return out.isEmpty()?new String[]{""}:out.toArray(new String[0]);
    }
}
