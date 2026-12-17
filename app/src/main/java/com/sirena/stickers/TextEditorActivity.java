package com.sirena.stickers;

import android.app.*;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.nio.ByteBuffer;
import org.json.JSONObject;
import java.util.concurrent.*;

public final class TextEditorActivity extends Activity {
    final int BG=Brand.BG,CARD=Brand.CARD,PINK=Brand.PINK,WHITE=Brand.WHITE,MUTED=Brand.MUTED;
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    String draftId;DraftStore.Draft openDraft;AudioWaveform waveform;EditText phrase,name;Spinner palette,position,effect,font,background;SeekBar size,duration;
    CheckBox border,depth,shadow;TextView status,sizeLabel,durationLabel;Button generate,save;ImageView preview;
    Drawable drawable;byte[] result,resultSound;boolean working;int revision; android.net.Uri audioUri; int audioToken,audioEndLimit; AudioActions.Player player; TextView audioStatus,audioStartLabel,audioLengthLabel,audioDelayLabel,audioVolumeLabel; SeekBar audioStart,audioLength,audioDelay,audioVolume; Button listen; ToolSections tools; LinearLayout audioAdjust; final Handler liveHandler=new Handler(Looper.getMainLooper()); Bitmap liveBitmap;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    TextView label(String s,int sp,int color){TextView t=new TextView(this);t.setText(s);Brand.type(t,sp,sp>=19);t.setTextColor(color);return t;}
    GradientDrawable bg(int c){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(14));return g;}
    void space(LinearLayout l,int n){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));}
    Button button(LinearLayout l,String s,View.OnClickListener action){Button b=new Button(this);b.setText(s);Brand.action(b,Brand.VIOLET,WHITE);b.setOnClickListener(action);l.addView(b,new LinearLayout.LayoutParams(-1,dp(50)));space(l,8);return b;}
    LinearLayout panel(LinearLayout root,String title){LinearLayout p=new LinearLayout(this);p.setOrientation(LinearLayout.VERTICAL);p.setPadding(dp(12),dp(12),dp(12),dp(12));p.setBackground(bg(CARD));p.addView(label(title,19,WHITE));space(p,8);root.addView(p,new LinearLayout.LayoutParams(-1,-2));space(root,12);return p;}
    EditText field(LinearLayout l,String hint,int max,boolean multi){EditText e=new EditText(this);Brand.field(e);e.setHint(hint);e.setSingleLine(!multi);e.setMaxLines(multi?4:1);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});l.addView(e,ToolSections.spaced(this,0,9));return e;}
    Spinner choices(LinearLayout l,String title,String[] values){l.addView(label(title,14,MUTED));Spinner s=Brand.spinner(this,values,Brand.textSwatches(values),null);l.addView(s,new LinearLayout.LayoutParams(-1,dp(49)));space(l,6);return s;}
    CheckBox check(LinearLayout l,String s,boolean value){CheckBox b=new CheckBox(this);b.setText(s);Brand.toggle(b);b.setChecked(value);l.addView(b);return b;}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);FontCatalog.init(this);player=new AudioActions.Player(this);
        draftId=getIntent().getStringExtra("draft_id");if(draftId!=null)try{openDraft=DraftStore.get(this,draftId);if(!openDraft.text())throw new java.io.IOException("Proyecto incorrecto");}catch(Exception e){Toast.makeText(this,"No se pudo abrir el borrador",Toast.LENGTH_LONG).show();finish();return;}
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setClipToPadding(true);scroll.setVerticalScrollBarEnabled(true);scroll.setBackgroundColor(android.graphics.Color.TRANSPARENT);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(12),dp(16),dp(24));scroll.addView(root);LinearLayout shell=new LinearLayout(this);shell.setOrientation(LinearLayout.VERTICAL);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(Brand.fixed(this,shell));
        root.addView(Brand.artwork(this,false),new LinearLayout.LayoutParams(-1,-2));space(root,10);root.addView(label("Solo texto",27,WHITE));root.addView(label("Frases, memes y texto animado.",15,MUTED));space(root,12);
        LinearLayout content=panel(root,"Escribí");
        phrase=field(content,"Ej.: No tengo sticker para este momento",140,true);
        name=field(content,"Nombre (opcional)",128,false);
        LinearLayout design=panel(root,"Estilo");
        palette=choices(design,"Color",StickerText.STYLES);palette.setSelection(4);
        font=FontCatalog.selector(this,design);background=choices(design,"Fondo",new String[]{"Transparente","Papel blanco","Papel crema","Negro","Amarillo"});
        button(design,"Estilo meme rápido",v->{palette.setSelection(5);font.setSelection(3);background.setSelection(1);border.setChecked(false);depth.setChecked(false);invalidateResult();});
        position=choices(design,"Ubicación",new String[]{"Arriba","Centro","Abajo"});position.setSelection(1);
        sizeLabel=label("Tamaño: 100%",14,WHITE);design.addView(sizeLabel);size=new SeekBar(this);size.setMax(58);size.setProgress(58);design.addView(size);
        border=check(design,"Borde oscuro",true);depth=check(design,"Relieve 3D",false);shadow=check(design,"Sombra suave",false);
        LinearLayout motion=panel(root,"Animación");effect=choices(motion,"Efecto",TextSticker.EFFECTS);
        durationLabel=label("Duración: 2,0 s",14,WHITE);motion.addView(durationLabel);duration=new SeekBar(this);duration.setMax(20);duration.setProgress(10);motion.addView(duration);
        motion.addView(label("Estático no necesita duración. Los efectos se repiten en bucle.",12,MUTED));
        LinearLayout audio=panel(root,"Sonido");
        audioStatus=label("Sin sonido",13,MUTED);audio.addView(audioStatus);
        button(audio,"+ Agregar / cambiar sonido",v->{if(!working)chooseSoundSource();});
        audioAdjust=new LinearLayout(this);audioAdjust.setOrientation(LinearLayout.VERTICAL);audio.addView(audioAdjust);
        waveform=new AudioWaveform(this);audioAdjust.addView(waveform);space(audioAdjust,8);audioStartLabel=label("",14,WHITE);audioAdjust.addView(audioStartLabel);audioStart=new SeekBar(this);audioStart.setMax(0);audioAdjust.addView(audioStart);
        audioLengthLabel=label("",14,WHITE);audioAdjust.addView(audioLengthLabel);audioLength=new SeekBar(this);audioLength.setMax(98);audioLength.setProgress(98);audioAdjust.addView(audioLength);
        audioDelayLabel=label("",14,WHITE);audioAdjust.addView(audioDelayLabel);audioDelay=new SeekBar(this);audioDelay.setMax(97);audioAdjust.addView(audioDelay);
        audioVolumeLabel=label("",14,WHITE);audioAdjust.addView(audioVolumeLabel);audioVolume=new SeekBar(this);audioVolume.setMax(150);audioVolume.setProgress(100);audioAdjust.addView(audioVolume);
        SeekBar.OnSeekBarChangeListener soundSliders=new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean user){updateAudioLabels();if(user)invalidateResult();}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}};
        for(SeekBar b:new SeekBar[]{audioStart,audioLength,audioDelay,audioVolume})b.setOnSeekBarChangeListener(soundSliders);
        button(audioAdjust,"Escuchar recorte",v->{if(!working)player.sample(worker,audioUri,audioStart.getProgress()*100,selectedLength(),audioVolume.getProgress(),audioStatus::setText);});
        button(audioAdjust,"Guardar recorte en Mis audios",v->{if(!working)AudioActions.save(this,worker,audioUri,audioStart.getProgress()*100,selectedLength(),audioVolume.getProgress(),audioStatus::setText);});
        updateAudioLabels();
        LinearLayout out=panel(root,"Resultado");
        preview=new ImageView(this);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);preview.setBackground(new Checker());out.addView(preview,new LinearLayout.LayoutParams(-1,dp(260)));
        status=label("Generá la vista previa antes de guardar.",13,MUTED);out.addView(status);space(out,8);
        generate=button(out,"Generar vista previa",v->generate());listen=button(out,"Reproducir sticker con sonido",v->{if(resultSound!=null)player.bytes(resultSound,()->{if(drawable instanceof AnimatedImageDrawable a){a.stop();a.start();}},audioStatus::setText);});listen.setEnabled(false);save=button(out,"Guardar sticker",v->save());save.setEnabled(false);
        Button back=button(root,"Volver",v->finish());back.setBackground(bg(Brand.INK));
        if(getIntent().getBooleanExtra("meme",false)){palette.setSelection(5);font.setSelection(3);background.setSelection(1);border.setChecked(false);depth.setChecked(false);}
        if(state!=null){background.setSelection(state.getInt("background",0));phrase.setText(state.getString("phrase",""));name.setText(state.getString("name",""));palette.setSelection(state.getInt("palette"));font.setSelection(state.getInt("font"));position.setSelection(state.getInt("position",1));size.setProgress(state.getInt("size",58));effect.setSelection(state.getInt("effect"));duration.setProgress(state.getInt("duration",10));border.setChecked(state.getBoolean("border",true));depth.setChecked(state.getBoolean("depth",true));shadow.setChecked(state.getBoolean("shadow",false));}
        phrase.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int z){}public void onTextChanged(CharSequence s,int a,int b,int c){invalidateResult();}public void afterTextChanged(Editable e){}});
        AdapterView.OnItemSelectedListener choice=new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int i,long id){updateLabels();invalidateResult();}public void onNothingSelected(AdapterView<?> p){}};
        for(Spinner s:new Spinner[]{palette,font,position,effect,background})s.setOnItemSelectedListener(choice);
        for(CheckBox b:new CheckBox[]{border,depth,shadow})b.setOnCheckedChangeListener((v,c)->invalidateResult());
        SeekBar.OnSeekBarChangeListener slider=new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean user){updateLabels();if(user)invalidateResult();}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}};
        size.setOnSeekBarChangeListener(slider);duration.setOnSeekBarChangeListener(slider);updateLabels();
        root.removeAllViews();ToolSections.header(this,root,"Solo texto",this::finish,this::saveDraft);ToolSections.detach(preview);LinearLayout.LayoutParams liveSize=new LinearLayout.LayoutParams(-1,dp(190));liveSize.bottomMargin=dp(12);root.addView(preview,liveSize);tools=new ToolSections(this,root);tools.add("Texto",content,design);tools.add("Animar",motion);tools.add("Sonido",audio);tools.add("Resultado",out);tools.show("Texto");ToolSections.footer(this,shell,generate,save);Brand.styleSliders(root);if(openDraft!=null)restoreDraft(openDraft);scheduleLive();
    }
    void saveDraft(){
        if(working||phrase==null)return;
        if(phrase.getText().toString().trim().isEmpty()){tools.show("Texto");phrase.setError("Escribí una frase");return;}
        try{
            JSONObject j=new JSONObject();j.put("kind","text");String n=name.getText().toString();j.put("name",n);j.put("phrase",phrase.getText().toString());j.put("title",n.trim().isEmpty()?phrase.getText().toString().trim():n);
            j.put("palette",palette.getSelectedItemPosition());j.put("position",position.getSelectedItemPosition());j.put("font",font.getSelectedItemPosition());j.put("background",background.getSelectedItemPosition());j.put("effect",effect.getSelectedItemPosition());j.put("size",size.getProgress());j.put("duration",duration.getProgress());j.put("border",border.isChecked());j.put("depth",depth.isChecked());j.put("shadow",shadow.isChecked());
            j.put("audioStart",audioStart.getProgress());j.put("audioMin",audioStart.getMin());j.put("audioMax",audioStart.getMax());j.put("audioEnd",audioEndLimit);j.put("audioLength",audioLength.getProgress());j.put("audioDelay",audioDelay.getProgress());j.put("audioVolume",audioVolume.getProgress());j.put("audioLabel",audioStatus.getText().toString());
            final android.net.Uri sound=audioUri;final String id=draftId;working=true;generate.setEnabled(false);save.setEnabled(false);player.stop();
            BrandDialog.Progress progress=new BrandDialog.Progress(this);progress.setMessage("Guardando proyecto editable…");progress.setCancelable(false);progress.show();
            worker.execute(()->{try{DraftStore.Draft d=DraftStore.save(this,id,j,null,false,sound,null);runOnUiThread(()->{if(!isDestroyed()){draftId=d.id();getIntent().putExtra("draft_id",draftId);Toast.makeText(this,"Borrador guardado",Toast.LENGTH_SHORT).show();}});}catch(Exception ex){runOnUiThread(()->{if(!isDestroyed())Toast.makeText(this,"No se pudo guardar: "+ex.getMessage(),Toast.LENGTH_LONG).show();});}finally{runOnUiThread(()->{if(!isDestroyed()){progress.dismiss();working=false;generate.setEnabled(true);save.setEnabled(result!=null);scheduleLive();}});}});
        }catch(Exception e){Toast.makeText(this,"No se pudo preparar el borrador",Toast.LENGTH_LONG).show();}
    }
    void restoreDraft(DraftStore.Draft d){
        try{JSONObject j=d.state();phrase.setText(j.optString("phrase"));name.setText(j.optString("name"));palette.setSelection(j.optInt("palette",4));position.setSelection(j.optInt("position",1));font.setSelection(j.optInt("font"));background.setSelection(j.optInt("background"));effect.setSelection(j.optInt("effect"));size.setProgress(j.optInt("size",58));duration.setProgress(j.optInt("duration",10));border.setChecked(j.optBoolean("border",true));depth.setChecked(j.optBoolean("depth"));shadow.setChecked(j.optBoolean("shadow"));
            audioUri=DraftStore.uri(this,d,"audio");audioEndLimit=j.optInt("audioEnd");audioStart.setMin(0);audioStart.setMax(j.optInt("audioMax"));audioStart.setMin(j.optInt("audioMin"));audioStart.setProgress(j.optInt("audioStart"));audioLength.setProgress(j.optInt("audioLength",98));audioDelay.setProgress(j.optInt("audioDelay"));audioVolume.setProgress(j.optInt("audioVolume",100));audioStatus.setText(j.optString("audioLabel","Sin sonido"));
            updateAudioLabels();updateLabels();invalidateResult();
        }catch(Exception e){Toast.makeText(this,"No se pudo recuperar todo el borrador",Toast.LENGTH_LONG).show();}
    }
    void chooseSoundSource(){
        String[] names={"Buscar en Internet","Archivo del celular","Mis audios","Efectos sonoros","Sin sonido"};
        new BrandDialog(this).setTitle("Elegir sonido").setItems(names,(d,i)->{switch(i){case 0:AudioActions.internet(this);break;case 1:AudioActions.local(this);break;case 2:AudioActions.library(this);break;case 3:chooseEffect();break;default:audioToken++;audioEndLimit=0;audioUri=null;audioStatus.setText("Sin sonido");updateAudioLabels();invalidateResult();}}).setNegativeButton("Cancelar",null).show();
    }
    int selectedLength(){return ClipTiming.audioLength(audioLength.getProgress()==98?9800:Math.max(1,audioLength.getProgress())*100,audioStart.getProgress()*100,audioEndLimit);}
    void updateAudioLabels(){if(audioStart==null||audioVolume==null)return;if(audioAdjust!=null)audioAdjust.setVisibility(audioUri==null?View.GONE:View.VISIBLE);audioStartLabel.setText("Inicio del audio: "+audioStart.getProgress()/10f+" s");audioLengthLabel.setText("Duración: "+(audioLength.getProgress()==98&&audioEndLimit==0?"automática":selectedLength()/1000f+" s"));audioDelayLabel.setText("Retraso: "+audioDelay.getProgress()/10f+" s");audioVolumeLabel.setText("Volumen: "+audioVolume.getProgress()+"%");if(waveform!=null)waveform.clip(audioUri,audioStart.getProgress()*100,selectedLength());}
    void selectAudio(AudioActions.Pick pick){audioEndLimit=0;audioStart.setMin(0);audioUri=pick.uri();updateAudioLabels();audioStatus.setText(pick.label());audioStart.setMax(0);audioStart.setProgress(0);invalidateResult();int token=++audioToken;worker.execute(()->{int len=AudioActions.duration(this,pick.uri());runOnUiThread(()->{if(isDestroyed()||token!=audioToken)return;audioEndLimit=ClipTiming.audioEnd(len,pick.end());int limit=audioEndLimit>0?audioEndLimit:len;audioStart.setMax(Math.max(0,(limit-100)/100));audioStart.setMin(Math.min(audioStart.getMax(),Math.max(0,(pick.start()+99)/100)));audioStart.setProgress(Math.min(audioStart.getMax(),Math.max(0,(audioEndLimit>0?ClipTiming.trailingStart(audioEndLimit,9800):pick.start())/100)));audioLength.setProgress(98);audioStatus.setText(pick.label()+(audioEndLimit>0?" · hasta "+audioEndLimit/1000f+" s":len>0?" · "+len/1000f+" s":""));updateAudioLabels();});});}
    void chooseEffect(){String[] names={"Campanita","Aplauso corto","Golpe cómico","Éxito"};new BrandDialog(this).setTitle("Efectos sonoros").setItems(names,(d,i)->{try{java.io.File file=new java.io.File(getCacheDir(),"text-effect-"+i+".wav");StickerSound.effect(file,i);selectAudio(new AudioActions.Pick(android.net.Uri.fromFile(file),names[i],0));}catch(Exception ex){audioStatus.setText("No se pudo preparar el efecto");}}).setNegativeButton("Cancelar",null).show();}
    @Override protected void onActivityResult(int req,int res,android.content.Intent data){super.onActivityResult(req,res,data);if(res!=RESULT_OK)return;try{AudioActions.Pick pick=AudioActions.result(this,req,data);if(pick!=null)selectAudio(pick);}catch(Exception ex){audioStatus.setText(ex.getMessage());}}
    void updateLabels(){sizeLabel.setText("Tamaño: "+(42+size.getProgress())+"%");durationLabel.setText("Duración: "+String.format(java.util.Locale.forLanguageTag("es-AR"),"%.1f",(10+duration.getProgress())/10f)+" s");duration.setEnabled(effect.getSelectedItemPosition()!=0);}
    void invalidateResult(){revision++;result=null;resultSound=null;if(player!=null)player.stop();if(listen!=null)listen.setEnabled(false);if(save!=null)save.setEnabled(false);if(drawable instanceof AnimatedImageDrawable a)a.stop();drawable=null;if(preview!=null)preview.setImageDrawable(null);scheduleLive();if(status!=null)status.setText("Generá la vista previa para comprobar los cambios.");}
    void scheduleLive(){liveHandler.removeCallbacks(liveRender);liveHandler.postDelayed(liveRender,180);}
    final Runnable liveRender=()->{if(isDestroyed()||working||result!=null||phrase==null||preview==null)return;String value=phrase.getText().toString().trim();if(value.isEmpty()){preview.setImageDrawable(null);if(liveBitmap!=null){liveBitmap.recycle();liveBitmap=null;}return;}final int rev=revision;TextSticker.Options o=new TextSticker.Options(value,palette.getSelectedItemPosition(),position.getSelectedItemPosition(),42+size.getProgress(),0,2000,font.getSelectedItemPosition(),border.isChecked(),depth.isChecked(),shadow.isChecked(),background.getSelectedItemPosition());worker.execute(()->{try{Bitmap b=TextSticker.base(o);runOnUiThread(()->{if(isDestroyed()||working||rev!=revision||result!=null){b.recycle();return;}preview.setImageBitmap(b);if(liveBitmap!=null)liveBitmap.recycle();liveBitmap=b;});}catch(Exception ignored){}});};
    void generate(){
        if(working)return;String text=phrase.getText().toString().trim();if(text.isEmpty()){if(tools!=null)tools.show("Texto");phrase.setError("Escribí una frase");return;}
        if(tools!=null)tools.reveal("Resultado");liveHandler.removeCallbacks(liveRender);final int rev=revision;TextSticker.Options o=new TextSticker.Options(text,palette.getSelectedItemPosition(),position.getSelectedItemPosition(),42+size.getProgress(),effect.getSelectedItemPosition(),1000+duration.getProgress()*100,font.getSelectedItemPosition(),border.isChecked(),depth.isChecked(),shadow.isChecked(),background.getSelectedItemPosition());
        final android.net.Uri source=audioUri;final int start=audioStart.getProgress()*100,length=selectedLength(),delay=audioDelay.getProgress()*100,volume=audioVolume.getProgress();player.stop();
        working=true;generate.setEnabled(false);save.setEnabled(false);status.setText("Generando…");
        worker.execute(()->{try{
            byte[] bytes=TextSticker.create(o);int ms=Workshop.webpDuration(bytes);int window=ms>0?Math.min(9800,ms):9800;byte[] sound=source==null?null:StickerSound.createEdited(this,source,start,Math.min(length,window-delay),delay,volume,1f,Integer.MAX_VALUE);Drawable d=ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(bytes)));
            runOnUiThread(()->{if(isDestroyed())return;working=false;generate.setEnabled(true);if(revision!=rev){status.setText("Los ajustes cambiaron. Volvé a generar.");return;}
                if(drawable instanceof AnimatedImageDrawable a)a.stop();drawable=d;result=bytes;resultSound=sound;listen.setEnabled(sound!=null);preview.setImageDrawable(d);if(liveBitmap!=null){liveBitmap.recycle();liveBitmap=null;}
                if(d instanceof AnimatedImageDrawable a){a.setRepeatCount(AnimatedImageDrawable.REPEAT_INFINITE);a.start();}
                status.setText((d instanceof AnimatedImageDrawable?"Animado":"Estático")+" · "+(bytes.length/1024)+" KB · 512 × 512");save.setEnabled(true);
            });
        }catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;working=false;generate.setEnabled(true);status.setText(e.getMessage()==null?"No se pudo generar":e.getMessage());});}});
    }
    void save(){
        if(working||result==null)return;final byte[] bytes=result;final byte[] audio=resultSound;String n=name.getText().toString().trim();if(n.isEmpty())n=phrase.getText().toString().trim().replace('\n',' ');if(n.length()>128)n=n.substring(0,128);final String label=n;
        working=true;generate.setEnabled(false);save.setEnabled(false);status.setText("Guardando…");
        worker.execute(()->{try{SingleStore.save(this,label,bytes,audio);runOnUiThread(()->{if(!isDestroyed()){Toast.makeText(this,"Sticker guardado en Mis stickers",Toast.LENGTH_SHORT).show();finish();}});}catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;working=false;generate.setEnabled(true);save.setEnabled(result!=null);status.setText(e.getMessage());});}});
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("background",background.getSelectedItemPosition());b.putString("phrase",phrase.getText().toString());b.putString("name",name.getText().toString());b.putInt("palette",palette.getSelectedItemPosition());b.putInt("font",font.getSelectedItemPosition());b.putInt("position",position.getSelectedItemPosition());b.putInt("size",size.getProgress());b.putInt("effect",effect.getSelectedItemPosition());b.putInt("duration",duration.getProgress());b.putBoolean("border",border.isChecked());b.putBoolean("depth",depth.isChecked());b.putBoolean("shadow",shadow.isChecked());}
    @Override protected void onPause(){super.onPause();player.stop();if(drawable instanceof AnimatedImageDrawable a)a.stop();}
    @Override protected void onResume(){super.onResume();if(drawable instanceof AnimatedImageDrawable a)a.start();}
    @Override protected void onDestroy(){if(waveform!=null)waveform.dispose();liveHandler.removeCallbacksAndMessages(null);if(preview!=null)preview.setImageDrawable(null);if(liveBitmap!=null){liveBitmap.recycle();liveBitmap=null;}player.stop();if(drawable instanceof AnimatedImageDrawable a)a.stop();worker.shutdownNow();super.onDestroy();}
    final class Checker extends Drawable{
        final Paint p=new Paint();
        @Override public void draw(Canvas c){Rect r=getBounds();int tile=dp(12);for(int y=r.top;y<r.bottom;y+=tile)for(int x=r.left;x<r.right;x+=tile){p.setColor((((x-r.left)/tile+(y-r.top)/tile)&1)==0?0xff4c3859:0xff34263e);c.drawRect(x,y,Math.min(x+tile,r.right),Math.min(y+tile,r.bottom),p);}}
        @Override public void setAlpha(int a){}@Override public void setColorFilter(ColorFilter c){}@Override public int getOpacity(){return PixelFormat.OPAQUE;}
    }
}
