package com.sirena.stickers;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.*;
import android.util.LruCache;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.lang.ref.WeakReference;
import java.util.*;
import java.util.concurrent.*;

/** Lightweight still thumbnails for lists. Full animation is decoded only on request. */
final class StickerGallery {
    static final ExecutorService DECODER=Executors.newFixedThreadPool(2);
    static final Handler MAIN=new Handler(Looper.getMainLooper());
    static final LruCache<String,Bitmap> CACHE=new LruCache<>(12*1024*1024){
        @Override protected int sizeOf(String key,Bitmap bitmap){return bitmap.getAllocationByteCount();}
    };
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("gallery_favorites",Context.MODE_PRIVATE);}
    static boolean favorite(Context c,String id){return prefs(c).getBoolean(id,false);}
    static boolean toggle(Context c,String id){boolean next=!favorite(c,id);prefs(c).edit().putBoolean(id,next).apply();return next;}
    static void remove(Context c,String id){prefs(c).edit().remove(id).apply();}
    static ImageView thumbnail(Context c,File f){
        ImageView img=new ImageView(c);img.setScaleType(ImageView.ScaleType.FIT_CENTER);img.setBackground(new Checker(c));img.setClipToOutline(true);
        String key=f.getAbsolutePath()+":"+f.lastModified()+":"+f.length();Bitmap cached=CACHE.get(key);
        if(cached!=null){img.setImageBitmap(cached);return img;}
        WeakReference<ImageView> ref=new WeakReference<>(img);
        DECODER.execute(()->{
            if(ref.get()==null)return;
            try{
                Bitmap b=CACHE.get(key);
                if(b==null){
                    b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(f),(decoder,info,src)->{
                        int w=info.getSize().getWidth(),h=info.getSize().getHeight();float q=Math.min(1,256f/Math.max(w,h));
                        decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                        decoder.setTargetSize(Math.max(1,Math.round(w*q)),Math.max(1,Math.round(h*q)));
                    });
                    CACHE.put(key,b);
                }
                final Bitmap value=b;MAIN.post(()->{ImageView target=ref.get();if(target!=null)target.setImageBitmap(value);});
            }catch(Exception ex){MAIN.post(()->{ImageView target=ref.get();if(target!=null){target.setImageDrawable(Brand.glyph(c,"Imagen",Brand.MUTED,32));}});}
        });return img;
    }
    static String type(Context c,SingleStore.Item item){return (item.animated()?"Animado":"Estático")+(SingleStore.soundFile(c,item.id()).isFile()?" · Audio":"");}
    static class Checker extends Drawable{
        final Paint p=new Paint();final int tile;
        Checker(Context c){tile=Brand.dp(c,10);}
        @Override public void draw(Canvas c){Rect r=getBounds();int n=Math.max(1,tile);for(int y=r.top;y<r.bottom;y+=n)for(int x=r.left;x<r.right;x+=n){p.setColor((((x-r.left)/n+(y-r.top)/n)&1)==0?0xff3c2e4d:0xff2d223b);c.drawRect(x,y,Math.min(x+n,r.right),Math.min(y+n,r.bottom),p);}}
        @Override public void setAlpha(int a){}@Override public void setColorFilter(ColorFilter f){}@Override public int getOpacity(){return PixelFormat.OPAQUE;}
    }
}
