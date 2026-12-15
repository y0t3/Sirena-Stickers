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
import java.util.*;
import java.util.concurrent.*;

public final class EditorActivity extends Activity {
    final int BG=0xff14171f,CARD=0xff252a36,PINK=0xffb5a4ff,WHITE=0xfff4f2ff,MUTED=0xffb8bdce;
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    final Handler handler=new Handler(Looper.getMainLooper());
    Uri uri; VideoView video; ImageView sourceImage,output; Button play,preview,save;
    SeekBar start,span,size,zoom,cropX,cropY; TextView startLabel,spanLabel,sizeLabel,status,sourceLabel; EditText name,phrase;
    CheckBox green; Spinner style,position,framing,speed,imageMotion; LinearLayout trim;
    boolean isVideo=false,ready=false,changing=false,working=false; int total=0,revision=0;
    byte[] result,resultSound; Drawable sourceDrawable,resultDrawable; Spinner soundMode; Button listenSound; TextView soundLabel; Uri audioUri; android.media.MediaPlayer soundPlayer; File soundPreview;
    final ArrayList<Timeline.Cue> cues=new ArrayList<>();Timeline.Mask mask;LinearLayout cueList;SeekBar cursor;TextView cursorLabel,activeLabel,maskLabel;Spinner coverStyle,coverScope;Button chooseMaskCue;Timeline.Cue linkedCue;TimelineView timeline;boolean selectingMask,hasAnimatedSource;float maskX,maskY;int seekRevision;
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
        super.onCreate(state);uri=getIntent().getData();try{if(uri==null&&getIntent().hasExtra("download_id"))uri=Uri.fromFile(LinkImport.file(this,getIntent().getStringExtra("download_id")));if(uri==null&&getIntent().hasExtra("motion_id"))uri=Uri.fromFile(MotionStore.file(this,getIntent().getStringExtra("motion_id")));if(uri==null&&getIntent().hasExtra("single_id"))uri=Uri.fromFile(SingleStore.file(this,getIntent().getStringExtra("single_id")));}catch(Exception ex){finish();return;}if(uri==null){finish();return;}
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
        trim.addView(label("Hasta 6 segundos. Escuchá el diálogo y ajustá el inicio. Podés conservar el sonido en la sección Sonido.",12,MUTED));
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
        LinearLayout dialogue=panel(root,"3. Diálogo por momentos");
        dialogue.addView(label("Cada frase aparece y desaparece en su intervalo. Si agregás frases acá, se usa este diálogo en lugar del texto fijo.",13,MUTED));
        cursorLabel=label("Posición: 0,00 s",14,WHITE);dialogue.addView(cursorLabel);
        timeline=new TimelineView();dialogue.addView(timeline,new LinearLayout.LayoutParams(-1,dp(48)));
        cursor=new SeekBar(this);cursor.setMax(2500);dialogue.addView(cursor);
        activeLabel=label("Sin texto",15,PINK);dialogue.addView(activeLabel);
        button(dialogue,btn("+ Agregar frase",v->editCue(-1)));
        cueList=new LinearLayout(this);cueList.setOrientation(LinearLayout.VERTICAL);dialogue.addView(cueList);
        LinearLayout repair=panel(root,"4. Cubrir texto original");
        repair.addView(label("Generá una vista previa, tocá Marcar zona y arrastrá un rectángulo sobre el texto viejo. Elegí cuándo se aplica. No reconstruye lo que había detrás.",13,MUTED));
        coverStyle=choices(repair,"Tipo de parche",new String[]{"Negro","Blanco","Transparente (borrar zona)"});
        coverScope=choices(repair,"¿Cuándo cubrir el texto?",new String[]{"Todo el sticker","Durante cada subtítulo","Solo una frase"});
        chooseMaskCue=btn("Elegir frase",v->selectMaskCue());chooseMaskCue.setVisibility(View.GONE);button(repair,chooseMaskCue);
        maskLabel=label("Sin zona marcada",13,MUTED);repair.addView(maskLabel);
        button(repair,btn("Marcar zona en la vista previa",v->{if(result==null){status.setText("Primero generá una vista previa.");output.requestFocus();return;}selectingMask=true;if(resultDrawable instanceof AnimatedImageDrawable a)a.stop();status.setText("Arrastrá sobre el texto viejo en la imagen de abajo.");output.requestFocus();}));
        button(repair,btn("Quitar parche",v->{mask=null;selectingMask=false;refreshMaskLabel();invalidatePreview();}));
        LinearLayout audio=panel(root,"5. Sonido del sticker · prueba");
        soundMode=choices(audio,"Audio",new String[]{"Sin sonido","Conservar audio del video","Elegir archivo de audio"});
        soundLabel=label("El sonido se guarda junto al sticker. Audio original: misma velocidad que el video (1×).",13,MUTED);audio.addView(soundLabel);
        button(audio,btn("Elegir audio del celular",v->{if(!working)startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("audio/*").addCategory(Intent.CATEGORY_OPENABLE),401);}));
        if(getIntent().hasExtra("single_id")){File saved=SingleStore.soundFile(this,getIntent().getStringExtra("single_id"));if(saved.isFile()){audioUri=Uri.fromFile(saved);soundMode.setSelection(2);soundLabel.setText("Audio guardado de la creación original");}}
        soundMode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int i,long id){invalidatePreview();}public void onNothingSelected(AdapterView<?> a){}});
        LinearLayout out=panel(root,"6. Resultado");
        output=new ImageView(this);output.setScaleType(ImageView.ScaleType.FIT_CENTER);output.setBackground(new Checker());out.addView(output,new LinearLayout.LayoutParams(-1,dp(248)));
        output.setOnTouchListener((v,event)->{
            if(!selectingMask)return false;
            float side=Math.min(output.getWidth(),output.getHeight()),left=(output.getWidth()-side)/2,top=(output.getHeight()-side)/2;
            float x=Math.max(0,Math.min(1,(event.getX()-left)/side)),y=Math.max(0,Math.min(1,(event.getY()-top)/side));
            if(event.getAction()==MotionEvent.ACTION_DOWN){maskX=x;maskY=y;output.getParent().requestDisallowInterceptTouchEvent(true);return true;}
            if(event.getAction()==MotionEvent.ACTION_UP){output.getParent().requestDisallowInterceptTouchEvent(false);selectingMask=false;
                if(Math.abs(x-maskX)<.015f||Math.abs(y-maskY)<.015f){status.setText("Zona muy pequeña. Volvé a marcar.");return true;}
                mask=new Timeline.Mask(Math.min(x,maskX),Math.min(y,maskY),Math.max(x,maskX),Math.max(y,maskY),coverStyle.getSelectedItemPosition());refreshMaskLabel();invalidatePreview();v.performClick();return true;}
            if(event.getAction()==MotionEvent.ACTION_CANCEL){selectingMask=false;output.getParent().requestDisallowInterceptTouchEvent(false);}return true;
        });
        status=label("Generá la vista previa para comprobar animación y transparencia.",13,MUTED);out.addView(status);space(out,8);
        preview=btn("Generar vista previa",v->generate());preview.setEnabled(false);button(out,preview);
        listenSound=btn("Escuchar sonido",v->playSound());listenSound.setEnabled(false);button(out,listenSound);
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
        speed.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int i,long id){refreshTimeline();invalidatePreview();}public void onNothingSelected(AdapterView<?> a){}});
        imageMotion.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int i,long id){refreshTimeline();invalidatePreview();}public void onNothingSelected(AdapterView<?> a){}});
        coverScope.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int i,long id){refreshMaskLabel();if(mask!=null)invalidatePreview();}public void onNothingSelected(AdapterView<?> a){}});
        coverStyle.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int i,long id){if(mask!=null&&mask.mode()!=i){mask=new Timeline.Mask(mask.left(),mask.top(),mask.right(),mask.bottom(),i);invalidatePreview();}}public void onNothingSelected(AdapterView<?> a){}});
        cursor.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar bar,int ms,boolean user){refreshCursor();}public void onStartTrackingTouch(SeekBar bar){if(isVideo&&video.isPlaying()){video.pause();play.setText("Reproducir tramo");}}public void onStopTrackingTouch(SeekBar bar){seekSource();}});
        refreshTimeline();
        SeekBar.OnSeekBarChangeListener cropListener=new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int n,boolean user){if(user)invalidatePreview();}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}};for(SeekBar bar:new SeekBar[]{zoom,cropX,cropY})bar.setOnSeekBarChangeListener(cropListener);
        inspect();
    }
    void inspect(){
        worker.execute(()->{try{
            String mime=Workshop.mime(this,uri);
            byte[] h=new byte[12];try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("No se pudo abrir");int n=0,k;while(n<h.length&&(k=in.read(h,n,h.length-n))>0)n+=k;}
            boolean gif=Workshop.tag(h,0,"GIF8"),webp=Workshop.tag(h,0,"RIFF")&&Workshop.tag(h,8,"WEBP");
            boolean image=gif||webp||(mime!=null&&mime.startsWith("image/"));
            if(image){
                int duration=0;if(webp){try(InputStream in=getContentResolver().openInputStream(uri)){duration=Workshop.webpDuration(PackStore.read(in,20*1024*1024));}}if(gif){try(InputStream in=getContentResolver().openInputStream(uri)){byte[] b=PackStore.read(in,20*1024*1024);Movie m=Movie.decodeByteArray(b,0,b.length);if(m!=null)duration=m.duration();}}
                Drawable d=ImageDecoder.decodeDrawable(ImageDecoder.createSource(getContentResolver(),uri),(dec,info,src)->{int w=info.getSize().getWidth(),hh=info.getSize().getHeight();float q=Math.min(1f,512f/Math.max(w,hh));dec.setTargetSize(Math.max(1,Math.round(w*q)),Math.max(1,Math.round(hh*q)));});
                final int dur=duration;runOnUiThread(()->{if(isDestroyed())return;sourceDrawable=d;sourceImage.setImageDrawable(d);if(d instanceof AnimatedImageDrawable a)a.start();if(dur>=200){hasAnimatedSource=true;configureTrim(dur);span.setProgress(Math.max(0,Math.min(6000,dur)-200));updateTrim(false);}sourceLabel.setText(gif?"GIF animado":webp?"WebP · "+(dur>0?seconds(dur)+" s":"imagen fija"):"Imagen");ready=true;preview.setEnabled(true);});
            }else{
                runOnUiThread(()->{if(isDestroyed())return;isVideo=true;sourceImage.setVisibility(View.GONE);video.setVisibility(View.VISIBLE);play.setVisibility(View.VISIBLE);play.setEnabled(false);
                    video.setOnPreparedListener(mp->{mp.setVolume(1,1);int d=video.getDuration();if(d<200){sourceLabel.setText("Video demasiado corto");return;}hasAnimatedSource=true;configureTrim(d);ready=true;preview.setEnabled(true);play.setEnabled(true);sourceLabel.setText("Video · "+seconds(d)+" s");video.seekTo(0);});
                    video.setOnCompletionListener(mp->{play.setText("Reproducir tramo");video.seekTo(start.getProgress());});
                    video.setOnErrorListener((mp,what,extra)->{sourceLabel.setText("No se pudo reproducir el original");ready=false;preview.setEnabled(false);return true;});video.setVideoURI(uri);
                });
            }
        }catch(Exception e){runOnUiThread(()->{if(!isDestroyed())sourceLabel.setText("No se pudo abrir: "+e.getMessage());});}});
    }
    String seconds(int ms){return String.format(Locale.forLanguageTag("es-AR"),"%.1f",ms/1000f);}
    void configureTrim(int d){total=d;changing=true;start.setMax(Math.max(0,d-200));start.setProgress(0);span.setMax(Math.max(0,Math.min(6000,d)-200));span.setProgress(Math.max(0,Math.min(2500,d)-200));changing=false;trim.setVisibility(View.VISIBLE);updateTrim(false);}
    void nudge(int delta){if(total<200)return;start.setProgress(Math.max(0,Math.min(start.getMax(),start.getProgress()+delta)));updateTrim(true);if(isVideo&&ready){video.pause();video.seekTo(start.getProgress());play.setText("Reproducir tramo");}invalidatePreview();}
    void updateTrim(boolean fromStart){if(total<200)return;changing=true;int length=span.getProgress()+200;span.setMax(Math.max(0,Math.min(6000,total-start.getProgress())-200));span.setProgress(Math.max(0,Math.min(length-200,span.getMax())));startLabel.setText("Inicio: "+seconds(start.getProgress())+" s");spanLabel.setText("Duración: "+seconds(span.getProgress()+200)+" s");changing=false;refreshTimeline();}
    final Runnable stopAtEnd=new Runnable(){public void run(){if(isVideo&&video!=null&&video.isPlaying()){if(video.getCurrentPosition()>=start.getProgress()+span.getProgress()+200){video.pause();video.seekTo(start.getProgress());play.setText("Reproducir tramo");}else handler.postDelayed(this,50);}}};
    void playSource(){if(!ready||!isVideo)return;if(video.isPlaying()){video.pause();play.setText("Reproducir tramo");handler.removeCallbacks(stopAtEnd);}else{video.seekTo(start.getProgress());video.start();play.setText("Pausar");handler.removeCallbacks(stopAtEnd);handler.postDelayed(stopAtEnd,100);}}
    void invalidatePreview(){selectingMask=false;revision++;result=null;resultSound=null;stopSound();if(listenSound!=null)listenSound.setEnabled(false);if(save!=null)save.setEnabled(false);if(resultDrawable instanceof AnimatedImageDrawable a)a.stop();if(output!=null)output.setImageDrawable(null);resultDrawable=null;if(status!=null)status.setText("Generá la vista previa para comprobar los cambios.");}
    float speedValue(){return new float[]{.75f,1,1.25f,1.5f,2}[speed.getSelectedItemPosition()];}
    int finalDuration(){return Math.max(100,Math.round((total>=200?span.getProgress()+200:imageMotion.getSelectedItemPosition()!=0?2000:100)/speedValue()));}
    String precise(int ms){return String.format(Locale.forLanguageTag("es-AR"),"%.2f",ms/1000f);}
    void refreshCursor(){if(cursor==null)return;int ms=cursor.getProgress();cursorLabel.setText("Posición: "+precise(ms)+" s / "+precise(finalDuration())+" s");int i=Timeline.active(cues,ms==finalDuration()?Math.max(0,ms-1):ms);activeLabel.setText(i<0?"Sin texto":cues.get(i).text());timeline.invalidate();}
    void refreshTimeline(){if(cursor==null)return;cursor.setMax(finalDuration());refreshCursor();renderCues();refreshMaskLabel();}
    void renderCues(){if(cueList==null)return;cueList.removeAllViews();for(int i=0;i<cues.size();i++){final int index=i;Timeline.Cue c=cues.get(i);String suffix=c.end()>finalDuration()?" · excede el tramo":"";button(cueList,btn(c.text()+" · "+precise(c.start())+"–"+precise(c.end())+" s"+suffix,v->editCue(index)));}timeline.invalidate();}
    void seekSource(){
        if(!ready)return;final int ms=Math.min(Math.max(0,total-1),start.getProgress()+Math.round(cursor.getProgress()*speedValue()));
        if(isVideo){video.pause();video.seekTo(ms);play.setText("Reproducir tramo");return;}
        if(!hasAnimatedSource)return;final int token=++seekRevision;
        if(sourceDrawable instanceof AnimatedImageDrawable a)a.stop();
        worker.execute(()->{Workshop.Clip clip=null;try{byte[] bytes;try(InputStream in=getContentResolver().openInputStream(uri)){bytes=PackStore.read(in,20*1024*1024);}
            if(Workshop.tag(bytes,0,"GIF8")){Movie movie=Movie.decodeByteArray(bytes,0,bytes.length);if(movie==null)return;float s=Math.min(1,512f/Math.max(movie.width(),movie.height()));Bitmap b=Bitmap.createBitmap(Math.max(1,Math.round(movie.width()*s)),Math.max(1,Math.round(movie.height()*s)),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.scale(s,s);movie.setTime(ms);movie.draw(c,0,0);runOnUiThread(()->{if(!isDestroyed()&&token==seekRevision)sourceImage.setImageBitmap(b);else b.recycle();});}
            else{clip=Workshop.webp(bytes,ms,100);Bitmap b=clip.frames().get(0).image().copy(Bitmap.Config.ARGB_8888,false);runOnUiThread(()->{if(!isDestroyed()&&token==seekRevision)sourceImage.setImageBitmap(b);else b.recycle();});}
        }catch(Exception ignored){}finally{Workshop.release(clip);}});
    }
    void refreshMaskLabel(){
        if(coverScope==null||maskLabel==null||chooseMaskCue==null)return;
        int scope=coverScope.getSelectedItemPosition();
        chooseMaskCue.setVisibility(scope==2?View.VISIBLE:View.GONE);
        chooseMaskCue.setText(linkedCue==null?"Elegir frase":"Frase: "+linkedCue.text());
        String when=scope==0?"Todo el sticker":scope==1?"Durante cada subtítulo":linkedCue==null?"Elegí una frase":precise(linkedCue.start())+"–"+precise(linkedCue.end())+" s";
        maskLabel.setText((mask==null?"Sin zona marcada":"Zona marcada")+" · "+when);
        if(timeline!=null)timeline.invalidate();
    }
    void selectMaskCue(){
        if(cues.isEmpty()){new AlertDialog.Builder(this).setMessage("Agregá una frase en Diálogo por momentos.").setPositiveButton("Aceptar",null).show();return;}
        String[] labels=new String[cues.size()];for(int i=0;i<cues.size();i++){Timeline.Cue c=cues.get(i);labels[i]=c.text()+" · "+precise(c.start())+"–"+precise(c.end())+" s";}
        new AlertDialog.Builder(this).setTitle("¿Qué frase debe cubrir el texto?").setSingleChoiceItems(labels,cues.indexOf(linkedCue),(d,i)->{linkedCue=cues.get(i);refreshMaskLabel();if(mask!=null)invalidatePreview();d.dismiss();}).setNegativeButton("Cancelar",null).show();
    }
    void editCue(int index){
        if(working)return;if(!ready){status.setText("Abrí primero el archivo.");return;}
        final int max=finalDuration();Timeline.Cue old=index<0?null:cues.get(index);
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);form.setPadding(dp(16),dp(8),dp(16),dp(8));
        EditText words=field(form,"Texto de esta frase",old==null?"":old.text(),140,true);
        TextView fromLabel=label("",14,WHITE),toLabel=label("",14,WHITE);SeekBar from=new SeekBar(this),to=new SeekBar(this);
        from.setMax(max);to.setMax(max);from.setProgress(old==null?Math.min(cursor.getProgress(),Math.max(0,max-100)):Math.min(old.start(),max));to.setProgress(old==null?Math.min(max,from.getProgress()+1500):Math.min(old.end(),max));
        form.addView(fromLabel);form.addView(from);form.addView(toLabel);form.addView(to);
        Runnable labels=()->{fromLabel.setText("Aparece: "+precise(from.getProgress())+" s");toLabel.setText("Desaparece: "+precise(to.getProgress())+" s");};
        SeekBar.OnSeekBarChangeListener l=new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar bar,int n,boolean user){labels.run();}public void onStartTrackingTouch(SeekBar bar){}public void onStopTrackingTouch(SeekBar bar){cursor.setProgress(bar.getProgress());seekSource();}};from.setOnSeekBarChangeListener(l);to.setOnSeekBarChangeListener(l);labels.run();
        Spinner color=choices(form,"Color",StickerText.STYLES);color.setSelection(old==null?style.getSelectedItemPosition():old.style());
        Spinner where=choices(form,"Ubicación",new String[]{"Arriba","Centro","Abajo"});where.setSelection(old==null?2:old.position());
        TextView szLabel=label("Tamaño",14,WHITE);form.addView(szLabel);SeekBar sz=new SeekBar(this);sz.setMax(68);sz.setProgress(old==null?size.getProgress():old.size()-28);form.addView(sz);
        ScrollView dialogScroll=new ScrollView(this);dialogScroll.addView(form);
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(index<0?"Nueva frase":"Editar frase").setView(dialogScroll).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",null);
        if(index>=0)builder.setNeutralButton("Eliminar",(d,x)->{Timeline.Cue removed=cues.remove(index);if(removed==linkedCue)linkedCue=null;refreshTimeline();invalidatePreview();});
        AlertDialog dialog=builder.create();dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String text=words.getText().toString().trim();int a=from.getProgress(),z=to.getProgress();if(text.isEmpty()){words.setError("Escribí la frase");return;}if(z-a<Math.min(100,max)){words.setError("El final debe ser posterior al inicio");return;}
            for(int i=0;i<cues.size();i++)if(i!=index&&a<cues.get(i).end()&&z>cues.get(i).start()){words.setError("El intervalo coincide con otra frase");return;}
            if(index<0&&cues.size()>=20){words.setError("Máximo 20 frases");return;}
            Timeline.Cue cue=new Timeline.Cue(a,z,text,color.getSelectedItemPosition(),where.getSelectedItemPosition(),28+sz.getProgress());if(index<0){cues.add(cue);if(cues.size()==1&&mask==null){linkedCue=cue;coverScope.setSelection(2);}}else{if(old==linkedCue)linkedCue=cue;cues.set(index,cue);}cues.sort(Comparator.comparingInt(Timeline.Cue::start));refreshTimeline();invalidatePreview();dialog.dismiss();
        }));dialog.show();
    }
    final class TimelineView extends View{
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);TimelineView(){super(EditorActivity.this);}
        @Override protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();int max=finalDuration();p.setColor(0xff3e4659);c.drawRoundRect(0,0,w,h,dp(6),dp(6),p);p.setColor(PINK);
            for(Timeline.Cue cue:cues){float a=w*cue.start()/max,z=w*Math.min(max,cue.end())/max;if(z>a)c.drawRoundRect(a,dp(5),z,h-dp(5),dp(3),dp(3),p);}
            if(cursor!=null){p.setColor(Color.WHITE);p.setStrokeWidth(dp(2));float x=w*cursor.getProgress()/max;c.drawLine(x,0,x,h,p);}}
    }
    @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(req==401&&res==RESULT_OK&&data!=null&&data.getData()!=null){audioUri=data.getData();soundMode.setSelection(2);soundLabel.setText("Audio elegido · se usa desde el inicio");invalidatePreview();}}
    void stopSound(){if(soundPlayer!=null){soundPlayer.release();soundPlayer=null;}if(soundPreview!=null){soundPreview.delete();soundPreview=null;}}
    void playSound(){if(resultSound==null)return;stopSound();try{soundPreview=File.createTempFile("listen-",".opus",getCacheDir());PackStore.write(soundPreview,resultSound);soundPlayer=new android.media.MediaPlayer();soundPlayer.setDataSource(soundPreview.getAbsolutePath());soundPlayer.setOnPreparedListener(mp->{if(resultDrawable instanceof AnimatedImageDrawable a){a.stop();a.start();}mp.start();});soundPlayer.setOnCompletionListener(mp->stopSound());soundPlayer.prepareAsync();}catch(Exception ex){stopSound();status.setText("No se pudo reproducir el audio");}}
    void generate(){
        if(!ready||working)return;final int scope=coverScope.getSelectedItemPosition(),selected=cues.indexOf(linkedCue);if(mask!=null&&((scope==1&&cues.isEmpty())||(scope==2&&selected<0))){status.setText("Elegí una frase para sincronizar el parche, o Todo el sticker.");return;}for(Timeline.Cue cue:cues)if(cue.end()>finalDuration()){status.setText("Hay frases fuera del tramo. Ajustá sus tiempos.");return;}final int rev=revision;final int offset=total>=200?start.getProgress():0,duration=total>=200?span.getProgress()+200:2500;
        final int sound=soundMode.getSelectedItemPosition();final Uri soundUri=sound==1?uri:audioUri;if(sound==1&&(!isVideo||speed.getSelectedItemPosition()!=1)){status.setText("Para conservar el audio original elegí un video a velocidad normal (1×).");return;}if(sound==2&&soundUri==null){status.setText("Elegí un archivo de audio.");return;}final int soundLength=sound==1?duration:(hasAnimatedSource||imageMotion.getSelectedItemPosition()!=0?finalDuration():9800);
        final ArrayList<Timeline.Cue> dialogue=new ArrayList<>(cues);final Timeline.Mask patch=mask;final boolean remove=green.isChecked();
        final Workshop.Edit edit=new Workshop.Edit(framing.getSelectedItemPosition()==1,1+zoom.getProgress()/100f,cropX.getProgress()/100f,cropY.getProgress()/100f,new float[]{.75f,1f,1.25f,1.5f,2f}[speed.getSelectedItemPosition()],imageMotion.getSelectedItemPosition());
        final StickerText.Options opt=new StickerText.Options(phrase.getText().toString(),style.getSelectedItemPosition(),position.getSelectedItemPosition(),28+size.getProgress());
        working=true;preview.setEnabled(false);save.setEnabled(false);status.setText("Procesando vista previa…");
        if(isVideo&&video.isPlaying()){video.pause();play.setText("Reproducir tramo");}
        worker.execute(()->{try{
            byte[] b=Workshop.convert(this,uri,offset,duration,remove,opt,edit,dialogue,patch,scope,selected);
            byte[] audioBytes=sound==0?null:StickerSound.create(this,soundUri,sound==1?offset:0,soundLength);
            Drawable d=ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(b)));
            runOnUiThread(()->{if(isDestroyed())return;working=false;preview.setEnabled(ready);if(revision!=rev){status.setText("Los ajustes cambiaron. Generá otra vista previa.");return;}
                if(resultDrawable instanceof AnimatedImageDrawable a)a.stop();resultDrawable=d;result=b;resultSound=audioBytes;listenSound.setEnabled(audioBytes!=null);output.setImageDrawable(d);if(d instanceof AnimatedImageDrawable a){a.setRepeatCount(AnimatedImageDrawable.REPEAT_INFINITE);a.start();}status.setText("Vista previa real · "+(b.length/1024)+" KB · 512 × 512"+(audioBytes==null?"":" · Con sonido"));save.setEnabled(true);
            });
        }catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;working=false;preview.setEnabled(ready);status.setText(e.getMessage()==null?"No se pudo convertir":e.getMessage());});}});
    }
    void save(){
        if(result==null||working)return;byte[] b=result;final byte[] audioBytes=resultSound;String n=name.getText().toString().trim();if(n.isEmpty())n=phrase.getText().toString().trim();if(n.isEmpty())n="Sticker";final String label=n;
        working=true;save.setEnabled(false);preview.setEnabled(false);status.setText("Guardando…");
        worker.execute(()->{try{SingleStore.save(this,label,b,audioBytes);runOnUiThread(()->{if(!isDestroyed()){Toast.makeText(this,"Sticker guardado en Mis stickers",Toast.LENGTH_SHORT).show();finish();}});}catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;working=false;preview.setEnabled(ready);save.setEnabled(result!=null);status.setText(e.getMessage());});}});
    }
    @Override protected void onPause(){super.onPause();stopSound();handler.removeCallbacks(stopAtEnd);if(isVideo&&video.isPlaying()){video.pause();play.setText("Reproducir tramo");}if(sourceDrawable instanceof AnimatedImageDrawable a)a.stop();if(resultDrawable instanceof AnimatedImageDrawable a)a.stop();}
    @Override protected void onResume(){super.onResume();if(sourceDrawable instanceof AnimatedImageDrawable a)a.start();if(resultDrawable instanceof AnimatedImageDrawable a)a.start();}
    @Override protected void onDestroy(){stopSound();handler.removeCallbacksAndMessages(null);if(video!=null)video.stopPlayback();if(sourceDrawable instanceof AnimatedImageDrawable a)a.stop();if(resultDrawable instanceof AnimatedImageDrawable a)a.stop();worker.shutdownNow();super.onDestroy();}
    final class Checker extends Drawable{
        final Paint p=new Paint();
        @Override public void draw(Canvas c){Rect r=getBounds();int tile=dp(12);for(int y=r.top;y<r.bottom;y+=tile)for(int x=r.left;x<r.right;x+=tile){p.setColor((((x-r.left)/tile+(y-r.top)/tile)&1)==0?0xff4c3859:0xff34263e);c.drawRect(x,y,Math.min(x+tile,r.right),Math.min(y+tile,r.bottom),p);}}
        @Override public void setAlpha(int a){}@Override public void setColorFilter(ColorFilter cf){}@Override public int getOpacity(){return PixelFormat.OPAQUE;}
    }
}
