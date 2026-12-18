package com.sirena.stickers;

import android.content.Context;
import android.graphics.*;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class Workshop {
    static final int SIZE=512, INNER=496, LIMIT=500*1024;
    record Frame(Bitmap image,int ms){}
    record Clip(List<Frame> frames,int width,int height){}
    static String mime(Context c,Uri uri){
        String mime=c.getContentResolver().getType(uri);
        if("file".equals(uri.getScheme())){String n=uri.getLastPathSegment();if(n!=null&&n.toLowerCase(Locale.ROOT).endsWith(".mp4"))return "video/mp4";if(mime==null)mime=java.net.URLConnection.guessContentTypeFromName(n);}
        return mime;
    }
    static int le(byte[] b,int i){return PackStore.le(b,i);}
    static int u32(byte[] b,int i)throws IOException{
        long n=PackStore.u32(b,i);if(n>Integer.MAX_VALUE)throw new IOException("Archivo no compatible");return (int)n;
    }
    static boolean tag(byte[] b,int i,String s){return PackStore.tag(b,i,s);}
    static void number(ByteArrayOutputStream b,int value,int bytes){for(int i=0;i<bytes;i++)b.write((value>>(8*i))&255);}
    static void put(ByteArrayOutputStream out,byte[] b){out.write(b,0,b.length);}
    static void ascii(ByteArrayOutputStream b,String s){put(b,s.getBytes(StandardCharsets.US_ASCII));}
    static byte[] chunk(String type,byte[] data){
        ByteArrayOutputStream b=new ByteArrayOutputStream();ascii(b,type);number(b,data.length,4);put(b,data);if((data.length&1)!=0)b.write(0);return b.toByteArray();
    }
    static byte[] riff(byte[] body){ByteArrayOutputStream b=new ByteArrayOutputStream();ascii(b,"RIFF");number(b,body.length+4,4);ascii(b,"WEBP");put(b,body);return b.toByteArray();}
    static byte[] vp8x(int flags,int w,int h){
        ByteArrayOutputStream b=new ByteArrayOutputStream();b.write(flags);number(b,0,3);number(b,w-1,3);number(b,h-1,3);return chunk("VP8X",b.toByteArray());
    }
    static void release(Clip c){if(c!=null)for(Frame f:c.frames())if(!f.image().isRecycled())f.image().recycle();}
    static Bitmap fit(Bitmap source,int max){
        float scale=Math.min(1f,max/(float)Math.max(source.getWidth(),source.getHeight()));
        if(scale==1)return source;
        Bitmap b=Bitmap.createScaledBitmap(source,Math.max(1,Math.round(source.getWidth()*scale)),Math.max(1,Math.round(source.getHeight()*scale)),true);source.recycle();return b;
    }
    static int webpDuration(byte[] bytes)throws IOException{
        int sum=0;for(int i=12;i+8<=bytes.length;){int n=u32(bytes,i+4);long end=i+8L+n;if(end>bytes.length)throw new IOException("WebP dañado");if(tag(bytes,i,"ANMF")&&n>=16){sum+=Math.max(8,le(bytes,i+20));if(sum>3600000)throw new IOException("Animación demasiado larga");}i=(int)(end+(n&1));}return sum;
    }
    static Clip webp(byte[] bytes)throws Exception{return webp(bytes,0,10000);}
    static Clip webp(byte[] bytes,int startMs,int durationMs)throws Exception{return webp(bytes,startMs,durationMs,0);}
    private static Clip webp(byte[] bytes,int startMs,int durationMs,int exactSide)throws Exception{
        boolean exact=exactSide>0;
        if(bytes.length<20||!tag(bytes,0,"RIFF")||!tag(bytes,8,"WEBP")||PackStore.u32(bytes,4)+8!=bytes.length)throw new IOException("WebP inválido");
        int w=0,h=0;for(int i=12;i+8<=bytes.length;){int n=u32(bytes,i+4);long end=i+8L+n;if(end>bytes.length)throw new IOException("WebP dañado");if(tag(bytes,i,"VP8X")&&n>=10){w=le(bytes,i+12)+1;h=le(bytes,i+15)+1;break;}i=(int)(end+(n&1));}
        if(w>1024||h>1024)throw new IOException("WebP mayor a 1024 px; reducí el archivo primero");
        ArrayList<Frame> frames=new ArrayList<>();
        Bitmap canvas=null;int clock=0,seen=0;int endMs=Math.min(webpDuration(bytes),startMs+durationMs),step=Math.max(33,(int)Math.ceil(Math.max(1,endMs-startMs)/60.0));
        try{
            for(int i=12;i+8<=bytes.length;){
                int n=u32(bytes,i+4);long end=i+8L+n;if(end>bytes.length)throw new IOException("WebP dañado");
                if(tag(bytes,i,"ANMF")){
                    if(n<16||w<1||h<1||++seen>4000)throw new IOException("Animación WebP no compatible");
                    if(canvas==null){canvas=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);canvas.eraseColor(Color.TRANSPARENT);}
                    int k=i+8,x=le(bytes,k)*2,y=le(bytes,k+3)*2,fw=le(bytes,k+6)+1,fh=le(bytes,k+9)+1,ms=le(bytes,k+12),flags=bytes[k+15]&255;
                    if(x+fw>w||y+fh>h||ms<1)throw new IOException("Fotograma fuera de límites");
                    byte[] payload=Arrays.copyOfRange(bytes,k+16,(int)end);
                    ByteArrayOutputStream body=new ByteArrayOutputStream();boolean alpha=false;
                    for(int j=0;j+8<=payload.length;){int z=u32(payload,j+4);if(j+8L+z>payload.length)throw new IOException("Fotograma dañado");if(tag(payload,j,"ALPH"))alpha=true;j+=8+z+(z&1);}
                    if(alpha)put(body,vp8x(16,fw,fh));put(body,payload);byte[] standalone=riff(body.toByteArray());
                    Bitmap part=BitmapFactory.decodeByteArray(standalone,0,standalone.length);
                    if(part==null)throw new IOException("No se pudo abrir un cuadro WebP");
                    Canvas c=new Canvas(canvas);Rect rect=new Rect(x,y,x+fw,y+fh);
                    if((flags&2)!=0){c.save();c.clipRect(rect);c.drawColor(Color.TRANSPARENT,PorterDuff.Mode.CLEAR);c.restore();}
                    c.drawBitmap(part,null,rect,null);part.recycle();
                    int frameEnd=clock+Math.max(8,ms),overlap=Math.min(frameEnd,endMs)-Math.max(clock,startMs);
                    if(overlap>0){
                        if(exact||frames.isEmpty()||frames.get(frames.size()-1).ms()>=step){
                            Bitmap snapshot;
                            if(exact&&Math.max(w,h)>exactSide){float factor=exactSide/(float)Math.max(w,h);snapshot=Bitmap.createScaledBitmap(canvas,Math.max(1,Math.round(w*factor)),Math.max(1,Math.round(h*factor)),true);}
                            else snapshot=fit(canvas.copy(Bitmap.Config.ARGB_8888,false),SIZE);
                            frames.add(new Frame(snapshot,overlap));
                        }
                        else{int last=frames.size()-1;Frame old=frames.get(last);frames.set(last,new Frame(old.image(),old.ms()+overlap));}
                    }
                    clock=frameEnd;
                    if((flags&1)!=0){c.save();c.clipRect(rect);c.drawColor(Color.TRANSPARENT,PorterDuff.Mode.CLEAR);c.restore();}if(clock>=endMs)break;
                }
                i=(int)(end+(n&1));
            }
            if(frames.isEmpty()){
                if(seen>0)throw new IOException("No hay cuadros en ese tramo");
                Bitmap b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(java.nio.ByteBuffer.wrap(bytes)),(d,info,src)->{d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);int a=info.getSize().getWidth(),z=info.getSize().getHeight();float q=Math.min(1f,(exact?exactSide:SIZE)/(float)Math.max(a,z));d.setTargetSize(Math.max(1,Math.round(a*q)),Math.max(1,Math.round(z*q)));});
                frames.add(new Frame(b,100));
            }
            return new Clip(frames,frames.get(0).image().getWidth(),frames.get(0).image().getHeight());
        }catch(Exception|OutOfMemoryError e){for(Frame f:frames)f.image().recycle();throw e;}finally{if(canvas!=null)canvas.recycle();}
    }
    static Clip gif(byte[] bytes,int startMs,int durationMs)throws Exception{
        Movie movie=Movie.decodeByteArray(bytes,0,bytes.length);if(movie==null||movie.width()<1||movie.height()<1)throw new IOException("GIF inválido");
        float q=Math.min(1f,SIZE/(float)Math.max(movie.width(),movie.height()));int w=Math.max(1,Math.round(movie.width()*q)),h=Math.max(1,Math.round(movie.height()*q));
        int end=Math.min(movie.duration(),startMs+durationMs);if(end-startMs<200)throw new IOException("El GIF no tiene suficiente duración en ese tramo");
        ArrayList<Frame> frames=new ArrayList<>();
        int[] times=FrameTiming.balanced(end-startMs,60,50);int t=startMs;
        for(int ms:times){Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.scale(q,q);movie.setTime(t);movie.draw(c,0,0);frames.add(new Frame(b,ms));t+=ms;}
        return new Clip(frames,w,h);
    }
    static Clip video(Context c,Uri uri,int startMs,int durationMs)throws Exception{return video(c,uri,startMs,durationMs,120);}
    static Clip video(Context c,Uri uri,int startMs,int durationMs,int maximum)throws Exception{
        // Release the metadata reader before allocating a sequential decoder.
        MediaMetadataRetriever metadata=new MediaMetadataRetriever();long total;
        try{metadata.setDataSource(c,uri);total=Long.parseLong(metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));}
        finally{metadata.release();}
        long end=Math.min(total,startMs+(long)durationMs);
        if(end-startMs<200)throw new IOException("El video no tiene suficiente duración en ese tramo");
        // Prefer sequential PTS-based decoding. Some Android codecs return repeated
        // or stale images on repeated OPTION_CLOSEST random seeks.
        try{return VideoFrames.read(c,uri,startMs,(int)(end-startMs),maximum);}
        catch(InterruptedException e){throw e;}
        catch(Exception e){android.util.Log.w("Y0sTick3r","Decodificación secuencial no disponible; usando lector del sistema",e);}
        MediaMetadataRetriever m=new MediaMetadataRetriever();ArrayList<Frame> frames=new ArrayList<>();
        try{
            m.setDataSource(c,uri);
            int[] times=FrameTiming.balanced((int)(end-startMs),Math.min(maximum,60),50);long t=startMs;
            for(int ms:times){
                if(Thread.currentThread().isInterrupted())throw new InterruptedException();
                Bitmap b=m.getScaledFrameAtTime(t*1000,MediaMetadataRetriever.OPTION_CLOSEST,SIZE,SIZE);
                if(b==null)throw new IOException("No se pudo leer un fotograma");
                frames.add(new Frame(fit(b,SIZE),ms));t+=ms;
            }
            return new Clip(frames,frames.get(0).image().getWidth(),frames.get(0).image().getHeight());
        }catch(Exception|OutOfMemoryError e){for(Frame f:frames)f.image().recycle();throw e;}finally{m.release();}
    }
    static Bitmap keyed(Bitmap b,boolean green){
        Bitmap out=b.copy(Bitmap.Config.ARGB_8888,true);
        if(!green)return out;
        int w=out.getWidth(),h=out.getHeight();int[] pixels=new int[w*h];out.getPixels(pixels,0,w,0,0,w,h);
        for(int i=0;i<pixels.length;i++){int p=pixels[i],a=Color.alpha(p),r=Color.red(p),g=Color.green(p),bl=Color.blue(p),ex=g-Math.max(r,bl);
            if(g>60&&ex>18){float key=Math.min(1f,(ex-18)/60f);a=Math.round(a*(1-key));g=Math.min(g,Math.max(r,bl)+Math.round(ex*(1-key)*(1-key)));}
            pixels[i]=Color.argb(a,r,g,bl);
        }
        out.setPixels(pixels,0,w,0,0,w,h);return out;
    }
    static Rect bounds(Bitmap b){
        int w=b.getWidth(),h=b.getHeight(),l=w,t=h,r=0,bot=0;int[] pixels=new int[w*h];b.getPixels(pixels,0,w,0,0,w,h);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)if(Color.alpha(pixels[y*w+x])>=24){l=Math.min(l,x);t=Math.min(t,y);r=Math.max(r,x+1);bot=Math.max(bot,y+1);}
        return l<r&&t<bot?new Rect(l,t,r,bot):new Rect();
    }
    static List<Frame> normalize(Clip c,boolean green)throws IOException{
        ArrayList<Frame> keyed=new ArrayList<>(),out=new ArrayList<>();Rect union=new Rect();
        try{
            for(Frame f:c.frames()){Bitmap b=keyed(f.image(),green);try{Rect box=bounds(b);if(!box.isEmpty())union.union(box);}finally{b.recycle();}}
            if(union.isEmpty())throw new IOException("No quedó ninguna figura visible");
            union.inset(-2,-2);union.intersect(0,0,c.width(),c.height());
            float scale=Math.min(INNER/(float)union.width(),INNER/(float)union.height());
            int w=Math.round(union.width()*scale),h=Math.round(union.height()*scale);
            Rect dest=new Rect((SIZE-w)/2,(SIZE-h)/2,(SIZE-w)/2+w,(SIZE-h)/2+h);
            Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
            for(Frame f:c.frames()){Bitmap b=Bitmap.createBitmap(SIZE,SIZE,Bitmap.Config.ARGB_8888);Bitmap k=keyed(f.image(),green);try{new Canvas(b).drawBitmap(k,union,dest,paint);out.add(new Frame(b,f.ms()));}finally{k.recycle();}}
            return out;
        }catch(Exception e){for(Frame f:out)f.image().recycle();throw e;}finally{for(Frame f:keyed)f.image().recycle();}
    }
    static byte[] still(Bitmap b,int quality)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();Bitmap.CompressFormat fmt=android.os.Build.VERSION.SDK_INT>=30?Bitmap.CompressFormat.WEBP_LOSSY:Bitmap.CompressFormat.WEBP;
        if(!b.compress(fmt,quality,out))throw new IOException("No se pudo codificar WebP");return out.toByteArray();
    }
    static byte[] payload(byte[] webp)throws Exception{
        ByteArrayOutputStream out=new ByteArrayOutputStream();boolean image=false;
        for(int i=12;i+8<=webp.length;){int n=u32(webp,i+4);long end=i+8L+n+(n&1);if(end>webp.length)throw new IOException("WebP de salida inválido");
            if(tag(webp,i,"ALPH")||tag(webp,i,"VP8 ")||tag(webp,i,"VP8L")){out.write(webp,i,(int)end-i);if(!tag(webp,i,"ALPH"))image=true;}i=(int)end;
        }
        if(!image)throw new IOException("No hay imagen WebP");return out.toByteArray();
    }
    /** Lower spatial detail rather than lose temporal samples, if the file is too large. */
    static byte[] motionFrame(Bitmap image,int quality,int detail)throws IOException{
        if(detail>=SIZE)return still(image,quality);
        int w=Math.max(1,Math.round(image.getWidth()*detail/(float)SIZE)),h=Math.max(1,Math.round(image.getHeight()*detail/(float)SIZE));
        Bitmap low=Bitmap.createScaledBitmap(image,w,h,true),full=null;
        try{full=Bitmap.createScaledBitmap(low,image.getWidth(),image.getHeight(),true);return still(full,quality);}
        finally{if(full!=null&&full!=low&&full!=image)full.recycle();if(low!=image)low.recycle();}
    }
    static byte[] animation(List<Frame> frames,int quality)throws Exception{return animation(frames,quality,SIZE);}
    static byte[] animation(List<Frame> frames,int quality,int detail)throws Exception{
        ByteArrayOutputStream body=new ByteArrayOutputStream();put(body,vp8x(18,SIZE,SIZE));put(body,chunk("ANIM",new byte[6]));
        for(Frame f:frames){ByteArrayOutputStream data=new ByteArrayOutputStream();number(data,0,6);number(data,SIZE-1,3);number(data,SIZE-1,3);number(data,Math.max(8,f.ms()),3);data.write(2);put(data,payload(motionFrame(f.image(),quality,detail)));put(body,chunk("ANMF",data.toByteArray()));if(body.size()>LIMIT)return null;}
        return riff(body.toByteArray());
    }
    static byte[] encode(List<Frame> frames)throws Exception{return encode(frames,SIZE);}
    static byte[] encode(List<Frame> frames,int detail)throws Exception{
        int duration=0;for(Frame f:frames)duration+=f.ms();if(duration>10000)throw new IOException("Máximo 10 segundos por sticker");
        int[] qualities={85,72,60,48,36,24,12};
        for(int j=0;j<qualities.length;j++){
            int q=qualities[j];
            // Probe evenly spaced frames; always attempt lowest quality.
            if(frames.size()>=12&&j<qualities.length-1){
                long sample=0;int samples=5;
                for(int k=0;k<samples;k++){
                    Frame f=frames.get(k*(frames.size()-1)/(samples-1));
                    sample+=payload(motionFrame(f.image(),q,detail)).length+24L;
                }
                if(sample*frames.size()/samples>PackStore.MAX_ANIM*1.35)continue;
            }
            byte[] b=frames.size()==1?still(frames.get(0).image(),q):animation(frames,q,detail);
            if(b!=null&&b.length<=(frames.size()==1?PackStore.MAX_STATIC:PackStore.MAX_ANIM)){PackStore.validate(b);return b;}
        }
        throw new IOException("No entró en el límite de WhatsApp. Probá un tramo más corto.");
    }
    record MotionEncoding(byte[] bytes,int detail,int frames){
        MotionEncoding(byte[] bytes,int detail){this(bytes,detail,0);}
    }
    static MotionEncoding encodeMotion(List<Frame> frames)throws Exception{return encodeMotion(frames,null);}
    static MotionEncoding encodeMotion(List<Frame> frames,java.util.function.Consumer<String> stage)throws Exception{
        if(frames.size()<2)return new MotionEncoding(encode(frames),SIZE,1);
        int total=0;for(Frame f:frames){
            if(f.ms()<FrameTiming.MIN)throw new IOException("Hay un fotograma demasiado breve. Volvé a generar la vista previa.");
            total=Math.addExact(total,f.ms());
        }
        if(total>ClipTiming.MAX_STICKER_MS)throw new IOException("Máximo 10 segundos por sticker");
        return new MotionCompressor(frames,stage).compress(total);
    }
    /** Decode the actual compressed frames, without the import sampler or a lazy decoder.
        The same wall-clock playback as the quick preview keeps short motion faithful. */
    static FramePreview finalMotionPreview(byte[] bytes)throws Exception{
        int[] times=WebpTiming.durations(bytes);
        Runtime rt=Runtime.getRuntime();
        long available=rt.maxMemory()-(rt.totalMemory()-rt.freeMemory());
        int side=FrameTiming.previewSide(times.length,available);
        // Never resample time. If memory is tight, reduce only display resolution.
        for(;;){
            Clip clip=null;
            try{
                clip=webp(bytes,0,10000,side);
                if(times.length>0){
                    if(clip.frames().size()!=times.length)throw new IOException("Faltan fotogramas en el resultado final");
                    for(int i=0;i<times.length;i++)if(clip.frames().get(i).ms()!=times[i])throw new IOException("Tiempos del resultado final incorrectos");
                }
                return new FramePreview(clip.frames());
            }catch(OutOfMemoryError e){
                release(clip);if(side<=128)throw e;side=Math.max(128,side/2);
            }catch(Exception e){release(clip);throw e;}
        }
    }
    static byte[] convert(Context c,Uri uri,int startMs,int durationMs,boolean green)throws Exception{
        return convert(c,uri,startMs,durationMs,green,null);
    }
    record Edit(boolean square,float zoom,float x,float y,float speed,int motion,VisualLayout.Spec visual){Edit(boolean square,float zoom,float x,float y,float speed,int motion){this(square,zoom,x,y,speed,motion,null);}}
    static byte[] convert(Context c,Uri uri,int startMs,int durationMs,boolean green,StickerText.Options text)throws Exception{
        return convert(c,uri,startMs,durationMs,green,text,new Edit(false,1,.5f,.5f,1,0));
    }
    static byte[] convert(Context c,Uri uri,int startMs,int durationMs,boolean green,StickerText.Options text,Edit edit)throws Exception{
        return convert(c,uri,startMs,durationMs,green,text,edit,Collections.emptyList(),null,0,-1);
    }
    static byte[] convert(Context c,Uri uri,int startMs,int durationMs,boolean green,StickerText.Options text,Edit edit,List<Timeline.Cue> cues,Timeline.Mask mask,int maskScope,int maskCue)throws Exception{
        return convert(c,uri,startMs,durationMs,green,text,edit,cues,mask,maskScope,maskCue,MotionCutout.Mode.NONE,null);
    }
    static byte[] convert(Context c,Uri uri,int startMs,int durationMs,boolean green,StickerText.Options text,Edit edit,List<Timeline.Cue> cues,Timeline.Mask mask,int maskScope,int maskCue,MotionCutout.Mode cutMode,java.util.function.BiConsumer<Integer,Integer> progress)throws Exception{
        return convert(c,uri,startMs,durationMs,green,text,edit,cues,mask,maskScope,maskCue,cutMode,progress,Collections.emptyList());
    }
    static byte[] convert(Context c,Uri uri,int startMs,int durationMs,boolean green,StickerText.Options text,Edit edit,List<Timeline.Cue> cues,Timeline.Mask mask,int maskScope,int maskCue,MotionCutout.Mode cutMode,java.util.function.BiConsumer<Integer,Integer> progress,List<LayerStack.Layer> layers)throws Exception{
        List<Frame> rendered=render(c,uri,startMs,durationMs,green,text,edit,cues,mask,maskScope,maskCue,cutMode,progress,layers,null,null);
        try{return encodeMotion(rendered).bytes();}
        finally{for(Frame f:rendered)f.image().recycle();}
    }
    static Clip decode(Context c,Uri uri,int startMs,int durationMs)throws Exception{
        String mime=mime(c,uri);byte[] head;
        try(InputStream in=c.getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("No se pudo abrir el archivo");head=new byte[12];int len=0,n;while(len<head.length&&(n=in.read(head,len,head.length-len))>0)len+=n;}
            if(tag(head,0,"RIFF")&&tag(head,8,"WEBP")||tag(head,0,"GIF8")){
                byte[] b;try(InputStream in=c.getContentResolver().openInputStream(uri)){b=PackStore.read(in,20*1024*1024);}
                if(tag(head,0,"GIF8"))return gif(b,startMs,durationMs);else {
                    int count=0;try{count=WebpTiming.durations(b).length;}catch(IOException ignored){}
                    Runtime rt=Runtime.getRuntime();long free=rt.maxMemory()-(rt.totalMemory()-rt.freeMemory());
                    int cap=VideoSamplePlan.capacity(free,SIZE,SIZE);
                    if(count>0&&count<=cap)return webp(b,startMs,durationMs,SIZE);
                    return webp(b,startMs,durationMs);
                }
            }else if(mime!=null&&mime.startsWith("image/")){
                Bitmap b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.getContentResolver(),uri),(d,info,src)->{d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);int w=info.getSize().getWidth(),h=info.getSize().getHeight();float q=Math.min(1f,SIZE/(float)Math.max(w,h));d.setTargetSize(Math.max(1,Math.round(w*q)),Math.max(1,Math.round(h*q)));});
                return new Clip(Collections.singletonList(new Frame(b,100)),b.getWidth(),b.getHeight());
            }else return video(c,uri,startMs,durationMs);
    }
    static Clip separated(Clip source,MotionCutout.Mode mode,java.util.function.BiConsumer<Integer,Integer> progress)throws Exception{
        ArrayList<Frame> out=new ArrayList<>();
        try(MotionCutout engine=new MotionCutout(mode)){
            int count=source.frames().size();
            for(Frame frame:source.frames()){
                Bitmap fg=engine.cut(frame.image());out.add(new Frame(fg,frame.ms()));
                // This source is exclusively owned here; free each decoded frame as we go.
                frame.image().recycle();
                if(progress!=null)progress.accept(out.size(),count);
            }
            return new Clip(out,source.width(),source.height());
        }catch(Exception|OutOfMemoryError e){for(Frame f:out)f.image().recycle();throw e;}
    }
    static List<Frame> render(Context c,Uri uri,int startMs,int durationMs,boolean green,StickerText.Options text,Edit edit,List<Timeline.Cue> cues,Timeline.Mask mask,int maskScope,int maskCue,MotionCutout.Mode cutMode,java.util.function.BiConsumer<Integer,Integer> progress,List<LayerStack.Layer> layers,FrameCache cache,java.util.function.Consumer<String> stage)throws Exception{
        return render(c,uri,startMs,durationMs,green,text,edit,cues,mask,maskScope,maskCue,cutMode,progress,layers,cache,stage,null);
    }
    static List<Frame> render(Context c,Uri uri,int startMs,int durationMs,boolean green,StickerText.Options text,Edit edit,List<Timeline.Cue> cues,Timeline.Mask mask,int maskScope,int maskCue,MotionCutout.Mode cutMode,java.util.function.BiConsumer<Integer,Integer> progress,List<LayerStack.Layer> layers,FrameCache cache,java.util.function.Consumer<String> stage,TemporalMap temporal)throws Exception{
        Clip clip=null;List<Frame> normalized=null;boolean borrowed=false,success=false;
        if(LayerStack.trackingIssue(layers,startMs,durationMs))throw new IOException("El tramo cambió: volvé a analizar los rostros en Capas.");
        try{
            boolean canCache=cache!=null&&edit.visual()!=null&&(edit.visual().photo()==null||cutMode==MotionCutout.Mode.NONE);
            FrameCache.Key key=new FrameCache.Key(uri,startMs,durationMs,cutMode);
            if(canCache){clip=cache.get(key);borrowed=clip!=null;}
            if(clip!=null){if(stage!=null)stage.accept("Reutilizando "+(cutMode==MotionCutout.Mode.NONE?"fotogramas":"fondo separado")+"…");}
            else{
                if(stage!=null)stage.accept("Leyendo fotogramas del original…");
                clip=decode(c,uri,startMs,durationMs);
                if(canCache&&cutMode!=MotionCutout.Mode.NONE){
                    Clip raw=clip;clip=separated(raw,cutMode,progress);release(raw);
                }
                if(canCache)borrowed=cache.put(key,clip);
            }
            if(stage!=null)stage.accept("Componiendo imagen, texto y capas…");
            if(edit.visual()!=null){
                try(MotionCutout cutout=cutMode==MotionCutout.Mode.NONE||canCache?null:new MotionCutout(cutMode)){
                    normalized=VisualLayout.render(clip,green,edit.visual(),cutout,canCache?null:progress,LayerStack.anyVisible(layers));
                }
            }else{clip=crop(clip,edit);normalized=normalize(clip,green);}
            if(!borrowed)release(clip);clip=null;
            if(normalized.size()==1&&edit.motion()!=0){List<Frame> old=normalized;normalized=animateStill(old.get(0).image(),edit.motion());for(Frame frame:old)frame.image().recycle();}
            if(temporal!=null&&temporal.spec.active()){if(stage!=null)stage.accept("Aplicando movimiento temporal…");normalized=TemporalFrames.apply(normalized,temporal);}
            else if(normalized.size()>1)normalized=retime(normalized,edit.speed());
            if(cues.isEmpty()){
                if(mask!=null&&maskScope==0)Timeline.cover(normalized,mask);
                if(text!=null&&!text.phrase().trim().isEmpty())StickerText.apply(normalized,text);
            }else normalized=Timeline.apply(normalized,cues,mask,maskScope,maskCue);
            normalized=LayerStack.compose(normalized,layers,new LayerStack.TrackContext(edit.visual(),startMs,durationMs,edit.speed(),-1,temporal));
            // Captions and layer edges can split a frame into tiny intervals.
            // Shift boundaries, not total duration or the number of composed frames.
            if(normalized.size()>1)normalized=retime(normalized,1f);
            success=true;return normalized;
        }finally{if(!borrowed)release(clip);if(!success&&normalized!=null)for(Frame f:normalized)f.image().recycle();}
    }
    static List<Frame> retime(List<Frame> frames,float speed){
        int[] times=new int[frames.size()];for(int i=0;i<times.length;i++)times[i]=frames.get(i).ms();
        int[] actual=FrameTiming.scaled(times,speed);
        if(Arrays.equals(times,actual))return frames;
        ArrayList<Frame> out=new ArrayList<>(frames.size());
        for(int i=0;i<actual.length;i++)out.add(new Frame(frames.get(i).image(),actual[i]));
        return out;
    }
    static int duration(List<Frame> frames){int ms=0;for(Frame f:frames)ms+=f.ms();return ms;}
    static Clip crop(Clip source,Edit edit){
        if(!edit.square()&&edit.zoom()<=1)return source;
        ArrayList<Frame> frames=new ArrayList<>();
        for(Frame frame:source.frames()){
            Bitmap b=frame.image();int w=b.getWidth(),h=b.getHeight();float z=Math.max(1,edit.zoom());
            int cw=Math.max(1,Math.round((edit.square()?Math.min(w,h):w)/z)),ch=Math.max(1,Math.round((edit.square()?Math.min(w,h):h)/z));
            int x=Math.round((w-cw)*Math.max(0,Math.min(1,edit.x()))),y=Math.round((h-ch)*Math.max(0,Math.min(1,edit.y())));
            Bitmap out=Bitmap.createBitmap(b,x,y,cw,ch);frames.add(new Frame(out,frame.ms()));
            if(out!=b)b.recycle();
        }
        return new Clip(frames,frames.get(0).image().getWidth(),frames.get(0).image().getHeight());
    }
    static List<Frame> animateStill(Bitmap src,int effect){
        if(effect>=StickerMotion.FIRST)return StickerMotion.render(src,new Rect(0,0,SIZE,SIZE),new RectF(32,32,SIZE-32,SIZE-32),effect,2000);
        ArrayList<Frame> frames=new ArrayList<>();Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        for(int i=0;i<20;i++){float t=(float)(i*Math.PI*2/20),dx=0,dy=0,s=.82f,angle=0;
            if(effect==1)dy=-24*Math.abs((float)Math.sin(t));else if(effect==2)s=.76f+.20f*(.5f+.5f*(float)Math.cos(t));else if(effect==3)dx=14*(float)Math.sin(4*t);else if(effect==4)angle=10*(float)Math.sin(t);
            Bitmap b=Bitmap.createBitmap(SIZE,SIZE,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.translate(256+dx,256+dy);c.rotate(angle);c.scale(s,s);c.drawBitmap(src,-256,-256,p);frames.add(new Frame(b,100));}
        return frames;
    }
    // Compatibility for callers of the old encoder; the adaptive schedule preserves total time.
    static byte[] encodeAdaptive(List<Frame> frames)throws Exception{return encodeMotion(frames).bytes();}
    static byte[] encodeAdaptive(List<Frame> frames,List<Timeline.Cue> cues)throws Exception{return encodeMotion(frames).bytes();}
    static PackStore.Pack optimize(Context c,PackStore.Pack p)throws Exception{
        ArrayList<byte[]> out=new ArrayList<>();
        for(int i=1;i<=p.count();i++){
            File file=PackStore.imageFile(c,p,i);byte[] b;
            try(InputStream in=new FileInputStream(file)){b=PackStore.read(in,LIMIT);}
            Clip clip=webp(b);List<Frame> normalized=null;
            try{
                Rect union=new Rect();for(Frame frame:clip.frames())union.union(bounds(frame.image()));
                if(Math.max(union.width(),union.height())>=488)out.add(b);
                else{normalized=normalize(clip,false);out.add(encode(normalized));}
            }finally{release(clip);if(normalized!=null)for(Frame frame:normalized)frame.image().recycle();}
        }
        ArrayList<byte[]> audio=new ArrayList<>();for(int i=1;i<=p.count();i++)audio.add(PackStore.sound(c,p,i));return PackStore.saveItems(c,p.name()+" XL",out,null,audio);
    }
}

