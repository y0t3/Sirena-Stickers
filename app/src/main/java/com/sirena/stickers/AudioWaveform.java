package com.sirena.stickers;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Read-only visualization of the actual selected audio, separate from the editing/export pipeline. */
final class AudioWaveform extends LinearLayout {
    record Request(Uri uri,int start,int duration){}
    final Handler handler=new Handler(Looper.getMainLooper());
    final ExecutorService analyzer=Executors.newSingleThreadExecutor();
    final Context app;final TextView info;final Wave wave;
    Request requested,rendered;boolean busy,closed;float[] peaks;
    final Runnable pending=this::analyze;
    AudioWaveform(Context c){
        super(c);app=c.getApplicationContext();setOrientation(VERTICAL);setPadding(Brand.dp(c,12),Brand.dp(c,9),Brand.dp(c,12),Brand.dp(c,9));setBackground(Brand.outline(c,Brand.INK,0xff513768,12));
        info=new TextView(c);Brand.type(info,12,false);info.setTextColor(Brand.MUTED);addView(info);
        wave=new Wave(c);wave.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);addView(wave,new LayoutParams(-1,Brand.dp(c,54)));setVisibility(GONE);
    }
    void clip(Uri uri,int from,int length){
        if(closed)return;Request next=uri==null?null:new Request(uri,Math.max(0,from),Math.max(100,Math.min(9800,length)));
        if(Objects.equals(next,requested))return;
        requested=next;rendered=null;peaks=null;wave.invalidate();
        setVisibility(next==null?GONE:VISIBLE);
        if(next!=null){info.setText("Forma de onda · preparando recorte…");schedule();}
    }
    void schedule(){if(closed)return;handler.removeCallbacks(pending);if(requested!=null&&!Objects.equals(requested,rendered))handler.postDelayed(pending,400);}
    @Override protected void onVisibilityChanged(View changed,int visibility){super.onVisibilityChanged(changed,visibility);if(handler!=null&&visibility==VISIBLE)schedule();}
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();schedule();}
    void analyze(){
        if(closed||busy||requested==null||Objects.equals(requested,rendered)||!isShown()||!isAttachedToWindow())return;
        final Request target=requested;busy=true;
        analyzer.execute(()->{
            float[] result=null;
            try{short[] samples=StickerSound.decode(app,target.uri(),target.start(),target.duration());result=WavePeaks.compute(samples,70);}catch(Exception ignored){}
            final float[] data=result;
            handler.post(()->{
                busy=false;if(closed)return;
                if(Objects.equals(target,requested)){rendered=target;peaks=data;wave.invalidate();info.setText(data==null?"No se pudo mostrar la forma de onda; el editor sigue disponible.":String.format(Locale.forLanguageTag("es-AR"),"Forma de onda · %.2f – %.2f s",target.start()/1000f,(target.start()+target.duration())/1000f));}
                if(!Objects.equals(requested,rendered))schedule();
            });
        });
    }
    void dispose(){closed=true;handler.removeCallbacksAndMessages(null);analyzer.shutdownNow();}
    final class Wave extends View{
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Wave(Context c){super(c);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;p.setColor(0xff5a406e);p.setStrokeWidth(Brand.dp(getContext(),1));c.drawLine(0,h/2,w,h/2,p);
            float[] a=peaks;if(a==null)return;p.setColor(Brand.CYAN);p.setStrokeWidth(Math.max(1,w/a.length*.52f));p.setStrokeCap(Paint.Cap.ROUND);
            for(int i=0;i<a.length;i++){float x=(i+.5f)*w/a.length;float y=Math.min(h*.47f,(float)Math.sqrt(a[i])*h*.45f);c.drawLine(x,h/2-y,x,h/2+y,p);}
        }
    }
}
