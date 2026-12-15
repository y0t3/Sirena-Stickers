package com.sirena.stickers;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.Locale;
import java.util.concurrent.*;

public final class EditorActivity extends Activity {
    final int BG=0xff14171f,CARD=0xff252a36,PINK=0xffb5a4ff,WHITE=0xfff4f2ff,MUTED=0xffb8bdce;
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    final Handler handler=new Handler(Looper.getMainLooper());
    Uri uri; VideoView video; ImageView sourceImage,output; Button play,preview,save;
    SeekBar start,span,size,zoom,cropX,cropY; TextView startLabel,spanLabel,sizeLabel,status,sourceLabel; EditText name,phrase;
    CheckBox green; Spinner style,position,framing,speed,imageMotion; LinearLayout trim;
    boolean isVideo=false,ready=false,changing=false,working=false; int total=0,revision=0;
    byte[] result; Drawable sourceDrawable,resultDrawable;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    TextView label(String s,int sz,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(sz);t.setTextColor(color);return t;}
    GradientDrawable rounded(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(12));return d;}
    Button btn(String s,View.OnClickListener cb){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextColor(WHITE);b.setTextSize(16);b.setBackground(rounded(0xff6954de));b.setOnClickListener(cb);return b;}
    void space(LinearLayout l,int n){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));}
    void button(LinearLayout l,Button b){l.addView(b,new LinearLayout.LayoutParams(-1,dp(48)));space(l,8);}
    LinearLayout panel(LinearLayout parent,String title){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(12),dp(12),dp(12),dp(12));l.setBackground(rounded(CARD));l.addView(label(title,19,WHITE));space(l,8);parent.addView(l,new LinearLayout.LayoutParams(-1,-2));space(parent,12);return l;}
    EditText field(LinearLayout l,String hint,String value,int max,boolean multi){
        EditText e=new EditText(this);e.setTextColor(WHITE);e.setHintTextColor(MUTED);e.setHint(hint);e.setText(value);e.setSingleLine(!multi);e.setMaxLines(multi?3:1);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});l.addView(e,new LinearLayout.LayoutParams(-1,-2));return e;
    }
    Spinner choices(LinearLayout l,String title,String[] items){l.addView(label(title,13,MUTED));Spinner s=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,items);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);l.addView(s,new LinearLayout.LayoutParams(-1,dp(46)));return s;}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);uri=getIntent().getData();try{if(uri==null&&getIntent().hasExtra("motion_id"))uri=Uri.fromFile(MotionStore.file(this,getIntent().getStringExtra("motion_id")));if(uri==null&&getIntent().hasExtra("single_id"))uri=Uri.fromFile(SingleStore.file(this,getIntent().getStringExtra("single_id")));}catch(Exception ex){finish();return;}if(uri==null){finish();return;}
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(20),dp(18),dp(22));scroll.addView(root);setContentView(scroll);
        if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets b=in.getInsets(WindowInsets.Type.systemBars());v.setPadding(dp(18)+b.left,dp(18)+b.top,dp(18)+b.right,dp(18)+b.bottom);return in;});
        root.addView(label("✦ Editar sticker",29,PINK));root.addView(label("Editá un sticker a la vez.",15,MUTED));space(root,14);
        LinearLayout src=panel(root,"1. Archivo original");
        sourceLabel=label("Abriendo archivo…",13,MUTED);src.addView(sourceLabel);
        sourceImage=new ImageView(this);sourceImage.setScaleType(ImageView.ScaleType.FIT_CENTER);sourceImage.setBackground(new Checker());src.addView(sourceImage,new LinearLayout.LayoutParams(-1,dp(208)));
        video=new VideoView(this);video.setVisibility(View.GONE);src.addView(video,new LinearLayout.LayoutParams(-1,dp(208)));
        play=btn("Reproducir tramo",v->playSource());play.setVisibility(View.GONE);button(src,play);
        trim=new LinearLayout(this);trim.setOrientation(LinearLayout.VERTICAL);trim.setVisibility(View.GONE);src.addView(trim);
        startLabel=label("Inicio: 0,0 s",14,WHITE);trim.addView(startLabel);start=new SeekBar(this);trim.addView(start);
        spanLabel=label("Duración: 2,5 s",14,WHITE);trim.addView(spanLabel);span=new SeekBar(this);trim.addView(span);
        LinearLayout fine=new LinearLayout(this);Button minus=btn("− 0,1 s",v->nudge(-100));Button plus=btn("+ 0,1 s",v->nudge(100));fine.addView(minus,new LinearLayout.LayoutParams(0,dp(44),1));LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(0,dp(44),1);fp.setMarginStart(dp(6));fine.addView(plus,fp);trim.addView(fine);
        trim.addView(label("Hasta 6 segundos. Escuchá el diálogo y ajustá el inicio. El sticker final no tiene audio.",12,MUTED));
        LinearLayout options=panel(root,"2. Encuadre y texto");
        framing=choices(options,"Formato",new String[]{"Completo (sin cortar)","Cuadrado (llenar sticker)"});
        options.addView(label("Zoom / acercar",13,MUTED));zoom=new SeekBar(this);zoom.setMax(200);options.addView(zoom);
        options.addView(label("Posición horizontal del recorte",13,MUTED));cropX=new SeekBar(this);cropX.setMax(100);cropX.setProgress(50);options.addView(cropX);
        options.addView(label("Posición vertical del recorte",13,MUTED));cropY=new SeekBar(this);cropY.setMax(100);cropY.setProgress(50);options.addView(cropY);
        speed=choices(options,"Velocidad final",new String[]{"0,75×","Normal · 1×","1,25×","1,5×","2×"});speed.setSelection(1);
        imageMotion=choices(options,"Animar una imagen fija",new String[]{"Sin movimiento","Rebote","Pulso","Temblor","Giro suave"});
        name=field(options,"Nombre para guardar",getIntent().getStringExtra("name")==null?"":getIntent().getStringExtra("name"),128,false);
        green=new CheckBox(this);green.setText("Quitar fondo verde uniforme");green.setTextColor(WHITE);green.setChecked(getIntent().getBooleanExtra("green",false));options.addView(green);
        options.addView(label("Texto opcional",14,MUTED));
        phrase=field(options,"Escribí el diálogo o una frase…", "",140,true);
        style=choices(options,"Estilo de texto",StickerText.STYLES);style.setSelection(4);
        position=choices(options,"Ubicación",new String[]{"Arriba (separado)","Centro (sobre imagen)","Abajo (separado)","Subtítulo sobre imagen"});position.setSelection(3);
        sizeLabel=label("Tamaño del texto: 64",14,WHITE);options.addView(sizeLabel);
        size=new SeekBar(this);size.setMax(68);size.setProgress(36);options.addView(size);
        options.addView(label("El encuadre se aplica al resultado. Subtítulo se superpone en la parte baja; las otras posiciones pueden reservar espacio.",12,MUTED));
        LinearLayout out=panel(root,"3. Resultado");
        output=new ImageView(this);output.setScaleType(ImageView.ScaleType.FIT_CENTER);output.setBackground(new Checker());out.addView(output,new LinearLayout.LayoutParams(-1,dp(248)));
        status=label("Generá la vista previa para comprobar animación y transparencia.",13,MUTED);out.addView(status);space(out,8);
        preview=btn("Generar vista previa",v->generate());preview.setEnabled(false);button(out,preview);
        save=btn("Guardar sticker",v->save());save.setEnabled(false);button(out,save);
        Button back=btn("Volver",v->finish());back.setBackground(rounded(0xff41445a));button(root,back);
        SeekBar.OnSeekBarChangeListener listener=new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int p,boolean user){if(changing||!user)return;if(bar==size){sizeLabel.setText("Tamaño del texto: "+(28+p));invalidatePreview();}else{updateTrim(bar==start);invalidatePreview();}}
            public void onStartTrackingTouch(SeekBar bar){if(bar!=size&&isVideo&&video.isPlaying()){video.pause();play.setText("Reproducir tramo");}}
            public void onStopTrackingTouch(SeekBar bar){if(bar!=size&&isVideo&&ready)video.seekTo(start.getProgress());}
        };
        start.setOnSeekBarChangeListener(listener);span.setOnSeekBarChangeListener(listener);size.setOnSeekBarChangeListener(listener);
        green.setOnCheckedChangeListener((b,c)->invalidatePreview());
        phrase.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int z){}public void onTextChanged(CharSequence s,int a,int before,int count){invalidatePreview();}public void afterTextChanged(Editable e){}});
        AdapterView.OnItemSelectedListener sel=new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int pos,long id){invalidatePreview();}public void onNothingSelected(AdapterView<?> p){}};
        for(Spinner spinner:new Spinner[]{style,position,framing,speed,imageMotion})spinner.setOnItemSelectedListener(sel);
        SeekBar.OnSeekBarChangeListener cropListener=new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int n,boolean user){if(user)invalidatePreview();}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}};for(SeekBar bar:new SeekBar[]{zoom,cropX,cropY})bar.setOnSeekBarChangeListener(cropListener);
        inspect();
    }
    void inspect(){
        worker.execute(()->{try{
            String mime=getContentResolver().getType(uri);
            byte[] h=new byte[12];try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("No se pudo abrir");int n=0,k;while(n<h.length&&(k=in.read(h,n,h.length-n))>0)n+=k;}
            boolean gif=Workshop.tag(h,0,"GIF8"),webp=Workshop.tag(h,0,"RIFF")&&Workshop.tag(h,8,"WEBP");
            boolean image=gif||webp||(mime!=null&&mime.startsWith("image/"));
            if(image){
                int duration=0;if(gif){try(InputStream in=getContentResolver().openInputStream(uri)){byte[] b=PackStore.read(in,20*1024*1024);Movie m=Movie.decodeByteArray(b,0,b.length);if(m!=null)duration=m.duration();}}
                Drawable d=ImageDecoder.decodeDrawable(ImageDecoder.createSource(getContentResolver(),uri),(dec,info,src)->{int w=info.getSize().getWidth(),hh=info.getSize().getHeight();float q=Math.min(1f,512f/Math.max(w,hh));dec.setTargetSize(Math.max(1,Math.round(w*q)),Math.max(1,Math.round(hh*q)));});
                final int dur=duration;runOnUiThread(()->{if(isDestroyed())return;sourceDrawable=d;sourceImage.setImageDrawable(d);if(d instanceof AnimatedImageDrawable a)a.start();if(gif&&dur>=200)configureTrim(dur);sourceLabel.setText(gif?"GIF · la vista original muestra el archivo completo":webp?"WebP · conserva todos sus cuadros":"Imagen");ready=true;preview.setEnabled(true);});
            }else{
                runOnUiThread(()->{if(isDestroyed())return;isVideo=true;sourceImage.setVisibility(View.GONE);video.setVisibility(View.VISIBLE);play.setVisibility(View.VISIBLE);play.setEnabled(false);
                    video.setOnPreparedListener(mp->{mp.setVolume(1,1);int d=video.getDuration();if(d<200){sourceLabel.setText("Video demasiado corto");return;}configureTrim(d);ready=true;preview.setEnabled(true);play.setEnabled(true);sourceLabel.setText("Video · "+seconds(d)+" s");video.seekTo(0);});
                    video.setOnCompletionListener(mp->{play.setText("Reproducir tramo");video.seekTo(start.getProgress());});
                    video.setOnErrorListener((mp,what,extra)->{sourceLabel.setText("No se pudo reproducir el original");ready=false;preview.setEnabled(false);return true;});video.setVideoURI(uri);
                });
            }
        }catch(Exception e){runOnUiThread(()->{if(!isDestroyed())sourceLabel.setText("No se pudo abrir: "+e.getMessage());});}});
    }
    String seconds(int ms){return String.format(Locale.forLanguageTag("es-AR"),"%.1f",ms/1000f);}
    void configureTrim(int d){total=d;changing=true;start.setMax(Math.max(0,d-200));start.setProgress(0);span.setMax(Math.max(0,Math.min(6000,d)-200));span.setProgress(Math.max(0,Math.min(2500,d)-200));changing=false;trim.setVisibility(View.VISIBLE);updateTrim(false);}
    void nudge(int delta){if(total<200)return;start.setProgress(Math.max(0,Math.min(start.getMax(),start.getProgress()+delta)));updateTrim(true);if(isVideo&&ready){video.pause();video.seekTo(start.getProgress());play.setText("Reproducir tramo");}invalidatePreview();}
    void updateTrim(boolean fromStart){if(total<200)return;changing=true;int length=span.getProgress()+200;span.setMax(Math.max(0,Math.min(6000,total-start.getProgress())-200));span.setProgress(Math.max(0,Math.min(length-200,span.getMax())));startLabel.setText("Inicio: "+seconds(start.getProgress())+" s");spanLabel.setText("Duración: "+seconds(span.getProgress()+200)+" s");changing=false;}
    final Runnable stopAtEnd=new Runnable(){public void run(){if(isVideo&&video!=null&&video.isPlaying()){if(video.getCurrentPosition()>=start.getProgress()+span.getProgress()+200){video.pause();video.seekTo(start.getProgress());play.setText("Reproducir tramo");}else handler.postDelayed(this,50);}}};
    void playSource(){if(!ready||!isVideo)return;if(video.isPlaying()){video.pause();play.setText("Reproducir tramo");handler.removeCallbacks(stopAtEnd);}else{video.seekTo(start.getProgress());video.start();play.setText("Pausar");handler.removeCallbacks(stopAtEnd);handler.postDelayed(stopAtEnd,100);}}
    void invalidatePreview(){revision++;result=null;if(save!=null)save.setEnabled(false);if(resultDrawable instanceof AnimatedImageDrawable a)a.stop();if(output!=null)output.setImageDrawable(null);resultDrawable=null;if(status!=null)status.setText("Generá la vista previa para comprobar los cambios.");}
    void generate(){
        if(!ready||working)return;final int rev=revision;final int offset=total>=200?start.getProgress():0,duration=total>=200?span.getProgress()+200:2500;
        final boolean remove=green.isChecked();
        final Workshop.Edit edit=new Workshop.Edit(framing.getSelectedItemPosition()==1,1+zoom.getProgress()/100f,cropX.getProgress()/100f,cropY.getProgress()/100f,new float[]{.75f,1f,1.25f,1.5f,2f}[speed.getSelectedItemPosition()],imageMotion.getSelectedItemPosition());
        final StickerText.Options opt=new StickerText.Options(phrase.getText().toString(),style.getSelectedItemPosition(),position.getSelectedItemPosition(),28+size.getProgress());
        working=true;preview.setEnabled(false);save.setEnabled(false);status.setText("Procesando vista previa…");
        if(isVideo&&video.isPlaying()){video.pause();play.setText("Reproducir tramo");}
        worker.execute(()->{try{
            byte[] b=Workshop.convert(this,uri,offset,duration,remove,opt,edit);
            Drawable d=ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(b)));
            runOnUiThread(()->{if(isDestroyed())return;working=false;preview.setEnabled(ready);if(revision!=rev){status.setText("Los ajustes cambiaron. Generá otra vista previa.");return;}
                if(resultDrawable instanceof AnimatedImageDrawable a)a.stop();resultDrawable=d;result=b;output.setImageDrawable(d);if(d instanceof AnimatedImageDrawable a){a.setRepeatCount(AnimatedImageDrawable.REPEAT_INFINITE);a.start();}status.setText("Vista previa real · "+(b.length/1024)+" KB · 512 × 512");save.setEnabled(true);
            });
        }catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;working=false;preview.setEnabled(ready);status.setText(e.getMessage()==null?"No se pudo convertir":e.getMessage());});}});
    }
    void save(){
        if(result==null||working)return;byte[] b=result;String n=name.getText().toString().trim();if(n.isEmpty())n=phrase.getText().toString().trim();if(n.isEmpty())n="Sticker";final String label=n;
        working=true;save.setEnabled(false);preview.setEnabled(false);status.setText("Guardando…");
        worker.execute(()->{try{SingleStore.save(this,label,b);runOnUiThread(()->{if(!isDestroyed()){Toast.makeText(this,"Sticker guardado en Mis stickers",Toast.LENGTH_SHORT).show();finish();}});}catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;working=false;preview.setEnabled(ready);save.setEnabled(result!=null);status.setText(e.getMessage());});}});
    }
    @Override protected void onPause(){super.onPause();handler.removeCallbacks(stopAtEnd);if(isVideo&&video.isPlaying()){video.pause();play.setText("Reproducir tramo");}if(sourceDrawable instanceof AnimatedImageDrawable a)a.stop();if(resultDrawable instanceof AnimatedImageDrawable a)a.stop();}
    @Override protected void onResume(){super.onResume();if(sourceDrawable instanceof AnimatedImageDrawable a)a.start();if(resultDrawable instanceof AnimatedImageDrawable a)a.start();}
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);if(video!=null)video.stopPlayback();if(sourceDrawable instanceof AnimatedImageDrawable a)a.stop();if(resultDrawable instanceof AnimatedImageDrawable a)a.stop();worker.shutdownNow();super.onDestroy();}
    final class Checker extends Drawable{
        final Paint p=new Paint();
        @Override public void draw(Canvas c){Rect r=getBounds();int tile=dp(12);for(int y=r.top;y<r.bottom;y+=tile)for(int x=r.left;x<r.right;x+=tile){p.setColor((((x-r.left)/tile+(y-r.top)/tile)&1)==0?0xff4c3859:0xff34263e);c.drawRect(x,y,Math.min(x+tile,r.right),Math.min(y+tile,r.bottom),p);}}
        @Override public void setAlpha(int a){}@Override public void setColorFilter(ColorFilter cf){}@Override public int getOpacity(){return PixelFormat.OPAQUE;}
    }
}
