package com.sirena.stickers;

import android.app.*;
import android.Manifest;
import android.content.pm.PackageManager;
import android.media.MediaRecorder;
import android.net.Uri;
import java.io.File;
import java.util.List;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.util.concurrent.*;

public final class TextEditorActivity extends Activity {
    final int BG=Brand.BG,CARD=Brand.CARD,PINK=Brand.PINK,WHITE=Brand.WHITE,MUTED=Brand.MUTED;
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    String draftId;DraftStore.Draft openDraft;AudioWaveform waveform;VoiceControls voice;EditText phrase,name;Spinner palette,position,effect,font,background;SeekBar size,duration;
    CheckBox border,depth,shadow;TextView status,sizeLabel,durationLabel;Button generate,save;SquarePreview preview;SeekBar borderStrength,depthStrength,shadowStrength;LinearLayout borderAdjust,depthAdjust,shadowAdjust;float centerX=Float.NaN,centerY=Float.NaN,freeZoom=1;int lastPosition=1;Rect liveBox;
    Drawable drawable;byte[] result,resultSound;List<Workshop.Frame> prepared;Button checkFinal;int legacyEffect;TextView effectDescription;MediaRecorder recorder;File recordingTemp,recordedFile;AlertDialog recordingDialog;boolean recording,visible,audioLoading;boolean working;int revision; android.net.Uri audioUri; int audioToken,audioEndLimit,audioTotalMs,audioFromMs=-1,audioLengthMs=-1; AudioActions.Player player; TextView audioStatus,audioStartLabel,audioLengthLabel,audioDelayLabel,audioVolumeLabel; SeekBar audioStart,audioLength,audioDelay,audioVolume; Button listen; ToolSections tools; LinearLayout audioAdjust; final Handler liveHandler=new Handler(Looper.getMainLooper()); Bitmap liveBitmap;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    TextView label(String s,int sp,int color){TextView t=new TextView(this);t.setText(s);Brand.type(t,sp,sp>=19);t.setTextColor(color);return t;}
    GradientDrawable bg(int c){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(14));return g;}
    void space(LinearLayout l,int n){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));}
    Button button(LinearLayout l,String s,View.OnClickListener action){Button b=new Button(this);b.setText(s);Brand.action(b,Brand.VIOLET,WHITE);b.setOnClickListener(action);l.addView(b,new LinearLayout.LayoutParams(-1,dp(50)));space(l,8);return b;}
    LinearLayout panel(LinearLayout root,String title){LinearLayout p=new LinearLayout(this);p.setOrientation(LinearLayout.VERTICAL);p.setPadding(dp(12),dp(12),dp(12),dp(12));p.setBackground(bg(CARD));p.addView(label(title,19,WHITE));space(p,8);root.addView(p,new LinearLayout.LayoutParams(-1,-2));space(root,12);return p;}
    EditText field(LinearLayout l,String hint,int max,boolean multi){EditText e=new EditText(this);Brand.field(e);e.setHint(hint);e.setSingleLine(!multi);e.setMaxLines(multi?4:1);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});l.addView(e,ToolSections.spaced(this,0,9));return e;}
    Spinner choices(LinearLayout l,String title,String[] values){l.addView(label(title,14,MUTED));Spinner s=Brand.spinner(this,values,Brand.textSwatches(values),null);l.addView(s,new LinearLayout.LayoutParams(-1,dp(49)));space(l,6);return s;}
    CheckBox check(LinearLayout l,String s,boolean value){CheckBox b=new CheckBox(this);b.setText(s);Brand.toggle(b);b.setChecked(value);l.addView(b);return b;}
    SeekBar strengthSlider(LinearLayout group,String title){
        group.addView(label(title,13,MUTED));SeekBar bar=new SeekBar(this);bar.setMax(100);bar.setProgress(65);group.addView(bar);return bar;
    }
    LinearLayout strengthGroup(LinearLayout parent){LinearLayout group=new LinearLayout(this);group.setOrientation(LinearLayout.VERTICAL);parent.addView(group);return group;}
    void showStrengths(){borderAdjust.setVisibility(border.isChecked()?View.VISIBLE:View.GONE);depthAdjust.setVisibility(depth.isChecked()?View.VISIBLE:View.GONE);shadowAdjust.setVisibility(shadow.isChecked()?View.VISIBLE:View.GONE);}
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
        border=check(design,"Borde oscuro / contraste",true);borderAdjust=strengthGroup(design);borderStrength=strengthSlider(borderAdjust,"Grosor del borde");
        depth=check(design,"Relieve 3D",false);depthAdjust=strengthGroup(design);depthStrength=strengthSlider(depthAdjust,"Profundidad");
        shadow=check(design,"Sombra suave",false);shadowAdjust=strengthGroup(design);shadowStrength=strengthSlider(shadowAdjust,"Intensidad de la sombra");showStrengths();
        LinearLayout motion=panel(root,"Animación");int oldEffect=state!=null?state.getInt("effect"):openDraft!=null?openDraft.state().optInt("effect"):0;
        legacyEffect=oldEffect>0&&oldEffect<TextSticker.LEGACY.length?oldEffect:0;
        effect=choices(motion,"Efecto",StickerMotion.choices(legacyEffect,TextSticker.LEGACY[legacyEffect]));
        effectDescription=label(StickerMotion.DESCRIPTIONS[0],13,MUTED);motion.addView(effectDescription);space(motion,8);
        durationLabel=label("Duración: 2,0 s",14,WHITE);motion.addView(durationLabel);duration=new SeekBar(this);duration.setMax(88);duration.setProgress(10);motion.addView(duration);
        motion.addView(label("Estático no necesita duración. Los efectos se repiten en bucle.",12,MUTED));
        LinearLayout audio=panel(root,"Sonido");
        audioStatus=label("Sin sonido",13,MUTED);audio.addView(audioStatus);
        button(audio,"+ Agregar / cambiar sonido",v->{if(!working)chooseSoundSource();});
        audioAdjust=new LinearLayout(this);audioAdjust.setOrientation(LinearLayout.VERTICAL);audio.addView(audioAdjust);
        waveform=new AudioWaveform(this);audioAdjust.addView(waveform);space(audioAdjust,8);audioStartLabel=label("",14,WHITE);audioAdjust.addView(audioStartLabel);audioStart=new SeekBar(this);audioStart.setMax(0);audioAdjust.addView(audioStart);
        audioLengthLabel=label("",14,WHITE);audioAdjust.addView(audioLengthLabel);audioLength=new SeekBar(this);audioLength.setMax(98);audioLength.setProgress(98);audioAdjust.addView(audioLength);audioStart.setVisibility(View.GONE);audioLength.setVisibility(View.GONE);audioStartLabel.setVisibility(View.GONE);audioLengthLabel.setVisibility(View.GONE);
        audioDelayLabel=label("",14,WHITE);audioAdjust.addView(audioDelayLabel);audioDelay=new SeekBar(this);audioDelay.setMax(97);audioAdjust.addView(audioDelay);
        audioVolumeLabel=label("",14,WHITE);audioAdjust.addView(audioVolumeLabel);audioVolume=new SeekBar(this);audioVolume.setMax(150);audioVolume.setProgress(100);audioAdjust.addView(audioVolume);
        SeekBar.OnSeekBarChangeListener soundSliders=new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean user){if(user){if(b==audioStart)audioFromMs=-1;if(b==audioLength)audioLengthMs=-1;}updateAudioLabels();if(user)invalidateResult();}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}};
        for(SeekBar b:new SeekBar[]{audioStart,audioLength,audioDelay,audioVolume})b.setOnSeekBarChangeListener(soundSliders);
        voice=new VoiceControls(this,audioAdjust,this::invalidateResult);
        button(audioAdjust,"Escuchar recorte",v->{if(!working)player.sample(worker,audioUri,audioFrom(),voiceLength(),audioVolume.getProgress(),1f,Integer.MAX_VALUE,voice.settings(),audioStatus::setText);});
        button(audioAdjust,"Guardar recorte en Mis audios",v->{if(!working)AudioActions.save(this,worker,audioUri,audioFrom(),voiceLength(),audioVolume.getProgress(),1f,Integer.MAX_VALUE,voice.settings(),audioStatus::setText);});
        updateAudioLabels();
        LinearLayout out=panel(root,"Resultado");
        preview=new SquarePreview();preview.setBackground(new Checker());out.addView(preview,new LinearLayout.LayoutParams(-1,dp(260)));
        status=label("Generá la vista previa antes de guardar.",13,MUTED);out.addView(status);space(out,8);
        generate=button(out,"Generar vista previa",v->generate());listen=button(out,"Reproducir sticker con sonido",v->{if(resultSound!=null)player.bytes(resultSound,()->{if(drawable instanceof Animatable a){a.stop();a.start();}},audioStatus::setText);});listen.setEnabled(false);checkFinal=button(out,"Comprobar resultado final",v->exportPrepared(false));checkFinal.setEnabled(false);save=button(out,"Guardar sticker",v->save());save.setEnabled(false);
        Button back=button(root,"Volver",v->finish());back.setBackground(bg(Brand.INK));
        if(getIntent().getBooleanExtra("meme",false)){palette.setSelection(5);font.setSelection(3);background.setSelection(1);border.setChecked(false);depth.setChecked(false);}
        if(state!=null){background.setSelection(state.getInt("background",0));phrase.setText(state.getString("phrase",""));name.setText(state.getString("name",""));palette.setSelection(state.getInt("palette"));font.setSelection(state.getInt("font"));position.setSelection(state.getInt("position",1));size.setProgress(state.getInt("size",58));effect.setSelection(StickerMotion.selectedIndex(state.getInt("effect")));duration.setProgress(state.getInt("duration",10));border.setChecked(state.getBoolean("border",true));depth.setChecked(state.getBoolean("depth",true));shadow.setChecked(state.getBoolean("shadow",false));centerX=state.getFloat("textCenterX",Float.NaN);centerY=state.getFloat("textCenterY",Float.NaN);freeZoom=TextPlacement.zoom(state.getFloat("textZoom",1));borderStrength.setProgress(state.getInt("borderStrength",65));depthStrength.setProgress(state.getInt("depthStrength",65));shadowStrength.setProgress(state.getInt("shadowStrength",65));}
        phrase.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int z){}public void onTextChanged(CharSequence s,int a,int b,int c){invalidateResult();}public void afterTextChanged(Editable e){}});
        AdapterView.OnItemSelectedListener choice=new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int i,long id){updateLabels();invalidateResult();}public void onNothingSelected(AdapterView<?> p){}};
        for(Spinner s:new Spinner[]{palette,font,effect,background})s.setOnItemSelectedListener(choice);
        lastPosition=position.getSelectedItemPosition();
        position.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int i,long id){if(lastPosition!=i){lastPosition=i;centerX=Float.NaN;centerY=Float.NaN;invalidateLayout();}}public void onNothingSelected(AdapterView<?> p){}});
        for(CheckBox b:new CheckBox[]{border,depth,shadow})b.setOnCheckedChangeListener((v,c)->{showStrengths();invalidateResult();});
        SeekBar.OnSeekBarChangeListener slider=new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean user){updateLabels();if(user)invalidateResult();}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}};
        for(SeekBar b:new SeekBar[]{size,duration,borderStrength,depthStrength,shadowStrength})b.setOnSeekBarChangeListener(slider);updateLabels();showStrengths();
        root.removeAllViews();if(MontageAssets.picking(this)){
            ToolSections.header(this,root,"Editar para el montaje",this::finish);
            save.setText("Usar en montaje");checkFinal.setVisibility(View.GONE);
        }else ToolSections.header(this,root,"Solo texto",this::finish,this::saveDraft);ToolSections.detach(preview);LinearLayout canvasPanel=panel(root,"Lienzo");canvasPanel.addView(label("Área final · 512 × 512",14,Brand.CYAN));space(canvasPanel,6);
        LinearLayout.LayoutParams liveSize=new LinearLayout.LayoutParams(-1,-2);liveSize.gravity=Gravity.CENTER_HORIZONTAL;canvasPanel.addView(preview,liveSize);
        space(canvasPanel,7);canvasPanel.addView(label("Arrastrá el texto y pellizcá para cambiar su tamaño.",12,MUTED));
        button(canvasPanel,"Centrar y restablecer tamaño",v->{if(working)return;lastPosition=1;position.setSelection(1);centerX=Float.NaN;centerY=Float.NaN;freeZoom=1;size.setProgress(58);updateLabels();invalidateResult();});
        tools=new ToolSections(this,root);tools.add("Texto",content,design);tools.add("Animar",motion);tools.add("Sonido",audio);tools.add("Resultado",out);tools.show("Texto");ToolSections.footer(this,shell,generate,save);Brand.styleSliders(root);if(openDraft!=null)restoreDraft(openDraft);scheduleLive();
    }
    void saveDraft(){
        if(working||phrase==null)return;
        if(phrase.getText().toString().trim().isEmpty()){tools.show("Texto");phrase.setError("Escribí una frase");return;}
        try{
            JSONObject j=new JSONObject();j.put("kind","text");String n=name.getText().toString();j.put("name",n);j.put("phrase",phrase.getText().toString());j.put("title",n.trim().isEmpty()?phrase.getText().toString().trim():n);
            j.put("palette",palette.getSelectedItemPosition());j.put("position",position.getSelectedItemPosition());j.put("font",font.getSelectedItemPosition());j.put("background",background.getSelectedItemPosition());j.put("effect",effectId());j.put("size",size.getProgress());j.put("duration",duration.getProgress());j.put("border",border.isChecked());j.put("depth",depth.isChecked());j.put("shadow",shadow.isChecked());
            if(Float.isFinite(centerX))j.put("textCenterX",centerX);if(Float.isFinite(centerY))j.put("textCenterY",centerY);j.put("textZoom",freeZoom);j.put("borderStrength",borderStrength.getProgress());j.put("depthStrength",depthStrength.getProgress());j.put("shadowStrength",shadowStrength.getProgress());
            j.put("audioStart",audioStart.getProgress());j.put("audioMin",audioStart.getMin());j.put("audioMax",audioStart.getMax());j.put("audioEnd",audioEndLimit);j.put("audioTotalMs",audioTotalMs);j.put("audioFromMs",audioFromMs);j.put("audioLengthMs",audioLengthMs);j.put("audioLength",audioLength.getProgress());j.put("audioDelay",audioDelay.getProgress());j.put("audioVolume",audioVolume.getProgress());j.put("voiceKind",voice.settings().kind());j.put("voiceStrength",voice.settings().strength());j.put("audioLabel",audioStatus.getText().toString());
            final android.net.Uri sound=audioUri;final String id=draftId;working=true;generate.setEnabled(false);save.setEnabled(false);player.stop();
            BrandDialog.Progress progress=new BrandDialog.Progress(this);progress.setMessage("Guardando proyecto editable…");progress.setCancelable(false);progress.show();
            worker.execute(()->{try{DraftStore.Draft d=DraftStore.save(this,id,j,null,false,sound,null);runOnUiThread(()->{if(!isDestroyed()){draftId=d.id();getIntent().putExtra("draft_id",draftId);Toast.makeText(this,"Borrador guardado",Toast.LENGTH_SHORT).show();}});}catch(Exception ex){runOnUiThread(()->{if(!isDestroyed())Toast.makeText(this,"No se pudo guardar: "+ex.getMessage(),Toast.LENGTH_LONG).show();});}finally{runOnUiThread(()->{if(!isDestroyed()){progress.dismiss();working=false;generate.setEnabled(true);save.setEnabled(hasPreview());scheduleLive();}});}});
        }catch(Exception e){Toast.makeText(this,"No se pudo preparar el borrador",Toast.LENGTH_LONG).show();}
    }
    void restoreDraft(DraftStore.Draft d){
        try{JSONObject j=d.state();phrase.setText(j.optString("phrase"));name.setText(j.optString("name"));palette.setSelection(j.optInt("palette",4));lastPosition=j.optInt("position",1);position.setSelection(lastPosition);font.setSelection(j.optInt("font"));background.setSelection(j.optInt("background"));effect.setSelection(j.optInt("effect")>0&&j.optInt("effect")<StickerMotion.FIRST&&legacyEffect==0?0:StickerMotion.selectedIndex(j.optInt("effect")));size.setProgress(j.optInt("size",58));duration.setProgress(j.optInt("duration",10));border.setChecked(j.optBoolean("border",true));depth.setChecked(j.optBoolean("depth"));shadow.setChecked(j.optBoolean("shadow"));centerX=(float)j.optDouble("textCenterX",Double.NaN);centerY=(float)j.optDouble("textCenterY",Double.NaN);freeZoom=TextPlacement.zoom((float)j.optDouble("textZoom",1));borderStrength.setProgress(j.optInt("borderStrength",65));depthStrength.setProgress(j.optInt("depthStrength",65));shadowStrength.setProgress(j.optInt("shadowStrength",65));showStrengths();
            audioUri=DraftStore.uri(this,d,"audio");audioEndLimit=j.optInt("audioEnd");audioTotalMs=j.optInt("audioTotalMs",Math.max(0,(j.optInt("audioMax")+1)*100));audioFromMs=j.optInt("audioFromMs",-1);audioLengthMs=j.optInt("audioLengthMs",-1);audioStart.setMin(0);audioStart.setMax(j.optInt("audioMax"));audioStart.setMin(j.optInt("audioMin"));audioStart.setProgress(j.optInt("audioStart"));audioLength.setProgress(j.optInt("audioLength",98));audioDelay.setProgress(j.optInt("audioDelay"));audioVolume.setProgress(j.optInt("audioVolume",100));voice.restore(j.optInt("voiceKind"),j.optInt("voiceStrength",100));audioStatus.setText(j.optString("audioLabel","Sin sonido"));
            updateAudioLabels();updateLabels();invalidateResult();
        }catch(Exception e){Toast.makeText(this,"No se pudo recuperar todo el borrador",Toast.LENGTH_LONG).show();}
    }
    void chooseSoundSource(){
        String[] names={"Grabar voz","Buscar en Internet","Archivo del celular","Mis audios","Efectos sonoros","Sin sonido"};
        new BrandDialog(this).setTitle("Elegir sonido").setItems(names,(d,i)->{switch(i){case 0:requestRecording();break;case 1:AudioActions.internet(this);break;case 2:AudioActions.local(this);break;case 3:AudioActions.library(this);break;case 4:chooseEffect();break;default:audioToken++;audioLoading=false;audioEndLimit=0;audioUri=null;audioStatus.setText("Sin sonido");updateAudioLabels();invalidateResult();}}).setNegativeButton("Cancelar",null).show();
    }
    void requestRecording(){
        if(working||recording)return;
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},414);return;}
        startRecording();
    }
    @Override public void onRequestPermissionsResult(int req,String[] permissions,int[] results){
        super.onRequestPermissionsResult(req,permissions,results);
        if(req==414){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)startRecording();else audioStatus.setText("Permití el micrófono para grabar tu voz");}
    }
    @android.annotation.SuppressLint("MissingPermission")
    void startRecording(){
        if(working||recording||isDestroyed()||checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)return;
        player.stop();if(drawable instanceof Animatable a)a.stop();
        try{
            recordingTemp=File.createTempFile("text-voice-",".m4a",getCacheDir());
            recorder=new MediaRecorder();recorder.setAudioSource(MediaRecorder.AudioSource.MIC);recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);recorder.setAudioChannels(1);recorder.setAudioSamplingRate(48000);recorder.setAudioEncodingBitRate(64000);recorder.setOutputFile(recordingTemp.getAbsolutePath());recorder.prepare();recorder.start();recording=true;
            recordingDialog=new BrandDialog(this).setTitle("Grabando tu voz…").setMessage("Hasta 9 segundos. Tocá Terminar cuando quieras.").setPositiveButton("Terminar",(d,w)->finishRecording(true)).setNegativeButton("Cancelar",(d,w)->finishRecording(false)).setCancelable(false).create();recordingDialog.show();BrandDialog.skin(recordingDialog);liveHandler.postDelayed(recordLimit,9000);
        }catch(Exception ex){finishRecording(false);audioStatus.setText("No se pudo iniciar el micrófono");}
    }
    final Runnable recordLimit=()->finishRecording(true);
    void finishRecording(boolean keep){
        liveHandler.removeCallbacks(recordLimit);boolean ok=false;
        if(recorder!=null){try{if(recording){recorder.stop();ok=true;}}catch(Exception ignored){}try{recorder.release();}catch(Exception ignored){}recorder=null;}
        recording=false;if(recordingDialog!=null){recordingDialog.dismiss();recordingDialog=null;}
        File temp=recordingTemp;recordingTemp=null;if(temp==null)return;
        if(keep&&ok&&temp.length()>0){
            if(recordedFile!=null)recordedFile.delete();recordedFile=temp;
            selectAudio(new AudioActions.Pick(Uri.fromFile(temp),"Mi grabación",0));
        }else{temp.delete();if(keep)audioStatus.setText("Grabación demasiado corta. Probá nuevamente.");if(visible&&drawable instanceof Animatable a)a.start();}
    }
    int voiceWindow(){return effectId()==0?9800:Math.min(9800,1000+duration.getProgress()*100);}
    int voiceLength(){return Math.max(0,Math.min(selectedLength(),voiceWindow()-audioDelay.getProgress()*100));}
    int audioEnd(){return audioEndLimit>0?audioEndLimit:audioTotalMs;}
    int audioFrom(){int start=audioFromMs>=0?audioFromMs:audioStart.getProgress()*100;return audioEnd()>0?Math.max(audioStart.getMin()*100,Math.min(start,Math.max(0,audioEnd()-100))):start;}
    int selectedLength(){int len=audioLengthMs>=0?audioLengthMs:audioLength.getProgress()==98?9800:Math.max(1,audioLength.getProgress())*100;return ClipTiming.audioLength(len,audioFrom(),audioEnd());}
    void updateAudioLabels(){
        if(audioStart==null||audioVolume==null)return;if(audioAdjust!=null)audioAdjust.setVisibility(audioUri==null?View.GONE:View.VISIBLE);
        boolean known=audioUri!=null&&!audioLoading&&audioEnd()>audioStart.getMin()*100,fallback=audioUri!=null&&!audioLoading&&!known;
        for(View v:new View[]{audioStart,audioLength,audioStartLabel,audioLengthLabel})v.setVisibility(fallback?View.VISIBLE:View.GONE);
        audioStartLabel.setText("Inicio del audio: "+audioFrom()/1000f+" s");audioLengthLabel.setText("Duración: "+selectedLength()/1000f+" s");
        audioDelayLabel.setText("Retraso: "+audioDelay.getProgress()/10f+" s");audioVolumeLabel.setText("Volumen: "+audioVolume.getProgress()+"%");
        if(waveform!=null)waveform.range(known?audioUri:null,audioStart.getMin()*100,audioEnd(),audioFrom(),audioFrom()+voiceLength(),100,Math.max(0,voiceWindow()-audioDelay.getProgress()*100),true,r->{if(!working&&!recording&&!audioLoading){audioFromMs=r.start();audioLengthMs=r.length();updateAudioLabels();invalidateResult();}else updateAudioLabels();});
    }
    void selectAudio(AudioActions.Pick pick){audioLoading=true;audioTotalMs=0;audioFromMs=-1;audioLengthMs=-1;audioEndLimit=0;audioStart.setMin(0);audioUri=pick.uri();updateAudioLabels();audioStatus.setText(pick.label());audioStart.setMax(0);audioStart.setProgress(0);invalidateResult();int token=++audioToken;worker.execute(()->{int len=AudioActions.duration(this,pick.uri());runOnUiThread(()->{if(isDestroyed()||token!=audioToken)return;audioLoading=false;audioTotalMs=len;audioEndLimit=ClipTiming.audioEnd(len,pick.end());int limit=audioEndLimit>0?audioEndLimit:len;audioStart.setMax(Math.max(0,(limit-100)/100));audioStart.setMin(Math.min(audioStart.getMax(),Math.max(0,(pick.start()+99)/100)));audioStart.setProgress(Math.min(audioStart.getMax(),Math.max(0,(audioEndLimit>0?ClipTiming.trailingStart(audioEndLimit,9800):pick.start())/100)));audioLength.setProgress(98);audioFromMs=audioStart.getProgress()*100;audioLengthMs=-1;if("Mi grabación".equals(pick.label())&&effectId()!=0&&len>1000+duration.getProgress()*100){duration.setProgress(Math.min(88,Math.max(0,(len+99)/100-10)));updateLabels();invalidateResult();}audioStatus.setText(pick.label()+(audioEndLimit>0?" · hasta "+audioEndLimit/1000f+" s":len>0?" · "+len/1000f+" s":""));updateAudioLabels();});});}
    void chooseEffect(){String[] names={"Campanita","Aplauso corto","Golpe cómico","Éxito"};new BrandDialog(this).setTitle("Efectos sonoros").setItems(names,(d,i)->{try{java.io.File file=new java.io.File(getCacheDir(),"text-effect-"+i+".wav");StickerSound.effect(file,i);selectAudio(new AudioActions.Pick(android.net.Uri.fromFile(file),names[i],0));}catch(Exception ex){audioStatus.setText("No se pudo preparar el efecto");}}).setNegativeButton("Cancelar",null).show();}
    @Override protected void onActivityResult(int req,int res,android.content.Intent data){super.onActivityResult(req,res,data);if(res!=RESULT_OK)return;try{AudioActions.Pick pick=AudioActions.result(this,req,data);if(pick!=null)selectAudio(pick);}catch(Exception ex){audioStatus.setText(ex.getMessage());}}
    int effectId(){return StickerMotion.selectedId(effect.getSelectedItemPosition(),legacyEffect);}
    boolean hasPreview(){return result!=null||prepared!=null;}
    void updateLabels(){sizeLabel.setText("Tamaño: "+(42+size.getProgress())+"%");durationLabel.setText("Duración: "+String.format(java.util.Locale.forLanguageTag("es-AR"),"%.1f",(10+duration.getProgress())/10f)+" s");duration.setEnabled(effectId()!=0);
        int selected=effect.getSelectedItemPosition();if(effectDescription!=null)effectDescription.setText(selected>=0&&selected<StickerMotion.DESCRIPTIONS.length?StickerMotion.DESCRIPTIONS[selected]:"Efecto conservado del borrador anterior.");
        if(audioDelay!=null){audioDelay.setMax(effectId()==0?97:Math.max(0,9+duration.getProgress()));updateAudioLabels();}
    }
    TextSticker.Options options(){return new TextSticker.Options(phrase.getText().toString().trim(),palette.getSelectedItemPosition(),position.getSelectedItemPosition(),42+size.getProgress(),effectId(),1000+duration.getProgress()*100,font.getSelectedItemPosition(),border.isChecked(),depth.isChecked(),shadow.isChecked(),background.getSelectedItemPosition(),centerX,centerY,freeZoom,borderStrength.getProgress(),depthStrength.getProgress(),shadowStrength.getProgress());}
    void invalidateResult(){invalidateLayout();}
    void invalidateLayout(){
        revision++;result=null;prepared=null;resultSound=null;if(checkFinal!=null)checkFinal.setEnabled(false);if(player!=null)player.stop();if(listen!=null)listen.setEnabled(false);if(save!=null)save.setEnabled(false);if(drawable instanceof Animatable a)a.stop();drawable=null;if(preview!=null){preview.setImageDrawable(null);preview.invalidate();}if(status!=null)status.setText("Generá la vista previa para comprobar los cambios.");
        // An empty canvas or a pending artwork render must also be refreshed.
        scheduleLive();
    }
    void setLiveArtwork(Bitmap b,Rect box){if(liveBitmap!=null&&liveBitmap!=b)liveBitmap.recycle();liveBitmap=b;liveBox=box;preview.invalidate();}
    void scheduleLive(){liveHandler.removeCallbacks(liveRender);liveHandler.postDelayed(liveRender,120);}
    final Runnable liveRender=()->{
        if(isDestroyed()||working||hasPreview()||phrase==null||preview==null)return;
        if(phrase.getText().toString().trim().isEmpty()){setLiveArtwork(null,null);return;}
        final int rev=revision;TextSticker.Options o=options();
        worker.execute(()->{try{Bitmap b=TextSticker.base(o);Rect box=TextSticker.bounds(b);
            runOnUiThread(()->{if(isDestroyed()||working||rev!=revision||hasPreview()){b.recycle();return;}setLiveArtwork(b,box);});
        }catch(Exception|OutOfMemoryError ignored){runOnUiThread(()->{if(!isDestroyed()&&rev==revision&&!hasPreview())setLiveArtwork(null,null);});}});
    };
    void generate(){
        if(working||recording)return;if(audioLoading){status.setText("Esperá a que termine de abrirse el sonido.");return;}String text=phrase.getText().toString().trim();if(text.isEmpty()){if(tools!=null)tools.show("Texto");phrase.setError("Escribí una frase");return;}
        if(tools!=null)tools.reveal("Resultado");if(hasPreview())return;liveHandler.removeCallbacks(liveRender);final int rev=revision;
        TextSticker.Options o=options();
        final VoiceEffect.Settings voiceSettings=voice.settings();final android.net.Uri source=audioUri;final int start=audioFrom(),length=selectedLength(),delay=audioDelay.getProgress()*100,volume=audioVolume.getProgress();player.stop();
        working=true;generate.setEnabled(false);save.setEnabled(false);checkFinal.setEnabled(false);status.setText("Preparando vista rápida…");long began=SystemClock.elapsedRealtime();
        worker.execute(()->{Bitmap artwork=null;try{
            artwork=TextSticker.base(o);Rect box=TextSticker.bounds(artwork);List<Workshop.Frame> frames=TextSticker.render(o,artwork);int window=frames.size()>1?Math.min(9800,Workshop.duration(frames)):9800;
            byte[] sound=source==null?null:StickerSound.createEdited(this,source,start,Math.min(length,window-delay),delay,volume,1f,Integer.MAX_VALUE,voiceSettings);
            FramePreview d=new FramePreview(frames);String elapsed=PerfTime.seconds(began);Bitmap live=artwork;artwork=null;
            runOnUiThread(()->{if(isDestroyed()){live.recycle();return;}working=false;generate.setEnabled(true);if(revision!=rev){live.recycle();status.setText("Los ajustes cambiaron. Volvé a generar.");scheduleLive();return;}
                setLiveArtwork(live,box);if(drawable instanceof Animatable a)a.stop();drawable=d;prepared=frames;result=null;resultSound=sound;listen.setEnabled(sound!=null);preview.setImageDrawable(d);
                if(visible)d.start();status.setText("Vista rápida · "+elapsed+" · 512 × 512"+(sound!=null?" · Con sonido":"")+"\nLa compresión se realiza al guardar.");save.setEnabled(true);checkFinal.setEnabled(true);
            });
        }catch(Exception|OutOfMemoryError e){failed(rev,e);}finally{if(artwork!=null)artwork.recycle();}});
    }
    void failed(int rev,Throwable e){runOnUiThread(()->{if(isDestroyed())return;working=false;generate.setEnabled(true);save.setEnabled(hasPreview());checkFinal.setEnabled(prepared!=null);scheduleLive();if(revision==rev)status.setText(e instanceof OutOfMemoryError?"Falta memoria. Probá una animación más corta.":e.getMessage()==null?"No se pudo generar":e.getMessage());});}
    void save(){exportPrepared(true);}
    void exportPrepared(boolean store){
        if(working||recording||!hasPreview())return;final byte[] existing=result,audio=resultSound;final List<Workshop.Frame> frames=prepared;
        String n=name.getText().toString().trim();if(n.isEmpty())n=phrase.getText().toString().trim().replace('\n',' ');if(n.length()>128)n=n.substring(0,128);final String label=n;
        final int rev=revision;long began=SystemClock.elapsedRealtime();
        working=true;generate.setEnabled(false);save.setEnabled(false);checkFinal.setEnabled(false);player.stop();status.setText(MontageAssets.picking(this)?"Preparando clip…":existing==null?"Comprimiendo sticker para WhatsApp…":"Guardando…");
        worker.execute(()->{try{
            if(store&&MontageAssets.picking(this)){MontageAssets.deliver(this,label,existing,frames,audio);return;}
            Workshop.MotionEncoding encoded=existing!=null?new Workshop.MotionEncoding(existing,Workshop.SIZE):Workshop.encodeMotion(frames,stage->runOnUiThread(()->{if(!isDestroyed()&&working&&revision==rev)status.setText(stage);}));byte[] bytes=encoded.bytes();
            if(store){SingleStore.save(this,label,bytes,audio);runOnUiThread(()->{if(!isDestroyed()){Toast.makeText(this,"Sticker guardado · "+PerfTime.seconds(began),Toast.LENGTH_SHORT).show();finish();}});}
            else{
                FramePreview d=Workshop.finalMotionPreview(bytes);String elapsed=PerfTime.seconds(began);
                runOnUiThread(()->{if(isDestroyed())return;working=false;generate.setEnabled(true);if(revision!=rev){status.setText("Los ajustes cambiaron. Volvé a generar.");return;}
                    if(drawable instanceof Animatable a)a.stop();drawable=d;result=bytes;prepared=null;preview.setImageDrawable(d);
                    if(visible)d.start();
                    status.setText("Resultado final · "+(bytes.length/1024)+" KB · "+elapsed+" · 512 × 512"+(encoded.detail()<Workshop.SIZE?" · Detalle optimizado":"")+(frames!=null&&frames.size()>1?" · "+encoded.frames()+"/"+frames.size()+" cuadros":"")+(frames!=null&&encoded.frames()<frames.size()?" · Duración intacta":"")+(d.displayDetail()<Workshop.SIZE?" · Vista reducida por memoria":"")+(audio!=null?" · Con sonido":""));save.setEnabled(true);
                });
            }
        }catch(Exception|OutOfMemoryError e){failed(rev,e);}});
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("background",background.getSelectedItemPosition());b.putString("phrase",phrase.getText().toString());b.putString("name",name.getText().toString());b.putInt("palette",palette.getSelectedItemPosition());b.putInt("font",font.getSelectedItemPosition());b.putInt("position",position.getSelectedItemPosition());b.putInt("size",size.getProgress());b.putInt("effect",effectId());b.putInt("duration",duration.getProgress());b.putBoolean("border",border.isChecked());b.putBoolean("depth",depth.isChecked());b.putBoolean("shadow",shadow.isChecked());b.putFloat("textCenterX",centerX);b.putFloat("textCenterY",centerY);b.putFloat("textZoom",freeZoom);b.putInt("borderStrength",borderStrength.getProgress());b.putInt("depthStrength",depthStrength.getProgress());b.putInt("shadowStrength",shadowStrength.getProgress());}
    @Override protected void onPause(){super.onPause();visible=false;finishRecording(false);player.stop();if(drawable instanceof Animatable a)a.stop();}
    @Override protected void onResume(){super.onResume();visible=true;if(drawable instanceof Animatable a)a.start();}
    @Override protected void onDestroy(){finishRecording(false);if(recordedFile!=null)recordedFile.delete();prepared=null;if(waveform!=null)waveform.dispose();liveHandler.removeCallbacksAndMessages(null);if(preview!=null)preview.setImageDrawable(null);if(liveBitmap!=null){liveBitmap.recycle();liveBitmap=null;}player.stop();if(drawable instanceof Animatable a)a.stop();worker.shutdownNow();super.onDestroy();}
    final class SquarePreview extends View{
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        Drawable image;
        float lastX,lastY,lastSpan,oldX,oldY,oldZoom;
        boolean tracking,changed;
        SquarePreview(){super(TextEditorActivity.this);setContentDescription("Lienzo del sticker de 512 por 512; arrastrá y pellizcá para editar");setFocusable(true);setClickable(true);}
        @Override protected void onMeasure(int w,int h){int side=Math.min(MeasureSpec.getSize(w),dp(330));setMeasuredDimension(side,side);}
        void setImageDrawable(Drawable next){
            if(image==next)return;
            if(image!=null){unscheduleDrawable(image);image.setCallback(null);}
            image=next;
            if(image!=null){image.setCallback(this);image.setBounds(0,0,getWidth(),getHeight());}
            invalidate();
        }
        @Override protected boolean verifyDrawable(Drawable who){return who==image||super.verifyDrawable(who);}
        @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){super.onSizeChanged(w,h,oldW,oldH);if(image!=null)image.setBounds(0,0,w,h);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            if(hasPreview()&&image!=null)image.draw(c);
            else if(liveBitmap!=null&&liveBox!=null&&!liveBox.isEmpty()&&phrase!=null&&!phrase.getText().toString().trim().isEmpty()){
                c.save();c.scale(getWidth()/512f,getHeight()/512f);paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);c.drawBitmap(liveBitmap,liveBox,TextSticker.placement(options(),liveBox),paint);c.restore();
            }
            paint.setStyle(Paint.Style.STROKE);paint.setColor(Brand.CYAN);paint.setStrokeWidth(dp(2));float inset=dp(1);c.drawRect(inset,inset,getWidth()-inset,getHeight()-inset,paint);paint.setStyle(Paint.Style.FILL);
        }
        float span(MotionEvent e){return (float)Math.hypot(e.getX(1)-e.getX(0),e.getY(1)-e.getY(0));}
        void shift(float dx,float dy,float factor){
            if(liveBox==null||liveBox.isEmpty())return;
            TextSticker.Options o=options();RectF at=TextSticker.placement(o,liveBox);
            if(!changed){changed=true;invalidateLayout();}
            centerX=at.centerX()/512+dx;centerY=at.centerY()/512+dy;
            float max=TextPlacement.maximumZoom(liveBox.width(),liveBox.height(),o.effect());
            freeZoom=TextPlacement.clamp(Math.min(freeZoom,max)*factor,TextPlacement.MIN_ZOOM,max);
            RectF placed=TextSticker.placement(options(),liveBox);centerX=placed.centerX()/512;centerY=placed.centerY()/512;
            invalidate();
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(working||recording||liveBitmap==null||liveBox==null||getWidth()==0||phrase.getText().toString().trim().isEmpty())return false;
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    tracking=true;changed=false;oldX=centerX;oldY=centerY;oldZoom=freeZoom;lastX=e.getX();lastY=e.getY();lastSpan=0;getParent().requestDisallowInterceptTouchEvent(true);return true;
                case MotionEvent.ACTION_POINTER_DOWN:
                    if(e.getPointerCount()>=2){lastSpan=span(e);lastX=(e.getX(0)+e.getX(1))/2;lastY=(e.getY(0)+e.getY(1))/2;}return true;
                case MotionEvent.ACTION_MOVE:
                    if(!tracking)return true;
                    if(e.getPointerCount()>=2){float d=span(e),x=(e.getX(0)+e.getX(1))/2,y=(e.getY(0)+e.getY(1))/2;if(lastSpan>2&&d>2)shift((x-lastX)/getWidth(),(y-lastY)/getHeight(),d/lastSpan);lastSpan=d;lastX=x;lastY=y;}
                    else{float x=e.getX(),y=e.getY();if(lastSpan==0&&(Math.abs(x-lastX)+Math.abs(y-lastY)>.5f))shift((x-lastX)/getWidth(),(y-lastY)/getHeight(),1);lastSpan=0;lastX=x;lastY=y;}return true;
                case MotionEvent.ACTION_POINTER_UP:lastSpan=-1;return true;
                case MotionEvent.ACTION_CANCEL:
                    if(changed){centerX=oldX;centerY=oldY;freeZoom=oldZoom;invalidate();}tracking=false;getParent().requestDisallowInterceptTouchEvent(false);return true;
                case MotionEvent.ACTION_UP:
                    tracking=false;getParent().requestDisallowInterceptTouchEvent(false);performClick();return true;
                default:return true;
            }
        }
        @Override public boolean performClick(){super.performClick();return true;}
    }
    final class Checker extends Drawable{
        final Paint p=new Paint();
        @Override public void draw(Canvas c){Rect r=getBounds();int tile=dp(12);for(int y=r.top;y<r.bottom;y+=tile)for(int x=r.left;x<r.right;x+=tile){p.setColor((((x-r.left)/tile+(y-r.top)/tile)&1)==0?0xff4c3859:0xff34263e);c.drawRect(x,y,Math.min(x+tile,r.right),Math.min(y+tile,r.bottom),p);}}
        @Override public void setAlpha(int a){}@Override public void setColorFilter(ColorFilter c){}@Override public int getOpacity(){return PixelFormat.OPAQUE;}
    }
}
