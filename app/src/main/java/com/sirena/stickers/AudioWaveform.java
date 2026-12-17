package com.sirena.stickers;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import java.util.Locale;
import java.util.Objects;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Interactive source-time trim. The waveform is cached per viewport, not recalculated per drag. */
final class AudioWaveform extends LinearLayout {
    static final int WINDOW=24000,BINS=144;
    record Request(Uri uri,int start,int duration){}
    final Handler handler=new Handler(Looper.getMainLooper());
    final ExecutorService analyzer=Executors.newSingleThreadExecutor();
    final Context app;final TextView info,windowLabel;final Wave wave;final LinearLayout navigation;final SeekBar browse;final Button zoom;
    Request requested,rendered;boolean busy,closed,zoomed,syncing,editable;float[] peaks;
    Uri uri;int lower,upper,minLength,maxLength,lo,hi;AudioTrim.Range selection=new AudioTrim.Range(0,0);
    Consumer<AudioTrim.Range> changed=r->{};
    final Runnable pending=this::analyze;
    AudioWaveform(Context c){
        super(c);app=c.getApplicationContext();setOrientation(VERTICAL);setPadding(Brand.dp(c,10),Brand.dp(c,9),Brand.dp(c,10),Brand.dp(c,9));setBackground(Brand.outline(c,Brand.INK,0xff513768,12));
        info=new TextView(c);Brand.type(info,13,false);info.setTextColor(Brand.WHITE);addView(info);
        wave=new Wave(c);addView(wave,new LayoutParams(-1,Brand.dp(c,110)));
        TextView hint=new TextView(c);Brand.type(hint,12,false);hint.setTextColor(Brand.MUTED);hint.setText("Arrastrá los extremos o el centro del tramo. Tocá fuera para moverlo.");addView(hint,ToolSections.spaced(c,3,5));
        navigation=new LinearLayout(c);navigation.setOrientation(VERTICAL);addView(navigation);
        windowLabel=new TextView(c);Brand.type(windowLabel,12,false);windowLabel.setTextColor(Brand.MUTED);navigation.addView(windowLabel);
        browse=new SeekBar(c);Brand.slider(browse);navigation.addView(browse);
        zoom=new Button(c);Brand.action(zoom,Brand.CARD,Brand.CYAN);zoom.setTextSize(12);addView(zoom,new LayoutParams(-1,Brand.dp(c,42)));
        zoom.setOnClickListener(v->{if(!editable||uri==null)return;zoomed=!zoomed;center();});
        browse.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int n,boolean user){if(user&&!syncing&&editable){int width=hi-lo;lo=lower+n;hi=lo+width;viewport(false);}}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){schedule();}});
        setVisibility(GONE);
    }
    String secs(int n){return String.format(Locale.forLanguageTag("es-AR"),"%.2f",n/1000f);}
    void range(Uri source,int low,int high,int from,int until,int minimum,int maximum,boolean enabled,Consumer<AudioTrim.Range> onChanged){
        if(closed)return;
        boolean domain=!Objects.equals(uri,source)||lower!=low||upper!=high;uri=source;lower=low;upper=high;minLength=minimum;maxLength=maximum;editable=enabled;changed=onChanged;
        setVisibility(source==null||high<=low||maximum<=0?GONE:VISIBLE);
        if(source==null||high<=low||maximum<=0){requested=null;rendered=null;peaks=null;return;}
        AudioTrim.Range previous=selection;selection=AudioTrim.normalize(lower,upper,minimum,maximum,from,until);
        if(domain){zoomed=false;center();}
        else if(!previous.equals(selection)&&wave.drag<0&&(selection.start()<lo||selection.end()>hi))center();
        else updateText();
        wave.invalidate();
    }
    int width(){int whole=upper-lower;return Math.min(whole,zoomed?Math.max(1800,selection.length()+1400):WINDOW);}
    void center(){int width=width();lo=AudioTrim.centeredWindow(selection.start(),selection.end(),lower,upper,width);hi=lo+width;viewport(true);}
    void viewport(boolean sync){
        if(uri==null||hi<=lo)return;Request next=new Request(uri,lo,hi-lo);
        if(!Objects.equals(next,requested)){requested=next;rendered=null;peaks=null;schedule();}
        if(sync){syncing=true;browse.setMax(Math.max(0,upper-lower-(hi-lo)));browse.setProgress(lo-lower);syncing=false;}
        navigation.setVisibility(hi-lo<upper-lower?VISIBLE:GONE);
        zoom.setVisibility(upper-lower>selection.length()+1800?VISIBLE:GONE);zoom.setText(zoomed?"Alejar":"Acercar al tramo");
        updateText();wave.invalidate();
    }
    void updateText(){
        info.setText("Inicio "+secs(selection.start())+" s  ·  Fin "+secs(selection.end())+" s\nTramo: "+secs(selection.length())+" s");
        windowLabel.setText("Explorar audio · "+secs(lo)+" – "+secs(hi)+" s");
        wave.setContentDescription("Recorte de audio. Inicio "+secs(selection.start())+" segundos, fin "+secs(selection.end())+" segundos. Arrastrá los extremos o el centro.");
    }
    void schedule(){if(closed)return;handler.removeCallbacks(pending);if(requested!=null&&!Objects.equals(requested,rendered))handler.postDelayed(pending,180);}
    @Override protected void onVisibilityChanged(View changed,int visibility){super.onVisibilityChanged(changed,visibility);if(handler!=null&&visibility==VISIBLE)schedule();}
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();schedule();}
    void analyze(){
        if(closed||busy||requested==null||Objects.equals(requested,rendered)||!isShown()||!isAttachedToWindow())return;
        final Request target=requested;busy=true;
        analyzer.execute(()->{
            float[] result=null;
            try{short[] samples=StickerSound.decode(app,target.uri(),target.start(),target.duration());int count=target.duration()*48;if(samples.length<count)samples=Arrays.copyOf(samples,count);result=WavePeaks.compute(samples,BINS);}catch(Exception|OutOfMemoryError ignored){}
            final float[] data=result;
            handler.post(()->{busy=false;if(closed)return;if(Objects.equals(target,requested)){rendered=target;peaks=data;wave.invalidate();}if(!Objects.equals(requested,rendered))schedule();});
        });
    }
    void dispose(){closed=true;handler.removeCallbacksAndMessages(null);analyzer.shutdownNow();}
    final class Wave extends View{
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);int drag=-1;float down;AudioTrim.Range atDown;boolean moving;
        Wave(Context c){super(c);setFocusable(true);}
        int dp(int n){return Brand.dp(getContext(),n);}
        float left(){return dp(12);}float right(){return getWidth()-dp(12);}float x(int ms){return left()+(right()-left())*(ms-lo)/Math.max(1f,hi-lo);}
        int time(float xx){return AudioTrim.clamp(lo+Math.round((hi-lo)*(xx-left())/Math.max(1f,right()-left())),lo,hi);}
        void grip(Canvas c,float x,int color,float top,float bottom){p.setColor(color);p.setStrokeWidth(dp(2));c.drawLine(x,top,x,bottom,p);c.drawRoundRect(x-dp(7),top,x+dp(7),bottom,dp(4),dp(4),p);p.setColor(Brand.INK);p.setStrokeWidth(dp(1));for(int k=-1;k<=1;k++)c.drawLine(x+dp(k*3),(top+bottom)/2-dp(8),x+dp(k*3),(top+bottom)/2+dp(8),p);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float l=left(),r=right(),top=dp(6),bottom=getHeight()-dp(23),h=bottom-top;if(r<=l||h<=0||hi<=lo)return;
            p.setColor(0xff211730);c.drawRoundRect(l,top,r,bottom,dp(6),dp(6),p);
            float a=x(selection.start()),b=x(selection.end()),cl=Math.max(l,Math.min(r,a)),cr=Math.max(l,Math.min(r,b));
            p.setColor(0x2534eeee);if(cr>cl)c.drawRect(cl,top,cr,bottom,p);
            float[] v=peaks;p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xff5a406e);p.setStrokeWidth(dp(1));c.drawLine(l,(top+bottom)/2,r,(top+bottom)/2,p);
            if(v!=null){p.setStrokeWidth(Math.max(1,(r-l)/v.length*.58f));for(int i=0;i<v.length;i++){float xx=l+(i+.5f)*(r-l)/v.length,amplitude=Math.max(dp(1),(float)Math.sqrt(v[i])*h*.45f);p.setColor(xx>=a&&xx<=b?Brand.CYAN:0xff735c92);c.drawLine(xx,(top+bottom)/2-amplitude,xx,(top+bottom)/2+amplitude,p);}}
            else{p.setColor(Brand.MUTED);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(dp(11));c.drawText(Objects.equals(requested,rendered)?"Onda no disponible":"Leyendo onda…",(l+r)/2,(top+bottom)/2-dp(8),p);}
            if(cr>cl){p.setColor(Brand.CYAN);p.setStrokeWidth(dp(2));c.drawLine(cl,top,cr,top,p);c.drawLine(cl,bottom,cr,bottom,p);float mid=(cl+cr)/2;p.setTextSize(dp(16));p.setTypeface(Brand.BOLD);p.setTextAlign(Paint.Align.CENTER);c.drawText("↔",mid,bottom+dp(17),p);}
            if(a>=l&&a<=r)grip(c,a,Brand.CYAN,top,bottom);if(b>=l&&b<=r)grip(c,b,Brand.PINK,top,bottom);
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(!editable||uri==null||hi<=lo||selection.length()<=0)return false;
            float xx=e.getX(),a=x(selection.start()),b=x(selection.end());int action=e.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN){
                getParent().requestDisallowInterceptTouchEvent(true);down=xx;atDown=selection;moving=false;
                float ad=Math.abs(xx-a),bd=Math.abs(xx-b),hit=Math.min(dp(24),Math.max(dp(4),(b-a)/3));
                if(e.getY()>=getHeight()-dp(23)&&xx>=a-dp(20)&&xx<=b+dp(20))drag=2;
                else if(xx>=a+hit&&xx<=b-hit)drag=2;
                else if(Math.min(ad,bd)<=dp(24)&&(a>=left()&&a<=right()||b>=left()&&b<=right()))drag=ad<=bd?0:1;
                else drag=3;return true;
            }
            if(drag<0)return false;
            if(action==MotionEvent.ACTION_MOVE||action==MotionEvent.ACTION_UP){
                if(Math.abs(xx-down)>=ViewConfiguration.get(getContext()).getScaledTouchSlop())moving=true;
                AudioTrim.Range next=atDown;
                if(drag==0||drag==1)next=AudioTrim.resize(atDown,drag==0,time(xx),lower,upper,minLength,maxLength);
                else if(drag==2&&moving)next=AudioTrim.move(atDown,atDown.start()+Math.round((hi-lo)*(xx-down)/Math.max(1f,right()-left())),lower,upper);
                else if(drag==3)next=AudioTrim.move(atDown,time(xx)-atDown.length()/2,lower,upper);
                selection=next;updateText();invalidate();
                if(action==MotionEvent.ACTION_UP){drag=-1;getParent().requestDisallowInterceptTouchEvent(false);performClick();if(!next.equals(atDown))changed.accept(next);if(selection.start()<lo||selection.end()>hi)center();}
                return true;
            }
            if(action==MotionEvent.ACTION_CANCEL){selection=atDown;drag=-1;updateText();invalidate();getParent().requestDisallowInterceptTouchEvent(false);return true;}return true;
        }
        @Override public boolean performClick(){super.performClick();return true;}
    }
}
