package com.sirena.stickers;

import android.graphics.Bitmap;
import android.graphics.Rect;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.*;
import java.util.function.Consumer;

/** Compress animated stickers to the actual 500 KiB budget without changing their playback duration.
 * Sample sizes guide the profile choice; the final decision uses actual ANMF byte costs. */
final class MotionCompressor {
    private static final int HEADER=44, LIMIT=PackStore.MAX_ANIM;
    private final ArrayList<Workshop.Frame> frames=new ArrayList<>();
    private final Consumer<String> stage;
    private final Rect[] regions;
    private final int[] times;
    private record Encoded(Rect rect,byte[] payload){int bytes(){return 24+payload.length+(payload.length&1);}}
    private record Profile(int detail,int quality,double score,Encoded[] probes){}
    private record Attempt(Workshop.MotionEncoding result,double score){}
    MotionCompressor(List<Workshop.Frame> source,Consumer<String> stage){
        this.stage=stage;
        // Consecutive exact duplicates can be represented by one longer hold at no loss of motion.
        for(Workshop.Frame f:source){
            int last=frames.size()-1;
            if(last>=0&&frames.get(last).image().sameAs(f.image())){
                Workshop.Frame p=frames.get(last);frames.set(last,new Workshop.Frame(p.image(),p.ms()+f.ms()));
            }else frames.add(f);
        }
        if(frames.size()==1){
            Workshop.Frame f=frames.get(0);int a=f.ms()/2;
            frames.set(0,new Workshop.Frame(f.image(),a));frames.add(new Workshop.Frame(f.image(),f.ms()-a));
        }
        regions=new Rect[frames.size()];times=new int[frames.size()];
        int[] pixels=new int[Workshop.SIZE*Workshop.SIZE];
        for(int i=0;i<frames.size();i++){
            times[i]=frames.get(i).ms();regions[i]=region(frames.get(i).image(),pixels);
        }
    }
    private static Rect region(Bitmap b,int[] pixels){
        int w=b.getWidth(),h=b.getHeight();
        if(w!=Workshop.SIZE||h!=Workshop.SIZE)throw new IllegalArgumentException("El lienzo debe medir 512 × 512");
        if(!b.hasAlpha())return new Rect(0,0,w,h);
        b.getPixels(pixels,0,w,0,0,w,h);
        int l=w,t=h,r=0,bot=0;
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)if((pixels[y*w+x]>>>24)!=0){
            if(x<l)l=x;if(y<t)t=y;if(x+1>r)r=x+1;if(y+1>bot)bot=y+1;
        }
        if(l>=r||t>=bot)return new Rect(0,0,2,2);
        // ANMF offsets are stored in units of two pixels.
        return new Rect(l&~1,t&~1,r,bot);
    }
    private Encoded encode(int i,int detail,int quality,boolean crop)throws Exception{
        if(Thread.currentThread().isInterrupted())throw new InterruptedException();
        Bitmap original=frames.get(i).image();Rect r=crop?regions[i]:new Rect(0,0,Workshop.SIZE,Workshop.SIZE);
        Bitmap b=Bitmap.createBitmap(original,r.left,r.top,r.width(),r.height());
        try{return new Encoded(r,Workshop.payload(Workshop.motionFrame(b,quality,detail)));}
        finally{if(b!=original)b.recycle();}
    }
    private double score(int count,int detail,int quality){
        // Prefer smoothness, while not sacrificing all detail for a few extra frames.
        // Very short animations (e.g. text effects) get extra motion priority.
        double motion=frames.size()<=24?26:12;
        return motion*count/frames.size()+1.25*Math.log(detail/128.0)/Math.log(2)+.85*quality/85.0;
    }
    private Profile probe(int detail,int quality)throws Exception{
        int n=frames.size(),samples=Math.min(5,n);
        Encoded[] probes=new Encoded[n];long sum=0;
        for(int i=0;i<samples;i++){
            int at=i*(n-1)/(samples-1);Encoded e=encode(at,detail,quality,true);
            probes[at]=e;sum+=e.bytes();
        }
        // Conservative estimate; real per-frame costs are checked later.
        int capacity=(int)Math.max(2,Math.min(n,(LIMIT-HEADER)*samples/(sum*1.06)));
        return new Profile(detail,quality,score(capacity,detail,quality),probes);
    }
    Workshop.MotionEncoding compress(int total)throws Exception{
        if(stage!=null)stage.accept("Ajustando calidad al límite de 500 KB…");
        ArrayList<Profile> profiles=new ArrayList<>();
        Attempt best=null;
        IOException failure=null;
        // Fast path for simple animations: take the first expected full-detail fit.
        // Otherwise collect a compact quality/detail search and rank by estimated motion and detail.
        for(int detail:new int[]{512,384,288,224,160,128}){
            if(stage!=null)stage.accept("Calculando fluidez y calidad…");
            for(int quality:new int[]{85,60,40,24,12}){
                Profile p=probe(detail,quality);
                if(detail==512&&quality>=40&&p.score()>=score(frames.size(),detail,quality)-.001){
                    try{
                        Attempt a=attempt(p,total,true);
                        if(a!=null){
                            if(a.result.frames()==frames.size())return a.result;
                            if(best==null||a.score>best.score)best=a;
                        }
                    }catch(IOException e){failure=e;}
                }else profiles.add(p);
            }
        }
        profiles.sort(Comparator.comparingDouble(Profile::score).reversed());
        int tries=0;
        for(Profile p:profiles){
            // If an actual fit is already as good as this estimate, avoid another full encode.
            if(best!=null&&p.score()<best.score-.35)break;
            try{
                Attempt a=attempt(p,total,true);
                if(a!=null&&(best==null||a.score>best.score))best=a;
                if(a!=null&&a.score>=p.score-.1)break;
            }catch(IOException e){failure=e;}
            if(++tries>=4&&best!=null)break;
        }
        if(best!=null)return best.result;
        // Guaranteed progressive recovery for unusually detailed/transparent compositions.
        // Fall back to full canvas if a device's decoder rejects partial rectangles.
        for(int detail:new int[]{128,96,64})for(boolean crop:new boolean[]{true,false}){
            try{
                Attempt a=attempt(new Profile(detail,8,0,new Encoded[frames.size()]),total,crop);
                if(a!=null)return a.result;
            }catch(IOException e){failure=e;}
        }
        throw new IOException("El sticker no entra en 500 KB ni con el ajuste automático. Probá simplificar la imagen.",failure);
    }
    private Attempt attempt(Profile p,int total,boolean crop)throws Exception{
        int n=frames.size();Encoded[] data=p.probes.clone();int[] costs=new int[n];long stored=0;
        if(stage!=null)stage.accept("Comprimiendo movimiento · "+p.detail+" px de detalle…");
        for(int i=0;i<n;i++){
            if(data[i]==null)data[i]=encode(i,p.detail,p.quality,crop);
            costs[i]=data[i].bytes();stored+=costs[i];
            // Bound temporary compressed data; very large profiles are not worthwhile.
            if(stored>24L*1024*1024)return null;
        }
        List<MotionSampling.Sample> plan=MotionSampling.fit(times,costs,HEADER,LIMIT,2);
        if(plan==null)return null;
        if(stage!=null&&plan.size()<n)stage.accept("Ajustando fluidez · "+plan.size()+" de "+n+" cuadros…");
        byte[] bytes=pack(data,plan);
        if(bytes.length>LIMIT)throw new IOException("El resultado supera 500 KB");
        int[] actual=WebpTiming.durations(bytes);int[] expected=new int[plan.size()];
        for(int i=0;i<expected.length;i++)expected[i]=plan.get(i).ms();
        if(!Arrays.equals(actual,expected)||Arrays.stream(actual).sum()!=total)
            throw new IOException("El resultado no conserva la duración del sticker");
        PackStore.validate(bytes);
        return new Attempt(new Workshop.MotionEncoding(bytes,p.detail,actual.length),score(actual.length,p.detail,p.quality));
    }
    private static byte[] pack(Encoded[] data,List<MotionSampling.Sample> samples){
        ByteArrayOutputStream body=new ByteArrayOutputStream();
        Workshop.put(body,Workshop.vp8x(18,Workshop.SIZE,Workshop.SIZE));
        Workshop.put(body,Workshop.chunk("ANIM",new byte[6]));
        for(MotionSampling.Sample s:samples){
            Encoded e=data[s.source()];Rect r=e.rect;
            ByteArrayOutputStream frame=new ByteArrayOutputStream();
            Workshop.number(frame,r.left/2,3);Workshop.number(frame,r.top/2,3);
            Workshop.number(frame,r.width()-1,3);Workshop.number(frame,r.height()-1,3);
            Workshop.number(frame,s.ms(),3);
            // No blend + dispose to transparent background: each independently
            // cropped frame replaces its predecessor without leaving ghost pixels.
            frame.write(3);
            Workshop.put(frame,e.payload);Workshop.put(body,Workshop.chunk("ANMF",frame.toByteArray()));
        }
        return Workshop.riff(body.toByteArray());
    }
}
