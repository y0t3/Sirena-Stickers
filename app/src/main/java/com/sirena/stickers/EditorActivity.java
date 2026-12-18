package com.sirena.stickers;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.MediaMetadataRetriever;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.Manifest;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import org.json.*;
import java.util.*;
import java.util.concurrent.*;

public final class EditorActivity extends Activity {
    final int BG=Brand.BG,CARD=Brand.CARD,PINK=Brand.PINK,WHITE=Brand.WHITE,MUTED=Brand.MUTED;
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    final Handler handler=new Handler(Looper.getMainLooper());
    String draftId;DraftStore.Draft pendingDraft;int draftPosition=-1;LayerPanel layerPanel;Button backStep,forwardStep,resetCanvas;
    Uri uri; VideoView video; ImageView sourceImage,output; Button play,playFull,preview,save; SeekBar originalSeek; boolean fullPlayback,originalDragging; int playFrom,playUntil,lastSourcePosition; long playStartedAt,sourceTickAt,sourcePlayingMs,sourceLastReportAt; int sourceLastReport; boolean sourceBuffering;
    SeekBar start,span,size,zoom,cropX,cropY; TextView startLabel,spanLabel,sizeLabel,status,sourceLabel; EditText name,phrase;
    CheckBox green; Spinner style,font,position,framing,imageMotion;int speedIndex=1;TemporalControls temporalControls;int visualOutputOverride=-1;Button[] speedChips;Button imageMode,textMode;AudioWaveform waveform;VoiceControls voice; LinearLayout trim,stillControls,movingControls,dialoguePanel,fixedTextPanel; Button fullPhrase;int previousTextDuration; ToolSections tools;
    boolean isVideo=false,ready=false,changing=false,working=false; int total=0,revision=0,rangeStart=0; RangeTimeline rangeTimeline; LinearLayout fineControls;
    final FrameCache renderCache=new FrameCache(); List<Workshop.Frame> prepared; Button checkFinal;
    byte[] result,resultSound; Drawable sourceDrawable,resultDrawable; Spinner soundMode; Button listenSound; TextView soundLabel; Uri audioUri,montageAudio; boolean montage; AudioActions.Player clipPlayer; android.media.MediaPlayer soundPlayer; File soundPreview;
    final ArrayList<Timeline.Cue> cues=new ArrayList<>();Timeline.Mask mask;LinearLayout cueList;TextView captionInfo;java.util.concurrent.atomic.AtomicBoolean captionStop;SeekBar cursor;TextView cursorLabel,activeLabel,maskLabel;Spinner coverStyle,coverScope;Button chooseMaskCue,rectangleButton,removeRectangle;LinearLayout rectangleControls,rectangleTiming;Timeline.Cue linkedCue;TimelineView timeline;boolean hasAnimatedSource;int seekRevision;
    MediaPlayer sourcePlayer;boolean sourceSeeking,sourcePlayRequested,sourcePlaybackActive,sourcePreparing,sourceRetried;int pendingSeek=-1,trimSeek=-1;TextView sourcePosition;boolean editorVisible;
    SeekBar audioStart,audioLength,audioDelay,audioVolume;TextView audioStartLabel,audioLengthLabel,audioDelayLabel,audioVolumeLabel,temporalSoundInfo;Button audioSample,audioSave;LinearLayout audioControls;File recordedFile;MediaRecorder recorder;File recordingTemp;AlertDialog recordingDialog;boolean recording;int audioInfoToken,audioEndLimit,audioTotalMs,audioFromMs=-1,audioLengthMs=-1,originalOffsetMs,originalLengthMs=-1;boolean audioLoading;
    VisualCanvas visual;Bitmap visualFrame,cutout;float visualZoom=1,visualX=.5f,visualY=.5f,textX=.5f,textY=Float.NaN;float[] contour;int visualMode=0,visualTime=0,requestedVisual=-1;boolean frameBusy,cutting;long lastFrameAt;TextView visualInfo;Button photoCut,photoSmart,photoRestore;final ExecutorService frames=Executors.newSingleThreadExecutor();final ArrayDeque<VisualState> undoVisual=new ArrayDeque<>(),redoVisual=new ArrayDeque<>();
    MotionCutout.Mode motionCut=MotionCutout.Mode.NONE;TextView backgroundInfo;int legacyMotion;TextView motionDescription;
    record VisualState(float zoom,float x,float y,float tx,float ty,int textSize,float[] contour,Bitmap photo,MotionCutout.Mode motionCut,ArrayList<Timeline.Cue> cues,int linked,Timeline.Mask mask,int scope){}
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    TextView label(String s,int sz,int color){TextView t=new TextView(this);t.setText(s);Brand.type(t,sz,sz>=19);t.setTextColor(color);return t;}
    GradientDrawable rounded(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(12));return d;}
    Button btn(String s,View.OnClickListener cb){Button b=new Button(this);b.setText(s);Brand.action(b,Brand.VIOLET,WHITE);b.setOnClickListener(cb);return b;}
    void space(LinearLayout l,int n){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));}
    void button(LinearLayout l,Button b){l.addView(b,new LinearLayout.LayoutParams(-1,dp(48)));space(l,8);}
    LinearLayout panel(LinearLayout parent,String title){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(12),dp(12),dp(12),dp(12));l.setBackground(rounded(CARD));l.addView(label(title,19,WHITE));space(l,8);parent.addView(l,new LinearLayout.LayoutParams(-1,-2));space(parent,12);return l;}
    EditText field(LinearLayout l,String hint,String value,int max,boolean multi){
        EditText e=new EditText(this);Brand.field(e);e.setHint(hint);e.setText(value);e.setSingleLine(!multi);e.setMaxLines(multi?3:1);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});l.addView(e,ToolSections.spaced(this,0,9));return e;
    }
    Spinner choices(LinearLayout l,String title,String[] items){l.addView(label(title,13,MUTED));Spinner s=Brand.spinner(this,items,Brand.textSwatches(items),null);l.addView(s,new LinearLayout.LayoutParams(-1,dp(49)));space(l,6);return s;}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);FontCatalog.init(this);clipPlayer=new AudioActions.Player(this);uri=getIntent().getData();try{
            draftId=getIntent().getStringExtra("draft_id");montage=getIntent().getBooleanExtra("montage",false);
            if(montage&&draftId==null){
                String name=getIntent().getStringExtra("montage_file");
                if(name==null||!name.matches("montage-[a-zA-Z0-9-]+\\.webp"))throw new IOException("Montaje inválido");
                File file=new File(getCacheDir(),name);if(!file.isFile())throw new IOException("Falta el montaje");
                uri=Uri.fromFile(file);
            }
            if(montage&&draftId==null&&getIntent().hasExtra("montage_audio")){
                String asset=getIntent().getStringExtra("montage_audio");
                if(asset==null||!asset.matches("montage-[a-zA-Z0-9-]+\\.wav"))throw new IOException("Sonido de montaje inválido");
                File file=new File(getCacheDir(),asset);if(!file.isFile())throw new IOException("Falta el sonido del montaje");montageAudio=Uri.fromFile(file);
            }
            if(draftId!=null){pendingDraft=DraftStore.get(this,draftId);if(pendingDraft.text())throw new IOException("Proyecto incorrecto");uri=DraftStore.uri(this,pendingDraft,"source");montage=pendingDraft.state().optBoolean("montage");montageAudio=DraftStore.uri(this,pendingDraft,"originalAudio");getIntent().putExtra("range_start_ms",pendingDraft.state().optInt("rangeStart"));getIntent().putExtra("end_position_ms",pendingDraft.state().optInt("rangeBound"));getIntent().putExtra("blank_canvas",pendingDraft.state().optBoolean("blank"));}if(uri==null&&getIntent().hasExtra("blank_file")){String file=getIntent().getStringExtra("blank_file");if(file==null||!file.matches("canvas-[a-zA-Z0-9-]+\\.png"))throw new IOException("Lienzo inválido");uri=Uri.fromFile(new File(getCacheDir(),file));}if(uri==null&&getIntent().hasExtra("download_id"))uri=Uri.fromFile(LinkImport.file(this,getIntent().getStringExtra("download_id")));if(uri==null&&getIntent().hasExtra("motion_id"))uri=Uri.fromFile(MotionStore.file(this,getIntent().getStringExtra("motion_id")));if(uri==null&&getIntent().hasExtra("single_id"))uri=Uri.fromFile(SingleStore.file(this,getIntent().getStringExtra("single_id")));}catch(Exception ex){Toast.makeText(this,"No se pudo abrir el proyecto o archivo",Toast.LENGTH_LONG).show();finish();return;}if(uri==null){finish();return;}
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setClipToPadding(true);scroll.setVerticalScrollBarEnabled(true);scroll.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(12),dp(16),dp(24));scroll.addView(root);LinearLayout shell=new LinearLayout(this);shell.setOrientation(LinearLayout.VERTICAL);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(Brand.fixed(this,shell));
        root.addView(Brand.artwork(this,false),new LinearLayout.LayoutParams(-1,-2));space(root,10);root.addView(label("Editar sticker",27,WHITE));space(root,10);
        LinearLayout src=panel(root,"Recortar original");
        sourceLabel=label("Abriendo archivo…",13,MUTED);src.addView(sourceLabel);
        sourceImage=new ImageView(this);sourceImage.setScaleType(ImageView.ScaleType.FIT_CENTER);sourceImage.setBackground(new Checker());src.addView(sourceImage,new LinearLayout.LayoutParams(-1,dp(208)));
        video=new VideoView(this);video.setVisibility(View.GONE);LinearLayout.LayoutParams videoParams=new LinearLayout.LayoutParams(-1,dp(208));videoParams.gravity=Gravity.CENTER_HORIZONTAL;src.addView(video,videoParams);
        playFull=btn("Reproducir original completo",v->playOriginal());playFull.setVisibility(View.GONE);button(src,playFull);
        sourcePosition=label("",13,PINK);src.addView(sourcePosition);
        originalSeek=new SeekBar(this);originalSeek.setVisibility(View.GONE);originalSeek.setEnabled(false);src.addView(originalSeek);
        originalSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int ms,boolean user){if(user){sourcePosition.setText("Original: "+precise(ms)+" / "+precise(total)+" s");queueTrimSeek(ms);}}
            public void onStartTrackingTouch(SeekBar bar){originalDragging=true;pauseSource();}
            public void onStopTrackingTouch(SeekBar bar){originalDragging=false;handler.removeCallbacks(trimScrub);showSourceAt(bar.getProgress());}
        });
        play=btn("Reproducir tramo",v->playSource());play.setVisibility(View.GONE);button(src,play);
        trim=new LinearLayout(this);trim.setOrientation(LinearLayout.VERTICAL);trim.setVisibility(View.GONE);src.addView(trim);
        startLabel=label("Inicio: 0,0 s",14,WHITE);trim.addView(startLabel);start=new SeekBar(this);trim.addView(start);start.setVisibility(View.GONE);
        spanLabel=label("Fin: 2,5 s · Duración: 2,5 s",14,WHITE);trim.addView(spanLabel);span=new SeekBar(this);trim.addView(span);span.setVisibility(View.GONE);
        rangeTimeline=new RangeTimeline(this);trim.addView(rangeTimeline,new LinearLayout.LayoutParams(-1,dp(128)));rangeTimeline.setVisibility(View.GONE);
        LinearLayout zoomRow=new LinearLayout(this);Button zoomIn=btn("Acercar",v->rangeTimeline.zoom(true)),zoomOut=btn("Ver todo",v->rangeTimeline.zoom(false));for(Button q:new Button[]{zoomIn,zoomOut})zoomRow.addView(q,new LinearLayout.LayoutParams(0,dp(42),1));trim.addView(zoomRow);zoomRow.setVisibility(View.GONE);rangeTimeline.zoomRow=zoomRow;
        fineControls=new LinearLayout(this);fineControls.setOrientation(LinearLayout.VERTICAL);trim.addView(fineControls);
        LinearLayout fine=new LinearLayout(this);Button minus=btn("− 0,1 s",v->nudge(-100));Button plus=btn("+ 0,1 s",v->nudge(100));fine.addView(minus,new LinearLayout.LayoutParams(0,dp(44),1));LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(0,dp(44),1);fp.setMarginStart(dp(6));fine.addView(plus,fp);fineControls.addView(label("Ajustar inicio",12,MUTED));fineControls.addView(fine);
        LinearLayout fineEnd=new LinearLayout(this);Button endMinus=btn("− 0,1 s",v->nudgeEnd(-100)),endPlus=btn("+ 0,1 s",v->nudgeEnd(100));fineEnd.addView(endMinus,new LinearLayout.LayoutParams(0,dp(44),1));LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(0,dp(44),1);ep.setMarginStart(dp(6));fineEnd.addView(endPlus,ep);fineControls.addView(label("Ajustar fin",12,MUTED));fineControls.addView(fineEnd);
        trim.addView(label("Arrastrá los bordes para ajustar el corte o el centro para mover todo el tramo. Tocá para ver un instante. Acercá para mayor precisión. Máximo final: 10 s.",12,MUTED));
        LinearLayout canvasPanel=panel(root,"Lienzo");LinearLayout options=canvasPanel;
        visualInfo=label("Área final · 512 × 512",14,Brand.CYAN);options.addView(visualInfo);
        visual=new VisualCanvas();LinearLayout.LayoutParams canvasSize=new LinearLayout.LayoutParams(-1,-2);canvasSize.gravity=Gravity.CENTER_HORIZONTAL;canvasSize.topMargin=dp(8);canvasSize.bottomMargin=dp(10);options.addView(visual,canvasSize);
        LinearLayout modes=new LinearLayout(this);imageMode=btn("Imagen",v->{setVisualMode(0);if(tools!=null)tools.show("Imagen");});textMode=btn("Texto",v->{setVisualMode(1);if(tools!=null)tools.show("Texto");});modes.addView(imageMode,new LinearLayout.LayoutParams(0,dp(46),1));LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(0,dp(46),1);mp.setMarginStart(dp(6));modes.addView(textMode,mp);rectangleButton=btn("Rectángulo",v->activateRectangle());LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(0,dp(46),1.25f);rp.setMarginStart(dp(6));modes.addView(rectangleButton,rp);options.addView(modes);space(options,5);
        rectangleControls=new LinearLayout(this);rectangleControls.setOrientation(LinearLayout.VERTICAL);options.addView(rectangleControls);rectangleControls.setVisibility(View.GONE);
        coverStyle=choices(rectangleControls,"Relleno",new String[]{"Negro","Blanco","Transparente"});
        rectangleTiming=new LinearLayout(this);rectangleTiming.setOrientation(LinearLayout.VERTICAL);rectangleControls.addView(rectangleTiming);
        coverScope=choices(rectangleTiming,"Aplicar rectángulo",new String[]{"Todo el sticker","Durante cada subtítulo","Solo una frase"});
        chooseMaskCue=btn("Elegir frase",v->selectMaskCue());button(rectangleTiming,chooseMaskCue);
        maskLabel=label("",12,MUTED);rectangleTiming.addView(maskLabel);
        removeRectangle=btn("Quitar rectángulo",v->{if(working)return;rememberGesture();mask=null;setVisualMode(0);refreshMaskLabel();invalidatePreview();});button(rectangleControls,removeRectangle);
        
        LinearLayout history=new LinearLayout(this);backStep=btn("↶ Deshacer",v->undoGesture(false));forwardStep=btn("↷ Rehacer",v->undoGesture(true));resetCanvas=btn("Centrar",v->{rememberGesture();visualZoom=1;visualX=visualY=.5f;invalidatePreview();});for(Button q:new Button[]{backStep,forwardStep,resetCanvas}){LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(0,dp(44),1);hp.setMargins(dp(2),0,dp(2),0);history.addView(q,hp);}options.addView(history);space(options,6);
        LinearLayout imagePanel=panel(root,"Imagen y fondo");options=imagePanel;
        photoCut=btn("Recorte libre · dibujar contorno",v->{if(ready&&!hasAnimatedSource&&!isVideo){setVisualMode(2);}});
        photoSmart=btn("Recorte inteligente · quitar fondo",v->smartCut());
        photoRestore=btn("Restaurar original",v->{if(!ready||working||cutting)return;rememberGesture();cutout=null;contour=null;motionCut=MotionCutout.Mode.NONE;setVisualMode(0);refreshBackgroundTools();invalidatePreview();});
        for(Button q:new Button[]{photoCut,photoSmart,photoRestore}){button(options,q);q.setVisibility(View.GONE);}
        backgroundInfo=label("",12,MUTED);options.addView(backgroundInfo);backgroundInfo.setVisibility(View.GONE);

        framing=choices(options,"Formato",new String[]{"Completo (sin cortar)","Cuadrado (llenar sticker)"});
        options.addView(label("Pellizcá la imagen para acercar o alejar; arrastrala dentro del borde turquesa.",12,MUTED));
        zoom=new SeekBar(this);zoom.setMax(200);cropX=new SeekBar(this);cropX.setMax(100);cropX.setProgress(50);cropY=new SeekBar(this);cropY.setMax(100);cropY.setProgress(50);
        movingControls=new LinearLayout(this);movingControls.setOrientation(LinearLayout.VERTICAL);movingControls.setVisibility(View.GONE);src.addView(movingControls);
        movingControls.addView(label("Velocidad final",13,MUTED));space(movingControls,4);
        LinearLayout speeds=new LinearLayout(this);String[] speedNames={"0,75×","1×","1,25×","1,5×","2×"};speedChips=new Button[speedNames.length];
        for(int i=0;i<speedNames.length;i++){final int value=i;Button chip=btn(speedNames[i],v->setSpeed(value));speedChips[i]=chip;LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(0,dp(45),1);sp.setMargins(dp(2),0,dp(2),0);speeds.addView(chip,sp);}
        movingControls.addView(speeds);refreshSpeedChips();temporalControls=new TemporalControls(this,movingControls);
        stillControls=new LinearLayout(this);stillControls.setOrientation(LinearLayout.VERTICAL);options.addView(stillControls);int oldMotion=pendingDraft==null?0:pendingDraft.state().optInt("motion");legacyMotion=oldMotion>0&&oldMotion<5?oldMotion:0;String[] historical={"","Rebote","Pulso","Temblor","Giro suave"};
        imageMotion=choices(stillControls,"Animar imagen",StickerMotion.choices(legacyMotion,historical[legacyMotion]));motionDescription=label(StickerMotion.DESCRIPTIONS[0],12,MUTED);stillControls.addView(motionDescription);
        green=new CheckBox(this);green.setText("Quitar fondo verde uniforme");Brand.toggle(green);green.setChecked(getIntent().getBooleanExtra("green",false));options.addView(green);
        LinearLayout textPanel=panel(root,"Texto");fixedTextPanel=textPanel;options=textPanel;options.addView(label("Texto opcional",14,MUTED));
        phrase=field(options,"Escribí el diálogo o una frase…", "",140,true);
        style=choices(options,"Color del texto",StickerText.STYLES);style.setSelection(4);font=FontCatalog.selector(this,options);
        position=choices(options,"Ubicación",new String[]{"Arriba","Centro","Abajo"});position.setSelection(2);
        sizeLabel=label("Tamaño del texto: 64",14,WHITE);options.addView(sizeLabel);
        size=new SeekBar(this);size.setMax(68);size.setProgress(36);options.addView(size);
        options.addView(label("La posición es libre: elegí Texto y arrastralo sobre el lienzo. Las ubicaciones son puntos de partida.",12,MUTED));
        LinearLayout dialogue=panel(root,"Diálogo por momentos");dialoguePanel=dialogue;
        dialogue.addView(label("Elegí cuándo aparece cada frase. Si querés que dure todo el sticker, usá Frase en todo el tramo.",13,MUTED));
        cursorLabel=label("Posición: 0,00 s",14,WHITE);dialogue.addView(cursorLabel);
        timeline=new TimelineView();dialogue.addView(timeline,new LinearLayout.LayoutParams(-1,dp(48)));
        cursor=new SeekBar(this);cursor.setMax(2500);dialogue.addView(cursor);
        activeLabel=label("Sin texto",15,PINK);dialogue.addView(activeLabel);
        button(dialogue,btn("Subtítulos automáticos",v->chooseCaptions()));
        captionInfo=label("Reconocé el diálogo en español y corregí las frases si hace falta.",12,MUTED);dialogue.addView(captionInfo);
        space(dialogue,8);button(dialogue,btn("+ Agregar frase",v->editCue(-1)));fullPhrase=btn("+ Frase en todo el tramo",v->editCue(-1,true));button(dialogue,fullPhrase);
        cueList=new LinearLayout(this);cueList.setOrientation(LinearLayout.VERTICAL);dialogue.addView(cueList);
        LinearLayout audio=panel(root,"Sonido");
        soundMode=Brand.spinner(this,new String[]{"Sin sonido","Original","Otro"},null,null);soundMode.setSelection(0);
        soundLabel=label("Sin sonido",13,MUTED);audio.addView(soundLabel);
        button(audio,btn("+ Agregar / cambiar sonido",v->chooseSoundSource()));
        audioControls=new LinearLayout(this);audioControls.setOrientation(LinearLayout.VERTICAL);audio.addView(audioControls);
        waveform=new AudioWaveform(this);audioControls.addView(waveform);temporalSoundInfo=label("",13,Brand.CYAN);audioControls.addView(temporalSoundInfo);temporalSoundInfo.setVisibility(View.GONE);space(audioControls,8);audioStartLabel=label("Inicio del audio: 0,00 s",14,WHITE);audioControls.addView(audioStartLabel);audioStart=new SeekBar(this);audioStart.setMax(0);audioControls.addView(audioStart);
        audioLengthLabel=label("Duración del sonido: automática",14,WHITE);audioControls.addView(audioLengthLabel);audioLength=new SeekBar(this);audioLength.setMax(98);audioLength.setProgress(98);audioControls.addView(audioLength);audioStart.setVisibility(View.GONE);audioLength.setVisibility(View.GONE);audioStartLabel.setVisibility(View.GONE);audioLengthLabel.setVisibility(View.GONE);
        audioDelayLabel=label("Comenzar sonido en: 0,00 s",14,WHITE);audioControls.addView(audioDelayLabel);audioDelay=new SeekBar(this);audioDelay.setMax(98);audioControls.addView(audioDelay);
        audioVolumeLabel=label("Volumen: 100%",14,WHITE);audioControls.addView(audioVolumeLabel);audioVolume=new SeekBar(this);audioVolume.setMax(150);audioVolume.setProgress(100);audioControls.addView(audioVolume);
        SeekBar.OnSeekBarChangeListener audioListener=new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar bar,int value,boolean user){if(user){if(bar==audioStart)audioFromMs=-1;if(bar==audioLength)audioLengthMs=-1;refreshAudio();invalidatePreview();}}public void onStartTrackingTouch(SeekBar bar){}public void onStopTrackingTouch(SeekBar bar){}};
        for(SeekBar bar:new SeekBar[]{audioStart,audioLength,audioDelay,audioVolume})bar.setOnSeekBarChangeListener(audioListener);
        voice=new VoiceControls(this,audioControls,this::invalidatePreview);
        audioSample=btn("Escuchar recorte",v->{if(!working){
            pauseSource();stopSound();TemporalMap map=temporalMap();
            if(temporalOriginal())clipPlayer.sampleTemporal(worker,originalAudioUri(),start.getProgress(),map,audioVolume.getProgress(),voice.settings(),soundLabel::setText);
            else clipPlayer.sample(worker,selectedAudio(),selectedAudioStart(),soundOutputLength(),audioVolume.getProgress(),soundSpeed(),soundSourceLimit(),voice.settings(),soundLabel::setText);
        }});button(audioControls,audioSample);
        audioSave=btn("Guardar recorte en Mis audios",v->{if(!working){
            TemporalMap map=temporalMap();
            if(temporalOriginal())AudioActions.saveTemporal(this,worker,originalAudioUri(),start.getProgress(),map,audioVolume.getProgress(),voice.settings(),soundLabel::setText);
            else AudioActions.save(this,worker,selectedAudio(),selectedAudioStart(),soundOutputLength(),audioVolume.getProgress(),soundSpeed(),soundSourceLimit(),voice.settings(),soundLabel::setText);
        }});button(audioControls,audioSave);
        if(getIntent().hasExtra("single_id")){File saved=SingleStore.soundFile(this,getIntent().getStringExtra("single_id"));if(saved.isFile())setAudio(Uri.fromFile(saved),"Audio guardado de la creación original");}
        soundMode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int i,long id){refreshAudio();invalidatePreview();}public void onNothingSelected(AdapterView<?> a){}});
        refreshAudio();
        LinearLayout out=panel(root,"Resultado");name=field(out,"Nombre para guardar",getIntent().getStringExtra("name")==null?"":getIntent().getStringExtra("name"),128,false);
        output=new ImageView(this);output.setScaleType(ImageView.ScaleType.FIT_CENTER);output.setBackground(new Checker());out.addView(output,new LinearLayout.LayoutParams(-1,dp(248)));
        status=label("Generá la vista previa para comprobar animación y transparencia.",13,MUTED);out.addView(status);space(out,8);
        preview=btn("Generar vista previa",v->generate());preview.setEnabled(false);button(out,preview);
        listenSound=btn("Reproducir sticker con sonido",v->playSound());listenSound.setEnabled(false);button(out,listenSound);
        checkFinal=btn("Comprobar resultado final",v->exportPrepared(false));checkFinal.setEnabled(false);button(out,checkFinal);
        save=btn("Guardar sticker",v->save());save.setEnabled(false);button(out,save);
        Button back=btn("Volver",v->finish());back.setBackground(rounded(Brand.INK));button(root,back);
        SeekBar.OnSeekBarChangeListener listener=new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int p,boolean user){if(changing||!user)return;if(bar==size){sizeLabel.setText("Tamaño del texto: "+(28+p));invalidatePreview();}else{updateTrim(bar==start);queueTrimSeek(bar==start?start.getProgress():trimEnd()-1);invalidatePreview();}}
            public void onStartTrackingTouch(SeekBar bar){if(bar!=size)pauseSource();}
            public void onStopTrackingTouch(SeekBar bar){if(bar!=size){handler.removeCallbacks(trimScrub);showSourceAt(bar==start?start.getProgress():trimEnd()-1);}}
        };
        start.setOnSeekBarChangeListener(listener);span.setOnSeekBarChangeListener(listener);size.setOnSeekBarChangeListener(listener);
        green.setOnCheckedChangeListener((b,c)->invalidatePreview());
        phrase.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int z){}public void onTextChanged(CharSequence s,int a,int before,int count){invalidatePreview();}public void afterTextChanged(Editable e){}});
        AdapterView.OnItemSelectedListener sel=new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int pos,long id){invalidatePreview();}public void onNothingSelected(AdapterView<?> p){}};
        for(Spinner spinner:new Spinner[]{style,font,framing,imageMotion})spinner.setOnItemSelectedListener(sel);
        position.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int i,long id){if(draftPosition==i){draftPosition=-1;return;}draftPosition=-1;textX=.5f;textY=VisualLayout.defaultY(i);invalidatePreview();}public void onNothingSelected(AdapterView<?> a){}});

        imageMotion.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int i,long id){if(motionDescription!=null)motionDescription.setText(i>=0&&i<StickerMotion.DESCRIPTIONS.length?StickerMotion.DESCRIPTIONS[i]:"Efecto conservado del borrador anterior.");refreshTimeline();refreshAudio();updateContextTools();invalidatePreview();}public void onNothingSelected(AdapterView<?> a){}});
        coverScope.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int i,long id){refreshMaskLabel();if(mask!=null)invalidatePreview();}public void onNothingSelected(AdapterView<?> a){}});
        coverStyle.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int i,long id){if(mask!=null&&mask.mode()!=i){rememberGesture();mask=new Timeline.Mask(mask.left(),mask.top(),mask.right(),mask.bottom(),i);invalidatePreview();}}public void onNothingSelected(AdapterView<?> a){}});
        cursor.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar bar,int ms,boolean user){refreshCursor();}public void onStartTrackingTouch(SeekBar bar){pauseSource();}public void onStopTrackingTouch(SeekBar bar){seekSource();}});
        refreshTimeline();
        SeekBar.OnSeekBarChangeListener cropListener=new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int n,boolean user){if(user)invalidatePreview();}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}};for(SeekBar bar:new SeekBar[]{zoom,cropX,cropY})bar.setOnSeekBarChangeListener(cropListener);
        layerPanel=new LayerPanel(this,root);root.removeAllViews();if(MontageAssets.picking(this)){
            ToolSections.header(this,root,"Editar para el montaje",this::finish);
            save.setText("Usar en montaje");checkFinal.setVisibility(View.GONE);
        }else ToolSections.header(this,root,"Editar sticker",this::finish,this::saveDraft);root.addView(canvasPanel,ToolSections.spaced(this,0,12));
        tools=new ToolSections(this,root);tools.onChange=()->{handler.removeCallbacks(trimScrub);pauseSource();};tools.add("Recorte",src);tools.add("Imagen",imagePanel);tools.add("Texto",textPanel,dialogue);tools.add("Capas",layerPanel.panel);tools.add("Sonido",audio);tools.add("Resultado",out);tools.onSelected=section->{if(section.equals("Capas"))layerPanel.enter();else layerPanel.leave();};tools.show("Recorte");tools.enableAll(false);ToolSections.footer(this,shell,preview,save);refreshVisualModes();Brand.styleSliders(root);
        inspect();
    }
    void saveDraft(){
        if(!ready||working||cutting||recording){Toast.makeText(this,"Esperá que termine de abrir o procesar el archivo",Toast.LENGTH_SHORT).show();return;}
        try{
            JSONObject j=new JSONObject();j.put("kind","media");j.put("montage",montage);j.put("blank",getIntent().getBooleanExtra("blank_canvas",false));j.put("video",isVideo);j.put("moving",isVideo||hasAnimatedSource);String n=name.getText().toString();String p=phrase.getText().toString();j.put("name",n);j.put("phrase",p);j.put("title",!n.trim().isEmpty()?n:!p.trim().isEmpty()?p:!cues.isEmpty()?cues.get(0).text():"Borrador "+(isVideo?"de video":"de imagen"));
            j.put("speed",speedIndex);
            TemporalMap.Spec ts=temporalControls.spec;j.put("temporalMode",ts.mode().name());j.put("temporalFrom",ts.from());j.put("temporalTo",ts.to());j.put("temporalHold",ts.hold());j.put("temporalSpeed",ts.speedIndex());
            j.put("start",start.getProgress());j.put("span",span.getProgress());j.put("rangeStart",rangeStart);j.put("rangeBound",getIntent().getIntExtra("end_position_ms",0));j.put("framing",framing.getSelectedItemPosition());j.put("motion",motionId());j.put("green",green.isChecked());
            j.put("style",style.getSelectedItemPosition());j.put("font",font.getSelectedItemPosition());j.put("position",position.getSelectedItemPosition());j.put("size",size.getProgress());j.put("zoom",zoom.getProgress());j.put("cropX",cropX.getProgress());j.put("cropY",cropY.getProgress());
            j.put("visualZoom",visualZoom);j.put("visualX",visualX);j.put("visualY",visualY);j.put("textX",Float.isFinite(textX)?textX:.5f);j.put("textY",Float.isFinite(textY)?textY:VisualLayout.defaultY(position.getSelectedItemPosition()));j.put("cutMode",motionCut.name());
            if(contour!=null){JSONArray a=new JSONArray();for(float f:contour)a.put(f);j.put("contour",a);}
            JSONArray dialogue=new JSONArray();for(Timeline.Cue cue:cues){JSONObject q=new JSONObject();q.put("start",cue.start());q.put("end",cue.end());q.put("text",cue.text());q.put("style",cue.style());q.put("position",cue.position());q.put("size",cue.size());q.put("x",Float.isFinite(cue.x())?cue.x():.5f);q.put("y",Float.isFinite(cue.y())?cue.y():VisualLayout.defaultY(cue.position()));q.put("font",cue.font());dialogue.put(q);}j.put("cues",dialogue);j.put("linked",cues.indexOf(linkedCue));
            if(mask!=null){JSONObject m=new JSONObject();m.put("left",mask.left());m.put("top",mask.top());m.put("right",mask.right());m.put("bottom",mask.bottom());m.put("mode",mask.mode());j.put("mask",m);}j.put("scope",coverScope.getSelectedItemPosition());
            j.put("soundMode",soundMode.getSelectedItemPosition());j.put("audioStart",audioStart.getProgress());j.put("audioMin",audioStart.getMin());j.put("audioMax",audioStart.getMax());j.put("audioEnd",audioEndLimit);j.put("audioTotalMs",audioTotalMs);j.put("audioFromMs",audioFromMs);j.put("audioLengthMs",audioLengthMs);j.put("originalOffsetMs",originalOffsetMs);j.put("originalLengthMs",originalLengthMs);j.put("audioLength",audioLength.getProgress());j.put("audioDelay",audioDelay.getProgress());j.put("audioVolume",audioVolume.getProgress());j.put("voiceKind",voice.settings().kind());j.put("voiceStrength",voice.settings().strength());j.put("audioLabel",soundLabel.getText().toString());
            final Uri original=uri,sound=soundMode.getSelectedItemPosition()==2?audioUri:null,baseAudio=montageAudio;final Bitmap cut=cutout;final String id=draftId;final boolean videoFile=isVideo;final List<LayerStack.Layer> layerSnapshot=layerPanel.snapshot();
            working=true;preview.setEnabled(false);save.setEnabled(false);pauseSource();stopSound();clipPlayer.stop();
            BrandDialog.Progress progress=new BrandDialog.Progress(this);progress.setMessage("Guardando original y ajustes…");progress.setCancelable(false);progress.show();
            worker.execute(()->{try{DraftStore.Draft d=DraftStore.save(this,id,j,original,videoFile,sound,cut,layerSnapshot,baseAudio);runOnUiThread(()->{if(!isDestroyed()){draftId=d.id();getIntent().putExtra("draft_id",draftId);Toast.makeText(this,"Borrador guardado",Toast.LENGTH_SHORT).show();}});}catch(Exception ex){runOnUiThread(()->{if(!isDestroyed())Toast.makeText(this,"No se pudo guardar: "+ex.getMessage(),Toast.LENGTH_LONG).show();});}finally{runOnUiThread(()->{if(!isDestroyed()){progress.dismiss();working=false;preview.setEnabled(ready);save.setEnabled(hasPreview());}});}});
        }catch(Exception e){Toast.makeText(this,"No se pudo preparar el borrador",Toast.LENGTH_LONG).show();}
    }
    void restorePendingDraft(){
        DraftStore.Draft d=pendingDraft;if(d==null)return;pendingDraft=null;
        try{
            JSONObject j=d.state();name.setText(j.optString("name"));phrase.setText(j.optString("phrase"));speedIndex=Math.max(0,Math.min(4,j.optInt("speed",1)));refreshSpeedChips();
            if(total>=200){TemporalMap.Mode tm;try{tm=TemporalMap.Mode.valueOf(j.optString("temporalMode","NORMAL"));}catch(Exception ignored){tm=TemporalMap.Mode.NORMAL;}
                temporalControls.restore(new TemporalMap.Spec(tm,j.optInt("temporalFrom",330),j.optInt("temporalTo",670),j.optInt("temporalHold",750),j.optInt("temporalSpeed",0)));}
            if(total>=200){start.setProgress(j.optInt("start",rangeStart));updateTrim(true);span.setProgress(j.optInt("span",2300));updateTrim(false);}
            framing.setSelection(j.optInt("framing"));imageMotion.setSelection(j.optInt("motion")>0&&j.optInt("motion")<StickerMotion.FIRST&&legacyMotion==0?0:StickerMotion.selectedIndex(j.optInt("motion")));green.setChecked(j.optBoolean("green"));style.setSelection(j.optInt("style",4));font.setSelection(j.optInt("font"));draftPosition=j.optInt("position",2);position.setSelection(draftPosition);size.setProgress(j.optInt("size",36));sizeLabel.setText("Tamaño del texto: "+(28+size.getProgress()));zoom.setProgress(j.optInt("zoom"));cropX.setProgress(j.optInt("cropX",50));cropY.setProgress(j.optInt("cropY",50));
            visualZoom=(float)j.optDouble("visualZoom",1);visualX=(float)j.optDouble("visualX",.5);visualY=(float)j.optDouble("visualY",.5);textX=(float)j.optDouble("textX",.5);textY=(float)j.optDouble("textY",VisualLayout.defaultY(position.getSelectedItemPosition()));motionCut=MotionCutout.Mode.valueOf(j.optString("cutMode","NONE"));
            JSONArray path=j.optJSONArray("contour");if(path!=null&&path.length()%2==0){contour=new float[path.length()];for(int i=0;i<path.length();i++)contour[i]=(float)path.getDouble(i);}cutout=DraftStore.cutout(this,d);
            cues.clear();JSONArray arr=j.optJSONArray("cues");if(arr!=null)for(int i=0;i<arr.length();i++){JSONObject q=arr.getJSONObject(i);cues.add(new Timeline.Cue(q.getInt("start"),q.getInt("end"),q.optString("text"),q.optInt("style"),q.optInt("position"),q.optInt("size",64),(float)q.optDouble("x",.5),(float)q.optDouble("y",.5),q.optInt("font")));}
            int linked=j.optInt("linked",-1);linkedCue=linked>=0&&linked<cues.size()?cues.get(linked):null;
            JSONObject m=j.optJSONObject("mask");if(m!=null){mask=new Timeline.Mask((float)m.getDouble("left"),(float)m.getDouble("top"),(float)m.getDouble("right"),(float)m.getDouble("bottom"),m.getInt("mode"));coverStyle.setSelection(mask.mode());}coverScope.setSelection(j.optInt("scope"));
            audioUri=DraftStore.uri(this,d,"audio");audioEndLimit=j.optInt("audioEnd");audioTotalMs=j.optInt("audioTotalMs",Math.max(0,(j.optInt("audioMax")+1)*100));audioFromMs=j.optInt("audioFromMs",-1);audioLengthMs=j.optInt("audioLengthMs",-1);originalOffsetMs=j.optInt("originalOffsetMs");originalLengthMs=j.optInt("originalLengthMs",-1);audioStart.setMin(0);audioStart.setMax(j.optInt("audioMax"));audioStart.setMin(j.optInt("audioMin"));audioStart.setProgress(j.optInt("audioStart"));audioLength.setProgress(j.optInt("audioLength",98));audioDelay.setProgress(j.optInt("audioDelay"));audioVolume.setProgress(j.optInt("audioVolume",100));voice.restore(j.optInt("voiceKind"),j.optInt("voiceStrength",100));soundLabel.setText(j.optString("audioLabel","Sin sonido"));soundMode.setSelection(j.optInt("soundMode"));
            refreshTimeline();refreshAudio();updateContextTools();refreshVisualModes();invalidatePreview();
            if(hasAnimatedSource&&!isVideo)seekImageAt(start.getProgress());
            layerPanel.restore(d);
        }catch(Exception e){new BrandDialog(this).setTitle("No se pudo recuperar el borrador").setMessage("Se conserva el proyecto original. "+e.getMessage()).setCancelable(false).setPositiveButton("Cerrar",(dialog,w)->finish()).show();}
    }
    boolean movingTextOnly(){return isVideo||hasAnimatedSource;}
    void migrateFixedText(){
        if(!movingTextOnly()||phrase.getText().toString().trim().isEmpty())return;
        // Previously timed phrases took precedence over fixed text. Keep their exact appearance.
        if(cues.isEmpty()){
            int pos=position.getSelectedItemPosition();
            cues.add(new Timeline.Cue(0,finalDuration(),phrase.getText().toString().trim(),style.getSelectedItemPosition(),pos,28+size.getProgress(),Float.isFinite(textX)?textX:.5f,Float.isFinite(textY)?textY:VisualLayout.defaultY(pos),font.getSelectedItemPosition()));
        }
        phrase.setText("");refreshTimeline();
    }
    void updateContextTools(){
        if(tools==null||!ready)return;tools.enableAll(true);boolean moving=hasAnimatedSource||isVideo;
        tools.visible("Recorte",moving);stillControls.setVisibility(moving?View.GONE:View.VISIBLE);movingControls.setVisibility(moving?View.VISIBLE:View.GONE);
        fixedTextPanel.setVisibility(moving?View.GONE:View.VISIBLE);
        dialoguePanel.setVisibility(moving||imageMotion.getSelectedItemPosition()!=0||!cues.isEmpty()?View.VISIBLE:View.GONE);
        if(moving)migrateFixedText();
        refreshBackgroundTools();
    }
    void refreshBackgroundTools(){
        if(!ready||photoSmart==null)return;
        boolean moving=isVideo||hasAnimatedSource;
        photoCut.setVisibility(moving?View.GONE:View.VISIBLE);
        photoSmart.setVisibility(View.VISIBLE);
        photoRestore.setVisibility(View.VISIBLE);
        photoSmart.setText(moving?"Quitar fondo · inteligente":"Recorte inteligente · quitar fondo");
        photoRestore.setText(moving?"Desactivar recorte inteligente":"Restaurar foto completa");
        backgroundInfo.setVisibility(moving?View.VISIBLE:View.GONE);
        if(moving)backgroundInfo.setText(motionCut==MotionCutout.Mode.PERSON?"Activo: persona en movimiento. El lienzo muestra el original para encuadrar; en Resultado verás el recorte animado.":motionCut==MotionCutout.Mode.SUBJECT?"Activo: objeto o personaje (experimental). El recorte animado se ve en Resultado.":"Elegí persona en movimiento u objeto. Se procesa el tramo elegido al generar la vista previa.");
    }
    void chooseMotionCut(){
        if(!ready||working||cutting)return;
        pauseSource();
        String[] labels={"Persona en movimiento","Objeto o personaje (experimental)"};
        new BrandDialog(this).setTitle("¿Qué querés conservar?")
            .setItems(labels,(d,i)->{
                if(working||cutting)return;
                rememberGesture();motionCut=i==0?MotionCutout.Mode.PERSON:MotionCutout.Mode.SUBJECT;cutout=null;contour=null;
                setVisualMode(0);refreshBackgroundTools();invalidatePreview();generate();
            }).setNegativeButton("Cancelar",null).show();
    }
    void chooseSoundSource(){
        if(working||recording)return;ArrayList<String> labels=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
        labels.add("Sin sonido");actions.add(()->{soundMode.setSelection(0);soundLabel.setText("Sin sonido");refreshAudio();invalidatePreview();});
        if(originalAudioUri()!=null){labels.add(montage?"Conservar audio del montaje":"Conservar audio del video");actions.add(()->{originalOffsetMs=0;originalLengthMs=-1;soundMode.setSelection(1);soundLabel.setText("Audio original");refreshAudio();invalidatePreview();});}
        labels.add("Buscar en Internet");actions.add(()->AudioActions.internet(this));labels.add("Archivo del celular");actions.add(()->AudioActions.local(this));labels.add("Grabar mi voz");actions.add(()->requestRecording());labels.add("Efectos sonoros");actions.add(()->chooseEffect());labels.add("Mis audios");actions.add(()->AudioActions.library(this));
        new BrandDialog(this).setTitle("Elegir sonido").setItems(labels.toArray(new String[0]),(d,i)->actions.get(i).run()).setNegativeButton("Cancelar",null).show();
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
                final int dur=duration;Bitmap first=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),uri),(dec,info,src)->{dec.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);int w=info.getSize().getWidth(),hh=info.getSize().getHeight();float q=Math.min(1f,512f/Math.max(w,hh));dec.setTargetSize(Math.max(1,Math.round(w*q)),Math.max(1,Math.round(hh*q)));});runOnUiThread(()->{if(isDestroyed())return;sourceDrawable=d;sourceImage.setImageDrawable(d);if(d instanceof AnimatedImageDrawable a)a.start();if(dur>=200){hasAnimatedSource=true;configureTrim(dur);span.setProgress(Math.max(0,ClipTiming.maximumSource(dur,0,speedValue())-200));updateTrim(false);}sourceLabel.setText(montage?"Montaje · "+precise(dur)+" s":gif?"GIF animado":webp?"WebP · "+(dur>0?seconds(dur)+" s":"imagen fija"):"Imagen");ready=true;if(montageAudio!=null&&pendingDraft==null&&android.os.Build.VERSION.SDK_INT>=29){soundMode.setSelection(1);soundLabel.setText("Audio original del montaje");refreshAudio();}preview.setEnabled(true);setVisualFrame(first,0);updateContextTools();restorePendingDraft();if(getIntent().getBooleanExtra("blank_canvas",false)&&!working)tools.show("Capas");});
            }else{
                runOnUiThread(()->{if(isDestroyed())return;isVideo=true;sourceImage.setVisibility(View.GONE);video.setVisibility(View.VISIBLE);play.setVisibility(View.VISIBLE);play.setEnabled(false);playFull.setVisibility(View.VISIBLE);playFull.setEnabled(false);originalSeek.setVisibility(View.GONE);rangeTimeline.setVisibility(View.VISIBLE);rangeTimeline.zoomRow.setVisibility(View.VISIBLE);fineControls.setVisibility(View.GONE);
                    video.getHolder().addCallback(new SurfaceHolder.Callback(){
                        public void surfaceCreated(SurfaceHolder holder){if(isVideo)sourcePreparing=true;}
                        public void surfaceChanged(SurfaceHolder holder,int format,int width,int height){}
                        public void surfaceDestroyed(SurfaceHolder holder){
                            // Only discard the player when its actual surface is released, never just because a tab changed.
                            sourcePlayer=null;sourcePreparing=false;sourceSeeking=false;pendingSeek=-1;pauseSource();
                        }
                    });
                    video.setOnPreparedListener(this::sourcePrepared);
                    video.setOnCompletionListener(mp->{if(mp!=sourcePlayer||!sourcePlaybackActive)return;int end=fullPlayback?total:trimEnd();pauseSource();showSourceAt(Math.max(rangeStart,end-1));});
                    video.setOnErrorListener((mp,what,extra)->{
                        sourcePlayer=null;sourceSeeking=false;sourcePreparing=false;pauseSource();
                        sourceLabel.setText("No se pudo reproducir el original. Volvé a tocar Reproducir.");
                        if(total<200){ready=false;preview.setEnabled(false);}
                        return true;
                    });
                    sourcePreparing=true;video.setVideoURI(uri);
                });
            }
        }catch(Exception e){runOnUiThread(()->{if(!isDestroyed())sourceLabel.setText("No se pudo abrir: "+e.getMessage());});}});
    }
    void sourcePrepared(MediaPlayer mp){
        if(isDestroyed())return;
        boolean first=total==0;
        sourcePlayer=mp;sourceSeeking=false;sourcePreparing=false;sourcePlaybackActive=false;sourceBuffering=false;
        handler.removeCallbacks(sourceSeekTimeout);
        mp.setOnSeekCompleteListener(this::sourceSeekComplete);
        mp.setOnInfoListener((player,what,extra)->{
            if(player==sourcePlayer&&(what==MediaPlayer.MEDIA_INFO_BUFFERING_START||what==MediaPlayer.MEDIA_INFO_BUFFERING_END)){
                sourceBuffering=what==MediaPlayer.MEDIA_INFO_BUFFERING_START;sourceTickAt=SystemClock.elapsedRealtime();
            }
            return false;
        });
        mp.setVolume(1,1);int d=video.getDuration();
        if(d<200){pauseSource();sourceLabel.setText("Video demasiado corto");return;}
        hasAnimatedSource=true;
        if(first){
            int end=getIntent().getIntExtra("end_position_ms",0);
            configureTrim(ClipTiming.boundedEnd(d,end,200));
            if(end>=200){
                int length=Math.min(total-rangeStart,ClipTiming.maximumSource(total,rangeStart,speedValue()));
                start.setProgress(ClipTiming.trailingStart(total,length));updateTrim(true);span.setProgress(length-200);updateTrim(false);
            }else{
                int initial=Math.max(0,Math.min(d-200,getIntent().getIntExtra("initial_position_ms",0)));
                if(initial>0){start.setProgress(initial);updateTrim(true);}
            }
            originalSeek.setMin(0);originalSeek.setMax(Math.max(rangeStart,total-1));originalSeek.setMin(rangeStart);originalSeek.setEnabled(true);
            ready=true;preview.setEnabled(!working);play.setEnabled(true);playFull.setEnabled(true);
            updateContextTools();restorePendingDraft();rangeTimeline.initRange();
        }
        sourceLabel.setText(getIntent().getIntExtra("end_position_ms",0)>0?"Tramo importado · "+precise(total-rangeStart)+" s":"Video · "+seconds(d)+" s");
        // A tap during re-prepare is queued, not lost. Do not reinitialize trim/draft on return.
        if(pendingSeek>=0){dispatchSourceSeek();}
        else if(tools!=null&&"Recorte".equals(tools.current)){
            showSourceAt(first?start.getProgress():originalSeek.getProgress());
        }
    }
    String seconds(int ms){return String.format(Locale.forLanguageTag("es-AR"),"%.1f",ms/1000f);}
    void configureTrim(int d){total=d;rangeStart=ClipTiming.clamp(getIntent().getIntExtra("range_start_ms",0),0,Math.max(0,d-200));changing=true;start.setMin(0);start.setMax(Math.max(rangeStart,d-200));start.setMin(rangeStart);start.setProgress(rangeStart);span.setMax(Math.max(0,ClipTiming.maximumSource(d,rangeStart,speedValue())-200));span.setProgress(Math.max(0,Math.min(2500,d-rangeStart)-200));changing=false;trim.setVisibility(View.VISIBLE);if(!isVideo){start.setVisibility(View.VISIBLE);span.setVisibility(View.VISIBLE);}updateTrim(false);}
    int trimEnd(){return start.getProgress()+span.getProgress()+200;}
    void translateRange(int target,int length,boolean finish){
        int a=ClipTiming.translateStart(target,length,rangeStart,total);
        if(a!=start.getProgress()){
            changing=true;start.setProgress(a);span.setMax(Math.max(0,ClipTiming.maximumSource(total,a,speedValue())-200));span.setProgress(length-200);changing=false;updateTrim(false);invalidatePreview();
        }
        if(finish){handler.removeCallbacks(trimScrub);showSourceAt(a);}else queueTrimSeek(a);
    }
    void dragRange(boolean first,int target,boolean finish){
        if(!ready||total<200||working)return;
        int a=start.getProgress(),b=trimEnd(),max=(int)Math.floor(ClipTiming.MAX_STICKER_MS*(double)speedValue());
        if(first)a=ClipTiming.moveStart(target,b,rangeStart,max);else b=ClipTiming.moveEnd(target,a,total,max);
        changing=true;start.setProgress(a);span.setMax(Math.max(0,ClipTiming.maximumSource(total,a,speedValue())-200));span.setProgress(b-a-200);changing=false;updateTrim(false);invalidatePreview();
        int at=first?a:b-1;if(finish){handler.removeCallbacks(trimScrub);showSourceAt(at);}else queueTrimSeek(at);
    }
    final class RangeTimeline extends View{
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);final ExecutorService thumbnails=Executors.newSingleThreadExecutor();
        Bitmap[] images;int lo,hi,drag=-1,dragStart,dragLength;float downX;boolean rangeMoved; volatile int token;LinearLayout zoomRow;boolean initialized;
        RangeTimeline(Context c){super(c);setContentDescription("Recorte de video: arrastrá inicio, fin o todo el tramo");}
        void initRange(){if(initialized||total<200)return;initialized=true;lo=rangeStart;hi=total;load();}
        void zoom(boolean in){if(!initialized)return;if(!in){lo=rangeStart;hi=total;}else{int center=(int)(((long)start.getProgress()+trimEnd())/2);int width=Math.max(1000,Math.max(trimEnd()-start.getProgress()+1000,(hi-lo)/2));lo=Math.max(rangeStart,center-width/2);hi=Math.min(total,lo+width);lo=Math.max(rangeStart,hi-width);}load();invalidate();}
        void load(){final int seq=++token,l=lo,h=hi; if(!isVideo)return;thumbnails.execute(()->{Bitmap[] b=new Bitmap[7];MediaMetadataRetriever m=new MediaMetadataRetriever();try{m.setDataSource(EditorActivity.this,uri);for(int k=0;k<b.length;k++){if(Thread.currentThread().isInterrupted()||seq!=token)break;long ms=l+(long)(h-l)*(2*k+1)/(2*b.length);b[k]=m.getScaledFrameAtTime(ms*1000,MediaMetadataRetriever.OPTION_CLOSEST,120,90);}}catch(Exception ignored){}finally{try{m.release();}catch(Exception ignored){}}runOnUiThread(()->{if(isDestroyed()||seq!=token){free(b);return;}free(images);images=b;invalidate();});});}
        void free(Bitmap[] b){if(b!=null)for(Bitmap x:b)if(x!=null)x.recycle();}
        void release(){token++;thumbnails.shutdownNow();free(images);images=null;}
        float left(){return dp(13);}float right(){return getWidth()-dp(13);}
        float x(int ms){return left()+(right()-left())*(ms-lo)/Math.max(1f,hi-lo);}
        int time(float x){return ClipTiming.clamp(lo+Math.round((hi-lo)*(x-left())/Math.max(1f,right()-left())),lo,hi);}
        void line(Canvas c,float x,int color,String label){paint.setColor(color);paint.setStrokeWidth(dp(3));c.drawLine(x,dp(22),x,dp(93),paint);c.drawRoundRect(x-dp(9),dp(23),x+dp(9),dp(91),dp(5),dp(5),paint);paint.setColor(Brand.INK);paint.setStrokeWidth(dp(1));for(int k=-1;k<=1;k++)c.drawLine(x+dp(k*3),dp(49),x+dp(k*3),dp(65),paint);}
        @Override protected void onDraw(Canvas c){super.onDraw(c);if(!initialized)return;float l=left(),r=right(),top=dp(23),bottom=dp(92),w=(r-l)/7;
            paint.setColor(Brand.INK);c.drawRoundRect(l,top,r,bottom,dp(6),dp(6),paint);
            if(images!=null)for(int k=0;k<images.length;k++)if(images[k]!=null)c.drawBitmap(images[k],null,new RectF(l+w*k,top,l+w*(k+1),bottom),paint);
            float a=Math.max(l,Math.min(r,x(start.getProgress()))),b=Math.max(l,Math.min(r,x(trimEnd())));paint.setColor(0xaa171122);c.drawRect(l,top,a,bottom,paint);c.drawRect(b,top,r,bottom,paint);paint.setColor(Brand.CYAN);paint.setStrokeWidth(dp(2));c.drawLine(a,top,b,top,paint);c.drawLine(a,bottom,b,bottom,paint);
            float cursor=x(originalSeek.getProgress());if(cursor>=l&&cursor<=r){paint.setColor(Brand.WHITE);paint.setStrokeWidth(dp(1));c.drawLine(cursor,top,cursor,bottom,paint);}
            line(c,a,Brand.CYAN,"Inicio");line(c,b,Brand.PINK,"Fin");
            // A separate grip also makes very short selections movable at full zoom.
            float mid=(a+b)/2;paint.setColor(Brand.CYAN);paint.setStrokeWidth(dp(2));c.drawLine(mid-dp(10),dp(99),mid+dp(10),dp(99),paint);c.drawLine(mid-dp(10),dp(99),mid-dp(5),dp(95),paint);c.drawLine(mid-dp(10),dp(99),mid-dp(5),dp(103),paint);c.drawLine(mid+dp(10),dp(99),mid+dp(5),dp(95),paint);c.drawLine(mid+dp(10),dp(99),mid+dp(5),dp(103),paint);paint.setTextSize(dp(12));paint.setTypeface(Brand.BOLD);paint.setColor(Brand.CYAN);paint.setTextAlign(Paint.Align.LEFT);c.drawText("Inicio "+precise(start.getProgress())+" s",l,dp(15),paint);paint.setColor(Brand.PINK);paint.setTextAlign(Paint.Align.RIGHT);c.drawText("Fin "+precise(trimEnd())+" s",r,dp(15),paint);paint.setColor(Brand.MUTED);paint.setTextAlign(Paint.Align.LEFT);c.drawText(precise(lo)+" s",l,dp(112),paint);paint.setTextAlign(Paint.Align.RIGHT);c.drawText(precise(hi)+" s",r,dp(112),paint);paint.setTextAlign(Paint.Align.CENTER);c.drawText(precise(finalDuration())+" s",getWidth()/2f,dp(126),paint);}
        @Override public boolean onTouchEvent(android.view.MotionEvent e){if(!initialized||!ready||working)return false;float xx=e.getX();int action=e.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN){
                getParent().requestDisallowInterceptTouchEvent(true);pauseSource();
                float l=x(start.getProgress()),r=x(trimEnd()),a=Math.abs(xx-l),b=Math.abs(xx-r),hit=Math.min(dp(24),Math.max(dp(3),(r-l)/3));
                downX=xx;dragStart=start.getProgress();dragLength=trimEnd()-dragStart;rangeMoved=false;
                if(e.getY()>=dp(93)&&e.getY()<=dp(110)&&Math.abs(xx-(l+r)/2)<=dp(24))drag=3;
                else if(xx>=l+hit&&xx<=r-hit)drag=3;
                else if(Math.min(a,b)<=dp(24))drag=a<=b?0:1;
                else drag=2;
                return true;
            }
            if(action==MotionEvent.ACTION_MOVE||action==MotionEvent.ACTION_UP){
                int t=time(xx);boolean done=action==MotionEvent.ACTION_UP;
                if(drag==3){
                    if(Math.abs(xx-downX)>=ViewConfiguration.get(getContext()).getScaledTouchSlop())rangeMoved=true;
                    if(rangeMoved){
                        int delta=Math.round((hi-lo)*(xx-downX)/Math.max(1f,right()-left()));
                        translateRange(dragStart+delta,dragLength,done);
                        if(done&&(start.getProgress()<lo||trimEnd()>hi)){int width=hi-lo;lo=ClipTiming.clamp(start.getProgress()-(width-dragLength)/2,rangeStart,Math.max(rangeStart,total-width));hi=Math.min(total,lo+width);load();}
                    }else if(done)showSourceAt(t);
                }else if(drag==2){if(done)showSourceAt(t);else queueTrimSeek(t);}else if(drag>=0)dragRange(drag==0,t,done);
                if(done){drag=-1;getParent().requestDisallowInterceptTouchEvent(false);performClick();}invalidate();return true;
            }
            if(action==MotionEvent.ACTION_CANCEL){handler.removeCallbacks(trimScrub);drag=-1;getParent().requestDisallowInterceptTouchEvent(false);return true;}return true;}
        @Override public boolean performClick(){super.performClick();return true;}
    }
    void nudge(int delta){if(total<200)return;start.setProgress(Math.max(0,Math.min(start.getMax(),start.getProgress()+delta)));updateTrim(true);showSourceAt(start.getProgress());invalidatePreview();}
    void nudgeEnd(int delta){if(total<200)return;span.setProgress(Math.max(0,Math.min(span.getMax(),span.getProgress()+delta)));updateTrim(false);showSourceAt(trimEnd()-1);invalidatePreview();}
    void updateTrim(boolean fromStart){if(total<200)return;changing=true;int length=span.getProgress()+200;span.setMax(Math.max(0,ClipTiming.maximumSource(total,start.getProgress(),speedValue())-200));span.setProgress(Math.max(0,Math.min(length-200,span.getMax())));startLabel.setText("Inicio: "+precise(start.getProgress())+" s");spanLabel.setText("Fin: "+precise(trimEnd())+" s · Tramo: "+precise(span.getProgress()+200)+" s · Sticker: "+precise(finalDuration())+" s");changing=false;if(rangeTimeline!=null)rangeTimeline.invalidate();if(temporalControls!=null)temporalControls.refresh();refreshTimeline();refreshAudio();}
    final Runnable trimScrub=()->{if(trimSeek>=0)showSourceAt(trimSeek);};
    void queueTrimSeek(int ms){if(!ready)return;trimSeek=ms;handler.removeCallbacks(trimScrub);handler.postDelayed(trimScrub,70);}
    boolean sourceTab(){return editorVisible&&tools!=null&&"Recorte".equals(tools.current);}
    void sourceButtons(){
        if(play!=null)play.setText("Reproducir tramo");
        if(playFull!=null)playFull.setText(getIntent().getIntExtra("end_position_ms",0)>=200?"Reproducir tramo importado":"Reproducir original completo");
    }
    void pauseSource(){
        sourcePlaybackActive=false;sourcePlayRequested=false;pendingSeek=-1;
        handler.removeCallbacks(stopAtEnd);handler.removeCallbacks(sourceSeekTimeout);
        if(isVideo&&video!=null)try{video.pause();}catch(RuntimeException ignored){}
        sourceButtons();
    }
    void showSourceAt(int ms){if(!ready||total<200)return;visualOutputOverride=-1;pauseSource();ms=Math.max(rangeStart,Math.min(total-1,ms));if(!originalDragging){sourcePosition.setText("Original: "+precise(ms)+" / "+precise(total)+" s");if(isVideo){originalSeek.setProgress(ms);if(rangeTimeline!=null)rangeTimeline.invalidate();}}if(isVideo){requestSourceSeek(ms,false);requestVisualFrame(ms);}else if(hasAnimatedSource)seekImageAt(ms);}
    void requestSourceSeek(int ms,boolean playAfter){
        pendingSeek=Math.max(rangeStart,Math.min(total-1,ms));sourcePlayRequested=playAfter;
        if(!sourceTab())return;
        if(sourcePlayer==null){
            if(playAfter)sourcePosition.setText("Preparando original…");
            if(!sourcePreparing&&video.getHolder().getSurface().isValid())reopenSource();
            if(playAfter)armSourceTimeout();
        }else if(!sourceSeeking)dispatchSourceSeek();
        else armSourceTimeout();
    }
    void armSourceTimeout(){handler.removeCallbacks(sourceSeekTimeout);handler.postDelayed(sourceSeekTimeout,2500);}
    final Runnable sourceSeekTimeout=()->{
        if(!sourceTab()||(!sourceSeeking&&!sourcePlayRequested))return;
        if(sourcePlayRequested&&!sourceRetried){
            sourceRetried=true;pendingSeek=playFrom;sourcePosition.setText("Recuperando reproducción…");reopenSource();armSourceTimeout();
        }else{
            // Discard the stuck native seek, so the next tap starts with a fresh player.
            boolean wantedPlay=sourcePlayRequested;sourceSeeking=false;sourcePlayer=null;sourcePreparing=false;pauseSource();
            if(wantedPlay)sourcePosition.setText("El original no respondió. Tocá Reproducir para reintentar.");
        }
    };
    void reopenSource(){
        if(!sourceTab()||!video.getHolder().getSurface().isValid())return;
        sourcePlayer=null;sourceSeeking=false;sourcePreparing=true;
        try{video.setVideoURI(uri);}catch(RuntimeException ex){sourcePreparing=false;pauseSource();sourcePosition.setText("No se pudo abrir el original. Reintentá.");}
    }
    void dispatchSourceSeek(){
        if(sourcePlayer==null||pendingSeek<0||!sourceTab())return;
        int target=pendingSeek;pendingSeek=-1;sourceSeeking=true;
        try{
            // A same-position seek need not produce a callback on every device.
            if(Math.abs(sourcePlayer.getCurrentPosition()-target)<=12){sourceSeekComplete(sourcePlayer);return;}
            sourcePlayer.seekTo(target,MediaPlayer.SEEK_CLOSEST);armSourceTimeout();
        }catch(RuntimeException ex){
            sourceSeeking=false;pendingSeek=target;reopenSource();if(sourcePlayRequested)armSourceTimeout();
        }
    }
    void sourceSeekComplete(MediaPlayer mp){
        if(mp!=sourcePlayer||isDestroyed())return;
        handler.removeCallbacks(sourceSeekTimeout);sourceSeeking=false;
        if(!sourceTab()){pendingSeek=-1;sourcePlayRequested=false;return;}
        if(pendingSeek>=0){dispatchSourceSeek();return;}
        if(sourcePlayRequested){
            sourcePlayRequested=false;sourcePlaybackActive=true;lastSourcePosition=playFrom;sourceBuffering=false;
            try{
                // Native player starts at 1×; export speed never affects the original.
                video.start();
                playStartedAt=SystemClock.elapsedRealtime();sourceTickAt=playStartedAt;sourcePlayingMs=0;sourceLastReport=playFrom;sourceLastReportAt=0;
                sourcePosition.setText("Original: "+precise(playFrom)+" / "+precise(total)+" s");originalSeek.setProgress(playFrom);
                sourceButtons();(fullPlayback?playFull:play).setText("Pausar");handler.removeCallbacks(stopAtEnd);handler.postDelayed(stopAtEnd,100);
            }catch(RuntimeException ex){pauseSource();sourcePosition.setText("No se pudo iniciar la reproducción normal. Reintentá.");}
        }
    }
    final Runnable stopAtEnd=new Runnable(){public void run(){
        if(!sourcePlaybackActive||!editorVisible||!isVideo)return;
        if(sourcePlayer==null){pauseSource();return;}
        long now=android.os.SystemClock.elapsedRealtime();
        boolean running=!sourceBuffering&&video.isPlaying();
        if(running)sourcePlayingMs+=Math.max(0,now-sourceTickAt);
        sourceTickAt=now;
        int at=video.getCurrentPosition();
        if(at!=sourceLastReport){sourceLastReport=at;sourceLastReportAt=sourcePlayingMs;playStartedAt=now;}
        if(now-playStartedAt>4500){pauseSource();sourcePosition.setText("La reproducción no avanzó. Tocá Reproducir para reintentar.");return;}
        // Keep the stop guard independent of the on-screen clock.
        // A stale position after a seek must not end a freshly started segment.
        if(at>=playUntil-15&&sourcePlayingMs>=Math.max(0,playUntil-playFrom-100)){
            showSourceAt(Math.max(0,playUntil-1));return;
        }
        // Prefer the actual media timestamp; use the monotonic active-playback
        // clock when a device reports a stale or implausible timestamp.
        int shown=ClipTiming.visiblePosition(playFrom,playUntil,lastSourcePosition,at,
                sourcePlayingMs,sourcePlayingMs-sourceLastReportAt,running);
        if(shown!=lastSourcePosition){
            lastSourcePosition=shown;sourcePosition.setText("Original: "+precise(shown)+" / "+precise(total)+" s");
            originalSeek.setProgress(shown);if(rangeTimeline!=null)rangeTimeline.invalidate();
        }
        // Do not run a second video decoder repeatedly while MediaPlayer is playing.
        handler.postDelayed(this,60);
    }};
    void playSource(){beginPlayback(false);}
    void playOriginal(){beginPlayback(true);}
    void beginPlayback(boolean full){
        if(!ready||!isVideo||working)return;
        handler.removeCallbacks(trimScrub);stopSound();
        if(sourcePlaybackActive||sourcePlayRequested||video.isPlaying()){pauseSource();return;}
        sourceRetried=false;sourceButtons();
        fullPlayback=full;playFrom=full?Math.min(originalSeek.getProgress(),Math.max(0,total-200)):start.getProgress();playUntil=full?total:trimEnd();
        if(full&&originalSeek.getProgress()>=total-200)playFrom=rangeStart;
        sourcePosition.setText("Desde "+precise(playFrom)+" s · "+(full?"Original":"Tramo"));
        (full?playFull:play).setText("Pausar");requestSourceSeek(playFrom,true);
    }
    void invalidatePreview(){if(clipPlayer!=null)clipPlayer.stop();if(visual!=null)visual.invalidate();revision++;result=null;resultSound=null;prepared=null;if(checkFinal!=null)checkFinal.setEnabled(false);stopSound();if(listenSound!=null)listenSound.setEnabled(false);if(save!=null)save.setEnabled(false);if(resultDrawable instanceof Animatable a)a.stop();if(output!=null)output.setImageDrawable(null);resultDrawable=null;if(status!=null)status.setText("Generá la vista previa para comprobar los cambios.");}
    float speedValue(){return new float[]{.75f,1,1.25f,1.5f,2}[speedIndex];}
    void refreshSpeedChips(){if(speedChips==null)return;for(int i=0;i<speedChips.length;i++){Brand.chip(speedChips[i],i==speedIndex);speedChips[i].setTextSize(12);}}
    void setSpeed(int value){if(!ready||working||cutting||speedIndex==value)return;pauseSource();visualOutputOverride=-1;speedIndex=value;refreshSpeedChips();if(total>=200)updateTrim(false);else{refreshTimeline();refreshAudio();}invalidatePreview();}
    void refreshVisualModes(){if(imageMode==null||textMode==null||rectangleButton==null)return;Brand.chip(imageMode,visualMode==0||visualMode==2);Brand.chip(textMode,visualMode==1);Brand.chip(rectangleButton,visualMode==3);}

    int motionId(){return StickerMotion.selectedId(imageMotion.getSelectedItemPosition(),legacyMotion);}
    TemporalMap temporalMap(){return total>=200&&temporalControls!=null&&temporalControls.spec.active()?temporalControls.spec.map(span.getProgress()+200,speedValue()):null;}
    Uri originalAudioUri(){return montageAudio!=null?montageAudio:isVideo?uri:null;}
    boolean temporalOriginal(){return originalAudioUri()!=null&&soundMode!=null&&soundMode.getSelectedItemPosition()==1&&temporalMap()!=null;}
    int finalDuration(){
        TemporalMap map=temporalMap();if(map!=null)return map.duration;
        boolean moving=total>=200||imageMotion.getSelectedItemPosition()!=0;int base=Math.max(100,ClipTiming.outputMs(total>=200?span.getProgress()+200:imageMotion.getSelectedItemPosition()!=0?2000:100,speedValue()));return moving||layerPanel==null?base:Math.max(base,layerPanel.longest());
    }
    void temporalChanged(){
        visualOutputOverride=-1;pauseSource();if(total>=200)updateTrim(false);if(captionInfo!=null&&!cues.isEmpty())captionInfo.setText("Revisá los tiempos de las frases al cambiar el movimiento. Podés volver a generar los subtítulos.");if(visual!=null)visual.invalidate();invalidatePreview();
    }
    int sourceForOutput(int output){
        if(total<200)return 0;TemporalMap map=temporalMap();return start.getProgress()+(map==null?ClipTiming.clamp(Math.round(output*speedValue()),0,span.getProgress()+199):map.sourceAt(output));
    }
    int outputForSource(int source){
        if(total<200)return 0;TemporalMap map=temporalMap();int relative=source-start.getProgress();
        return map==null?ClipTiming.clamp(Math.round(relative/speedValue()),0,Math.max(0,finalDuration()-1)):map.outputAt(relative);
    }
    int visualOutputTime(){return visualOutputOverride>=0?ClipTiming.clamp(visualOutputOverride,0,Math.max(0,finalDuration()-1)):outputForSource(visualTime);}
    void showOutputAt(int ms){if(!ready||total<200)return;int output=ClipTiming.clamp(ms,0,Math.max(0,finalDuration()-1));showSourceAt(sourceForOutput(output));visualOutputOverride=output;if(visual!=null)visual.invalidate();}
    String precise(int ms){return String.format(Locale.forLanguageTag("es-AR"),"%.2f",ms/1000f);}
    void refreshCursor(){if(cursor==null)return;int ms=cursor.getProgress();cursorLabel.setText("Posición: "+precise(ms)+" s / "+precise(finalDuration())+" s");int i=Timeline.active(cues,ms==finalDuration()?Math.max(0,ms-1):ms);activeLabel.setText(i<0?"Sin texto":cues.get(i).text());timeline.invalidate();if(visual!=null)visual.invalidate();}
    void refreshTimeline(){
        if(cursor==null)return;int now=finalDuration();
        if(movingTextOnly()&&previousTextDuration>0&&previousTextDuration!=now&&cues.size()==1){
            Timeline.Cue old=cues.get(0);
            if(old.start()==0&&old.end()==previousTextDuration){
                Timeline.Cue updated=new Timeline.Cue(0,now,old.text(),old.style(),old.position(),old.size(),old.x(),old.y(),old.font());
                cues.set(0,updated);if(linkedCue==old)linkedCue=updated;
            }
        }
        previousTextDuration=now;cursor.setMax(now);refreshCursor();renderCues();refreshMaskLabel();
    }
    void chooseCaptions(){
        if(!ready||working||cutting||recording)return;
        if(finalDuration()>10000){captionInfo.setText("Acortá el movimiento a 10 segundos antes de subtitular.");return;}
        if(finalDuration()<200||(total<200&&imageMotion.getSelectedItemPosition()==0)){captionInfo.setText("Necesitás un video o una composición animada.");return;}
        ArrayList<String> labels=new ArrayList<>();ArrayList<SpeechCaptions.Request> requests=new ArrayList<>();
        int window=Math.min(9800,finalDuration());
        if(originalAudioUri()!=null&&total>=200){
            TemporalMap map=temporalMap();
            if(map!=null){labels.add("Audio original con tiempo avanzado");requests.add(new SpeechCaptions.Request(originalAudioUri(),start.getProgress(),map.sourceDuration,1f,0,Math.min(9800,map.duration),map));}
            else{int len=Math.min(span.getProgress()+200,(int)Math.ceil(finalDuration()*speedValue()));labels.add(montage?"Audio original del montaje":"Audio original del video");requests.add(new SpeechCaptions.Request(originalAudioUri(),start.getProgress(),len,speedValue(),0,finalDuration()));}
        }
        Uri chosen=selectedAudio();
        if(chosen!=null&&!temporalOriginal()&&soundOutputLength()>=100){
            int delay=audioDelay.getProgress()*100;int len=Math.min(soundSourceLimit(),(int)Math.ceil(soundOutputLength()*soundSpeed()));
            labels.add("Sonido que elegiste en el editor");requests.add(new SpeechCaptions.Request(chosen,selectedAudioStart(),len,soundSpeed(),delay,Math.min(window,delay+soundOutputLength())));
        }
        if(requests.isEmpty()){captionInfo.setText("Agregá un sonido en Sonido o elegí un video con audio.");return;}
        if(requests.size()==1)confirmCaptions(requests.get(0));else new BrandDialog(this).setTitle("¿Qué audio querés subtitular?").setItems(labels.toArray(new String[0]),(d,i)->confirmCaptions(requests.get(i))).setNegativeButton("Cancelar",null).show();
    }
    void confirmCaptions(SpeechCaptions.Request request){
        String message=(SpeechCaptions.installed(this)?"El reconocimiento se realiza en el celular.":"La primera vez se descarga el modelo de español (aprox. 39 MB). Después funciona sin conexión. No se envían tus audios.")+(request.temporal()!=null&&(request.temporal().spec.mode()==TemporalMap.Mode.REVERSE||request.temporal().spec.mode()==TemporalMap.Mode.BOOMERANG)?"\n\nEl audio invertido puede no contener diálogo reconocible.":"")+(cues.isEmpty()?"":"\n\nSi se reconoce diálogo, se reemplazarán las frases actuales. Podés deshacer el cambio.");
        new BrandDialog(this).setTitle("Generar subtítulos").setMessage(message).setNegativeButton("Cancelar",null).setPositiveButton("Generar",(d,w)->runCaptions(request)).show();
    }
    void runCaptions(SpeechCaptions.Request request){
        if(working||cutting||recording||!ready)return;
        pauseSource();stopSound();clipPlayer.stop();working=true;preview.setEnabled(false);save.setEnabled(false);
        final int rev=revision;final java.util.concurrent.atomic.AtomicBoolean stop=new java.util.concurrent.atomic.AtomicBoolean();captionStop=stop;
        BrandDialog.Progress progress=new BrandDialog.Progress(this);progress.setMessage("Preparando subtítulos…");progress.setCancelable(false);progress.setButton(AlertDialog.BUTTON_NEGATIVE,"Cancelar",(d,w)->stop.set(true));progress.show();
        progress.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v->{stop.set(true);progress.setMessage("Cancelando…");v.setEnabled(false);});
        worker.execute(()->{
            List<CaptionTiming.Cue> detected=null;String error=null;
            try{detected=SpeechCaptions.recognize(this,request,stop,msg->runOnUiThread(()->{if(!isDestroyed()&&!stop.get())progress.setMessage(msg);}));}
            catch(Exception|LinkageError|OutOfMemoryError ex){error=stop.get()?"Operación cancelada":ex.getMessage()==null?"No se pudo reconocer el diálogo en este teléfono.":ex.getMessage();}
            final List<CaptionTiming.Cue> result=detected;final String failure=error;
            runOnUiThread(()->{
                if(isDestroyed())return;progress.dismiss();captionStop=null;working=false;preview.setEnabled(true);save.setEnabled(hasPreview());
                if(stop.get()){captionInfo.setText("Operación cancelada. Tus frases no cambiaron.");return;}
                if(failure!=null){captionInfo.setText("No se pudo subtitular: "+failure);return;}
                if(result==null||result.isEmpty()){captionInfo.setText("No se reconoció diálogo en español. Tus frases no cambiaron.");return;}
                if(rev!=revision){captionInfo.setText("Los ajustes cambiaron. Volvé a generar los subtítulos.");return;}
                rememberGesture();cues.clear();linkedCue=null;if(coverScope.getSelectedItemPosition()==2)coverScope.setSelection(0);
                for(CaptionTiming.Cue c:result)cues.add(new Timeline.Cue(c.start(),c.end(),c.text(),4,2,44,.5f,.81f,font.getSelectedItemPosition()));
                cursor.setProgress(cues.get(0).start());refreshTimeline();seekSource();setVisualMode(1);invalidatePreview();
                captionInfo.setText(cues.size()+" frases detectadas · Tocá cada frase para corregirla. Si cambiás el recorte o velocidad, volvé a generar.");
            });
        });
    }
    void renderCues(){if(cueList==null)return;if(fullPhrase!=null)fullPhrase.setVisibility(cues.isEmpty()?View.VISIBLE:View.GONE);cueList.removeAllViews();for(int i=0;i<cues.size();i++){final int index=i;Timeline.Cue c=cues.get(i);String suffix=c.end()>finalDuration()?" · excede el tramo":"";button(cueList,btn(c.text()+" · "+precise(c.start())+"–"+precise(c.end())+" s"+suffix,v->editCue(index)));}timeline.invalidate();}
    void seekSource(){
        if(!ready)return;showOutputAt(cursor.getProgress());
    }
    void seekImageAt(final int ms){
        if(!hasAnimatedSource)return;final int token=++seekRevision;
        if(sourceDrawable instanceof AnimatedImageDrawable a)a.stop();
        worker.execute(()->{Workshop.Clip clip=null;try{byte[] bytes;try(InputStream in=getContentResolver().openInputStream(uri)){bytes=PackStore.read(in,20*1024*1024);}
            if(Workshop.tag(bytes,0,"GIF8")){Movie movie=Movie.decodeByteArray(bytes,0,bytes.length);if(movie==null)return;float s=Math.min(1,512f/Math.max(movie.width(),movie.height()));Bitmap b=Bitmap.createBitmap(Math.max(1,Math.round(movie.width()*s)),Math.max(1,Math.round(movie.height()*s)),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.scale(s,s);movie.setTime(ms);movie.draw(c,0,0);runOnUiThread(()->{if(!isDestroyed()&&token==seekRevision){sourceImage.setImageBitmap(b);setVisualFrame(b,ms);}else b.recycle();});}
            else{clip=Workshop.webp(bytes,ms,100);Bitmap b=clip.frames().get(0).image().copy(Bitmap.Config.ARGB_8888,false);runOnUiThread(()->{if(!isDestroyed()&&token==seekRevision){sourceImage.setImageBitmap(b);setVisualFrame(b,ms);}else b.recycle();});}
        }catch(Exception ignored){}finally{Workshop.release(clip);}});
    }
    void setVisualMode(int mode){
        visualMode=mode;refreshVisualModes();
        if(rectangleControls!=null)rectangleControls.setVisibility(mode==3?View.VISIBLE:View.GONE);
        if(backStep!=null){backStep.setEnabled(mode!=4);forwardStep.setEnabled(mode!=4);resetCanvas.setEnabled(mode!=4);}
        if(visualInfo!=null)visualInfo.setText(mode==4?"Capa seleccionada · arrastrá o pellizcá":mode==3?"Arrastrá el rectángulo. Ajustá el tamaño desde sus esquinas.":mode==2?"Rodeá con el dedo lo que querés conservar":mode==1?"Arrastrá o pellizcá el texto seleccionado":"Arrastrá o pellizcá la imagen · 512 × 512");
        if(visual!=null)visual.invalidate();
    }
    void activateRectangle(){
        if(!ready||working||cutting)return;
        pauseSource();
        if(mask==null){
            rememberGesture();
            mask=new Timeline.Mask(.2f,.68f,.8f,.83f,coverStyle.getSelectedItemPosition());
            coverScope.setSelection(0);
            invalidatePreview();
        }
        setVisualMode(3);refreshMaskLabel();
    }
    void refreshMaskLabel(){
        if(coverScope==null||maskLabel==null||chooseMaskCue==null)return;
        int scope=coverScope.getSelectedItemPosition();
        rectangleTiming.setVisibility(cues.isEmpty() ? View.GONE : View.VISIBLE);
        chooseMaskCue.setVisibility(scope==2?View.VISIBLE:View.GONE);
        chooseMaskCue.setText(linkedCue==null?"Elegir frase":"Frase: "+linkedCue.text());
        String when=scope==0?"Todo el sticker":scope==1?"Durante cada subtítulo":linkedCue==null?"Elegí una frase":precise(linkedCue.start())+"–"+precise(linkedCue.end())+" s";
        maskLabel.setText((mask==null?"Sin rectángulo":"Rectángulo activo")+" · "+when);
        if(timeline!=null)timeline.invalidate();
    }
    void selectMaskCue(){
        if(cues.isEmpty()){new BrandDialog(this).setMessage("Agregá una frase en Diálogo por momentos.").setPositiveButton("Aceptar",null).show();return;}
        String[] labels=new String[cues.size()];for(int i=0;i<cues.size();i++){Timeline.Cue c=cues.get(i);labels[i]=c.text()+" · "+precise(c.start())+"–"+precise(c.end())+" s";}
        new BrandDialog(this).setTitle("¿En qué frase aparece el rectángulo?").setSingleChoiceItems(labels,cues.indexOf(linkedCue),(d,i)->{linkedCue=cues.get(i);refreshMaskLabel();if(mask!=null)invalidatePreview();d.dismiss();}).setNegativeButton("Cancelar",null).show();
    }
    void editCue(int index){editCue(index,false);}
    void editCue(int index,boolean whole){
        if(working)return;if(!ready){status.setText("Abrí primero el archivo.");return;}if(whole&&!cues.isEmpty())return;
        final int max=finalDuration();Timeline.Cue old=index<0?null:cues.get(index);
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);form.setPadding(dp(16),dp(8),dp(16),dp(8));
        EditText words=field(form,"Texto de esta frase",old==null?"":old.text(),140,true);
        TextView fromLabel=label("",14,WHITE),toLabel=label("",14,WHITE);SeekBar from=new SeekBar(this),to=new SeekBar(this);
        from.setMax(max);to.setMax(max);from.setProgress(old==null?(whole?0:Math.min(cursor.getProgress(),Math.max(0,max-100))):Math.min(old.start(),max));to.setProgress(old==null?(whole?max:Math.min(max,from.getProgress()+1500)):Math.min(old.end(),max));
        form.addView(fromLabel);form.addView(from);form.addView(toLabel);form.addView(to);
        Runnable labels=()->{fromLabel.setText("Aparece: "+precise(from.getProgress())+" s");toLabel.setText("Desaparece: "+precise(to.getProgress())+" s");};
        SeekBar.OnSeekBarChangeListener l=new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar bar,int n,boolean user){labels.run();}public void onStartTrackingTouch(SeekBar bar){}public void onStopTrackingTouch(SeekBar bar){cursor.setProgress(bar.getProgress());seekSource();}};from.setOnSeekBarChangeListener(l);to.setOnSeekBarChangeListener(l);labels.run();
        Spinner color=choices(form,"Color",StickerText.STYLES);color.setSelection(old==null?style.getSelectedItemPosition():old.style());
        Spinner cueFont=FontCatalog.selector(this,form);cueFont.setSelection(old==null?font.getSelectedItemPosition():old.font());
        Spinner where=choices(form,"Ubicación",new String[]{"Arriba","Centro","Abajo"});where.setSelection(old==null?2:old.position());
        TextView szLabel=label("Tamaño",14,WHITE);form.addView(szLabel);SeekBar sz=new SeekBar(this);sz.setMax(68);sz.setProgress(old==null?size.getProgress():old.size()-28);form.addView(sz);
        ScrollView dialogScroll=new ScrollView(this);dialogScroll.addView(form);
        AlertDialog.Builder builder=new BrandDialog(this).setTitle(index<0?(whole?"Frase en todo el tramo":"Nueva frase"):"Editar frase").setView(dialogScroll).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",null);
        if(index>=0)builder.setNeutralButton("Eliminar",(d,x)->{Timeline.Cue removed=cues.remove(index);if(removed==linkedCue){linkedCue=null;if(coverScope.getSelectedItemPosition()==2)coverScope.setSelection(0);}if(cues.isEmpty())coverScope.setSelection(0);refreshTimeline();invalidatePreview();});
        AlertDialog dialog=builder.create();dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String text=words.getText().toString().trim();int a=from.getProgress(),z=to.getProgress();if(text.isEmpty()){words.setError("Escribí la frase");return;}if(z-a<Math.min(100,max)){words.setError("El final debe ser posterior al inicio");return;}
            for(int i=0;i<cues.size();i++)if(i!=index&&a<cues.get(i).end()&&z>cues.get(i).start()){words.setError("El intervalo coincide con otra frase");return;}
            if(index<0&&cues.size()>=20){words.setError("Máximo 20 frases");return;}
            Timeline.Cue cue=new Timeline.Cue(a,z,text,color.getSelectedItemPosition(),where.getSelectedItemPosition(),28+sz.getProgress(),old!=null&&old.position()==where.getSelectedItemPosition()?old.x():.5f,old!=null&&old.position()==where.getSelectedItemPosition()?old.y():VisualLayout.defaultY(where.getSelectedItemPosition()),cueFont.getSelectedItemPosition());if(index<0){cues.add(cue);}else{if(old==linkedCue)linkedCue=cue;cues.set(index,cue);}cues.sort(Comparator.comparingInt(Timeline.Cue::start));cursor.setProgress(a);seekSource();setVisualMode(1);refreshTimeline();invalidatePreview();dialog.dismiss();
        }));dialog.show();BrandDialog.skin(dialog);Brand.styleSliders(form);
    }
    final class TimelineView extends View{
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);TimelineView(){super(EditorActivity.this);}
        @Override protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();int max=finalDuration();p.setColor(0xff3e4659);c.drawRoundRect(0,0,w,h,dp(6),dp(6),p);p.setColor(PINK);
            for(Timeline.Cue cue:cues){float a=w*cue.start()/max,z=w*Math.min(max,cue.end())/max;if(z>a)c.drawRoundRect(a,dp(5),z,h-dp(5),dp(3),dp(3),p);}
            if(cursor!=null){p.setColor(Color.WHITE);p.setStrokeWidth(dp(2));float x=w*cursor.getProgress()/max;c.drawLine(x,0,x,h,p);}}
    }
    @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(res!=RESULT_OK||data==null)return;if(req==LayerPanel.PICK){layerPanel.pick(data);return;}if(req==401&&data.getData()!=null)setAudio(data.getData(),"Audio elegido del celular");else try{AudioActions.Pick pick=AudioActions.result(this,req,data);if(pick!=null)setAudio(pick.uri(),pick.label(),pick.start(),pick.end());}catch(Exception ex){soundLabel.setText(ex.getMessage());}}
    void refreshAudio(){
        if(audioControls==null)return;int mode=soundMode.getSelectedItemPosition();audioControls.setVisibility(mode==0?View.GONE:View.VISIBLE);
        boolean mapped=temporalOriginal();
        if(audioSample!=null)audioSample.setText(mapped?"Escuchar sonido editado":"Escuchar recorte");
        if(audioSave!=null)audioSave.setText(mapped?"Guardar sonido en Mis audios":"Guardar recorte en Mis audios");
        if(temporalSoundInfo!=null){temporalSoundInfo.setVisibility(mapped?View.VISIBLE:View.GONE);if(mapped)temporalSoundInfo.setText("El sonido original acompaña el movimiento. En reversa se invierte; al congelar queda en silencio. Elegí otro sonido para recortarlo o retrasarlo de forma independiente.");}
        waveform.setVisibility(mapped?View.GONE:View.VISIBLE);audioDelay.setVisibility(mapped?View.GONE:View.VISIBLE);audioDelayLabel.setVisibility(mapped?View.GONE:View.VISIBLE);
        if(mapped){
            audioStart.setVisibility(View.GONE);audioLength.setVisibility(View.GONE);audioStartLabel.setVisibility(View.GONE);audioLengthLabel.setVisibility(View.GONE);
            audioVolumeLabel.setText("Volumen: "+audioVolume.getProgress()+"%");waveform.range(null,0,0,0,0,100,0,true,this::setWaveRange);return;
        }

        int limit=Math.max(1,soundWindow()/100);audioDelay.setMax(Math.max(0,limit-1));
        int a=selectedAudioStart(),length=soundOutputLength();float speed=soundSpeed();
        int lo=mode==1?start.getProgress():audioStart.getMin()*100,hi=mode==1?start.getProgress()+span.getProgress()+200:audioAvailableEnd();
        boolean known=selectedAudio()!=null&&hi>lo&&!(mode==2&&audioLoading);
        boolean fallback=mode==2&&audioUri!=null&&!audioLoading&&!known;
        audioStart.setVisibility(fallback?View.VISIBLE:View.GONE);audioLength.setVisibility(fallback?View.VISIBLE:View.GONE);audioStartLabel.setVisibility(fallback?View.VISIBLE:View.GONE);audioLengthLabel.setVisibility(fallback?View.VISIBLE:View.GONE);
        audioStartLabel.setText("Inicio del audio: "+precise(a)+" s");audioLengthLabel.setText("Duración del sonido: "+precise(Math.max(0,length))+" s");
        audioDelayLabel.setText("Comenzar sonido en: "+precise(audioDelay.getProgress()*100)+" s");audioVolumeLabel.setText("Volumen: "+audioVolume.getProgress()+"%");
        if(waveform!=null)waveform.range(known?selectedAudio():null,lo,hi,a,Math.min(hi,a+Math.round(Math.max(0,length)*speed)),Math.max(100,Math.round(100*speed)),Math.max(0,Math.round((soundWindow()-audioDelay.getProgress()*100)*speed)),true,this::setWaveRange);
    }
    void setWaveRange(AudioTrim.Range r){
        if(working||recording||!ready||temporalOriginal()){refreshAudio();return;}
        if(soundMode.getSelectedItemPosition()==1){originalOffsetMs=Math.max(0,r.start()-start.getProgress());originalLengthMs=Math.max(100,Math.round(r.length()/soundSpeed()));}
        else{audioFromMs=r.start();audioLengthMs=r.length();}
        refreshAudio();invalidatePreview();
    }
    Uri selectedAudio(){int mode=soundMode.getSelectedItemPosition();return mode==1?originalAudioUri():mode==2?audioUri:null;}
    int audioAvailableEnd(){return audioEndLimit>0?audioEndLimit:audioTotalMs;}
    int selectedAudioStart(){
        if(soundMode.getSelectedItemPosition()==1){int spanMs=span.getProgress()+200;return start.getProgress()+Math.max(0,Math.min(originalOffsetMs,spanMs-Math.round(100*soundSpeed())));}
        int a=audioFromMs>=0?audioFromMs:audioStart.getProgress()*100,high=audioAvailableEnd();
        return high>0?Math.max(audioStart.getMin()*100,Math.min(a,Math.max(0,high-100))):a;
    }
    int selectedAudioLength(){return soundMode.getSelectedItemPosition()==1?Math.max(0,Math.round(soundRequestedLength()*soundSpeed())):soundRequestedLength();}
    float soundSpeed(){return soundMode.getSelectedItemPosition()==1?speedValue():1f;}
    int soundSourceLimit(){if(soundMode.getSelectedItemPosition()==1)return Math.max(0,start.getProgress()+span.getProgress()+200-selectedAudioStart());int end=audioAvailableEnd();return end>0?Math.max(0,end-selectedAudioStart()):Integer.MAX_VALUE;}
    int soundRequestedLength(){
        int fallback=audioLength.getProgress()==98?9800:Math.max(1,audioLength.getProgress())*100;
        int length=soundMode.getSelectedItemPosition()==1?(originalLengthMs>=0?originalLengthMs:fallback):(audioLengthMs>=0?audioLengthMs:fallback);
        return Math.max(0,Math.min(length,(int)Math.min(Integer.MAX_VALUE,Math.floor(soundSourceLimit()/(double)soundSpeed()))));
    }
    int soundWindow(){return total>=200||imageMotion.getSelectedItemPosition()!=0||(layerPanel!=null&&layerPanel.longest()>0)?Math.min(9800,finalDuration()):9800;}
    int soundOutputLength(){return Math.max(0,Math.min(soundRequestedLength(),soundWindow()-audioDelay.getProgress()*100));}
    void setAudio(Uri value,String title){setAudio(value,title,0);}
    void setAudio(Uri value,String title,int initial){setAudio(value,title,initial,0);}
    void setAudio(Uri value,String title,int initial,int end){audioLoading=true;audioTotalMs=0;audioFromMs=-1;audioLengthMs=-1;audioEndLimit=0;audioStart.setMin(0);audioUri=value;soundMode.setSelection(2);audioStart.setProgress(0);audioStart.setMax(0);soundLabel.setText(title);refreshAudio();invalidatePreview();final int token=++audioInfoToken;worker.execute(()->{MediaMetadataRetriever mm=new MediaMetadataRetriever();int ms=0;try{mm.setDataSource(this,value);String d=mm.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);if(d!=null)ms=(int)Math.min(Integer.MAX_VALUE,Long.parseLong(d));}catch(Exception ignored){}finally{try{mm.release();}catch(Exception ignored){}}final int len=ms;runOnUiThread(()->{if(isDestroyed()||token!=audioInfoToken)return;audioLoading=false;audioTotalMs=len;audioEndLimit=ClipTiming.audioEnd(len,end);int limit=audioEndLimit>0?audioEndLimit:len;audioStart.setMin(0);audioStart.setMax(Math.max(0,(limit-100)/100));audioStart.setMin(Math.min(audioStart.getMax(),Math.max(0,(initial+99)/100)));audioStart.setProgress(Math.max(0,Math.min(audioStart.getMax(),(audioEndLimit>0?ClipTiming.trailingStart(audioEndLimit,9800):initial)/100)));audioLength.setProgress(98);audioFromMs=audioStart.getProgress()*100;audioLengthMs=-1;soundLabel.setText(title+(audioEndLimit>0?" · hasta "+precise(audioEndLimit)+" s":len>0?" · "+precise(len)+" s":""));refreshAudio();});});}
    void chooseEffect(){if(working||recording)return;String[] names={"Campanita","Aplauso corto","Golpe cómico","Éxito"};new BrandDialog(this).setTitle("Efectos sonoros").setItems(names,(d,i)->{try{File effect=new File(getCacheDir(),"effect-"+i+".wav");StickerSound.effect(effect,i);setAudio(Uri.fromFile(effect),names[i]);}catch(Exception ex){soundLabel.setText("No se pudo preparar el efecto");}}).setNegativeButton("Cancelar",null).show();}
    void requestRecording(){if(working||recording)return;if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},402);return;}startRecording();}
    @Override public void onRequestPermissionsResult(int req,String[] permissions,int[] results){super.onRequestPermissionsResult(req,permissions,results);if(req==402){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)startRecording();else soundLabel.setText("Permití el micrófono para grabar tu voz");}}
    @android.annotation.SuppressLint("MissingPermission")
    void startRecording(){if(working||recording||isDestroyed()||checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)return;pauseSource();stopSound();try{recordingTemp=File.createTempFile("voice-",".m4a",getCacheDir());recorder=new MediaRecorder();recorder.setAudioSource(MediaRecorder.AudioSource.MIC);recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);recorder.setAudioChannels(1);recorder.setAudioSamplingRate(48000);recorder.setAudioEncodingBitRate(64000);recorder.setOutputFile(recordingTemp.getAbsolutePath());recorder.prepare();recorder.start();recording=true;recordingDialog=new BrandDialog(this).setTitle("Grabando tu voz…").setMessage("Hasta 9 segundos. Tocá Terminar cuando quieras.").setPositiveButton("Terminar",(d,w)->finishRecording(true)).setNegativeButton("Cancelar",(d,w)->finishRecording(false)).setCancelable(false).create();recordingDialog.show();BrandDialog.skin(recordingDialog);handler.postDelayed(recordLimit,9000);}catch(Exception ex){finishRecording(false);soundLabel.setText("No se pudo iniciar el micrófono");}}
    final Runnable recordLimit=()->finishRecording(true);
    void finishRecording(boolean keep){handler.removeCallbacks(recordLimit);boolean ok=false;if(recorder!=null){try{if(recording){recorder.stop();ok=true;}}catch(Exception ignored){}try{recorder.release();}catch(Exception ignored){}recorder=null;}recording=false;if(recordingDialog!=null){recordingDialog.dismiss();recordingDialog=null;}File temp=recordingTemp;recordingTemp=null;if(temp==null)return;if(keep&&ok&&temp.length()>0){if(recordedFile!=null)recordedFile.delete();recordedFile=temp;setAudio(Uri.fromFile(temp),"Mi grabación");}else{temp.delete();if(keep)soundLabel.setText("Grabación demasiado corta. Probá de nuevo.");}}

    void stopSound(){if(soundPlayer!=null){soundPlayer.release();soundPlayer=null;}if(soundPreview!=null){soundPreview.delete();soundPreview=null;}}
    void playSound(){if(resultSound==null)return;clipPlayer.stop();pauseSource();stopSound();try{soundPreview=File.createTempFile("listen-",".opus",getCacheDir());PackStore.write(soundPreview,resultSound);soundPlayer=new android.media.MediaPlayer();soundPlayer.setDataSource(soundPreview.getAbsolutePath());soundPlayer.setOnPreparedListener(mp->{if(resultDrawable instanceof Animatable a){a.stop();a.start();}mp.start();});soundPlayer.setOnCompletionListener(mp->stopSound());soundPlayer.prepareAsync();}catch(Exception ex){stopSound();status.setText("No se pudo reproducir el audio");}}
    void generate(){
        if(!ready||working||cutting)return;if(total>=200&&finalDuration()>ClipTiming.MAX_STICKER_MS){if(tools!=null)tools.reveal("Recorte");Toast.makeText(this,"Acortá el tramo o usá Ajustar a 10 s.",Toast.LENGTH_LONG).show();return;}if(tools!=null)tools.reveal("Resultado");if(hasPreview())return;final int scope=coverScope.getSelectedItemPosition(),selected=cues.indexOf(linkedCue);if(mask!=null&&((scope==1&&cues.isEmpty())||(scope==2&&selected<0))){status.setText("Elegí una frase para el rectángulo o Todo el sticker.");return;}for(Timeline.Cue cue:cues)if(cue.end()>finalDuration()){status.setText("Hay frases fuera del tramo. Ajustá sus tiempos.");return;}final int rev=revision;final int offset=total>=200?start.getProgress():0,duration=total>=200?span.getProgress()+200:2500;
        if(layerPanel!=null&&LayerStack.trackingIssue(layerPanel.layers,offset,duration)){tools.show("Capas");Toast.makeText(this,"El tramo cambió. Volvé a vincular el rostro o quitá su seguimiento.",Toast.LENGTH_LONG).show();return;}
        final int sound=soundMode.getSelectedItemPosition();final Uri soundUri=sound==1?originalAudioUri():audioUri;if(sound==1&&soundUri==null){status.setText("Para conservar audio original elegí un video.");return;}if(sound==2&&audioLoading){status.setText("Esperá a que se abra el sonido.");return;}if(sound==2&&soundUri==null){status.setText("Elegí un archivo, grabación o efecto.");return;}final VoiceEffect.Settings voiceSettings=voice.settings();final int soundStart=selectedAudioStart(),soundDelay=audioDelay.getProgress()*100,soundLength=soundRequestedLength(),soundLimit=soundSourceLimit(),soundVolume=audioVolume.getProgress();
        final ArrayList<Timeline.Cue> dialogue=new ArrayList<>();for(Timeline.Cue cue:cues)dialogue.add(new Timeline.Cue(cue.start(),cue.end(),cue.text(),cue.style(),cue.position(),cue.size(),Float.isFinite(cue.x())?cue.x():.5f,Float.isFinite(cue.y())?cue.y():VisualLayout.defaultY(cue.position()),cue.font()));final Timeline.Mask patch=mask;final boolean remove=green.isChecked();final MotionCutout.Mode cutMode=motionCut;final List<LayerStack.Layer> layerSnapshot=layerPanel.snapshot();
        final TemporalMap timeMap=temporalMap();
        final Workshop.Edit edit=new Workshop.Edit(framing.getSelectedItemPosition()==1,1+zoom.getProgress()/100f,cropX.getProgress()/100f,cropY.getProgress()/100f,speedValue(),motionId(),visualSpec());
        final StickerText.Options opt=new StickerText.Options(movingTextOnly()?"":phrase.getText().toString(),style.getSelectedItemPosition(),position.getSelectedItemPosition(),28+size.getProgress(),textX,Float.isFinite(textY)?textY:VisualLayout.defaultY(position.getSelectedItemPosition()),font.getSelectedItemPosition());
        working=true;preview.setEnabled(false);save.setEnabled(false);checkFinal.setEnabled(false);status.setText("Preparando vista rápida…");
        pauseSource();stopSound();clipPlayer.stop();
        final long began=SystemClock.elapsedRealtime();final Uri source=uri;
        worker.execute(()->{try{
            List<Workshop.Frame> rendered=Workshop.render(this,source,offset,duration,remove,opt,edit,dialogue,patch,scope,selected,cutMode,
                (done,count)->renderStatus(rev,"Quitando fondo · "+done+" / "+count),layerSnapshot,renderCache,
                stage->renderStatus(rev,stage),timeMap);
            int audioWindow=rendered.size()>1?Math.min(9800,Workshop.duration(rendered)):9800;
            if(sound!=0)renderStatus(rev,"Preparando sonido…");
            byte[] audioBytes=sound==0?null:sound==1&&timeMap!=null?StickerSound.createTemporal(this,soundUri,offset,timeMap,soundVolume,voiceSettings):StickerSound.createEdited(this,soundUri,soundStart,Math.min(soundLength,audioWindow-soundDelay),soundDelay,soundVolume,sound==1?edit.speed():1f,soundLimit,voiceSettings);
            FramePreview d=new FramePreview(rendered);String elapsed=PerfTime.seconds(began);
            runOnUiThread(()->{if(isDestroyed())return;working=false;preview.setEnabled(ready);if(revision!=rev){status.setText("Los ajustes cambiaron. Generá otra vista previa.");return;}
                if(resultDrawable instanceof Animatable a)a.stop();resultDrawable=d;prepared=rendered;result=null;resultSound=audioBytes;
                listenSound.setEnabled(audioBytes!=null);output.setImageDrawable(d);if(editorVisible)d.start();
                status.setText("Vista rápida · "+(rendered.size()>1?precise(Workshop.duration(rendered))+" s de sticker · ":"")+"Generada en "+elapsed+" · 512 × 512"+(rendered.size()>1?" · "+rendered.size()+" cuadros":"")+(audioBytes==null?"":" · Con sonido")+"\nLa compresión final se realiza al guardar. Podés comprobarla antes.");
                save.setEnabled(true);checkFinal.setEnabled(true);
            });
        }catch(Exception|OutOfMemoryError e){renderFailed(rev,e);}});
    }
    boolean hasPreview(){return result!=null||prepared!=null;}
    void renderStatus(int rev,String message){runOnUiThread(()->{if(!isDestroyed()&&working&&revision==rev)status.setText(message);});}
    void renderFailed(int rev,Throwable e){runOnUiThread(()->{
        if(isDestroyed())return;working=false;preview.setEnabled(ready);save.setEnabled(hasPreview());checkFinal.setEnabled(prepared!=null);
        if(revision==rev)status.setText(e instanceof OutOfMemoryError?"No hay memoria suficiente. Probá un tramo más corto.":e.getMessage()==null?"No se pudo convertir":e.getMessage());
    });}
    void save(){exportPrepared(true);}
    void exportPrepared(boolean store){
        if(!hasPreview()||working)return;final byte[] existing=result, audioBytes=resultSound;final List<Workshop.Frame> framesToEncode=prepared;
        String n=name.getText().toString().trim();if(n.isEmpty())n=phrase.getText().toString().trim();if(n.isEmpty()&&!cues.isEmpty())n=cues.get(0).text();if(n.isEmpty())n="Sticker";final String label=n;
        final int rev=revision;final long began=SystemClock.elapsedRealtime();
        working=true;save.setEnabled(false);preview.setEnabled(false);checkFinal.setEnabled(false);stopSound();status.setText(MontageAssets.picking(this)?"Preparando clip…":existing!=null?"Guardando…":"Comprimiendo sticker para WhatsApp…");
        worker.execute(()->{try{
            if(store&&MontageAssets.picking(this)){MontageAssets.deliver(this,label,existing,framesToEncode,audioBytes);return;}
            Workshop.MotionEncoding encoded=existing!=null?new Workshop.MotionEncoding(existing,Workshop.SIZE):Workshop.encodeMotion(framesToEncode,stage->renderStatus(rev,stage));byte[] b=encoded.bytes();
            if(store){
                SingleStore.save(this,label,b,audioBytes);
                runOnUiThread(()->{if(!isDestroyed()){Toast.makeText(this,"Sticker guardado · "+PerfTime.seconds(began),Toast.LENGTH_SHORT).show();finish();}});
            }else{
                FramePreview d=Workshop.finalMotionPreview(b);String elapsed=PerfTime.seconds(began);
                runOnUiThread(()->{if(isDestroyed())return;working=false;preview.setEnabled(ready);if(revision!=rev){status.setText("Los ajustes cambiaron. Generá otra vista previa.");return;}
                    if(resultDrawable instanceof Animatable a)a.stop();resultDrawable=d;result=b;prepared=null;output.setImageDrawable(d);
                    if(editorVisible)d.start();
                    status.setText("Resultado final · "+(b.length/1024)+" KB · "+(framesToEncode!=null&&framesToEncode.size()>1?precise(Workshop.duration(framesToEncode))+" s de sticker · ":"")+"Generado en "+elapsed+" · 512 × 512"+(framesToEncode!=null&&framesToEncode.size()>1?" · "+encoded.frames()+"/"+framesToEncode.size()+" cuadros":"")+(encoded.detail()<Workshop.SIZE?" · Detalle optimizado":"")+(framesToEncode!=null&&encoded.frames()<framesToEncode.size()?" · Duración intacta":"")+(d.displayDetail()<Workshop.SIZE?" · Vista reducida por memoria":"")+(audioBytes==null?"":" · Con sonido"));save.setEnabled(true);
                });
            }
        }catch(Exception|OutOfMemoryError e){renderFailed(rev,e);}});
    }
    @Override protected void onPause(){super.onPause();editorVisible=false;finishRecording(false);stopSound();clipPlayer.stop();handler.removeCallbacks(trimScrub);pauseSource();if(sourceDrawable instanceof AnimatedImageDrawable a)a.stop();if(resultDrawable instanceof Animatable a)a.stop();}
    @Override protected void onResume(){super.onResume();editorVisible=true;if(sourceDrawable instanceof AnimatedImageDrawable a)a.start();if(resultDrawable instanceof Animatable a)a.start();}
    @Override protected void onDestroy(){if(captionStop!=null)captionStop.set(true);if(layerPanel!=null)layerPanel.dispose();if(waveform!=null)waveform.dispose();if(rangeTimeline!=null)rangeTimeline.release();clipPlayer.stop();finishRecording(false);if(recordedFile!=null)recordedFile.delete();sourcePlayer=null;frames.shutdownNow();stopSound();handler.removeCallbacksAndMessages(null);if(video!=null)video.stopPlayback();if(sourceDrawable instanceof AnimatedImageDrawable a)a.stop();if(resultDrawable instanceof Animatable a)a.stop();renderCache.close();prepared=null;if(output!=null)output.setImageDrawable(null);resultDrawable=null;worker.shutdownNow();super.onDestroy();}
    VisualLayout.Spec visualSpec(){return new VisualLayout.Spec(framing!=null&&framing.getSelectedItemPosition()==1,visualZoom,visualX,visualY,contour==null?null:contour.clone(),cutout);}
    void setVisualFrame(Bitmap bitmap,int ms){if(bitmap==null||isDestroyed())return;visualFrame=bitmap;visualTime=ms;if(visual!=null)visual.invalidate();}
    void requestVisualFrame(int ms){requestedVisual=ms;if(!frameBusy)nextVisualFrame();}
    void nextVisualFrame(){if(requestedVisual<0||isDestroyed())return;final int ms=requestedVisual;requestedVisual=-1;frameBusy=true;frames.execute(()->{Bitmap image=null;MediaMetadataRetriever m=new MediaMetadataRetriever();try{m.setDataSource(this,uri);image=m.getScaledFrameAtTime(ms*1000L,MediaMetadataRetriever.OPTION_CLOSEST,512,512);}catch(Exception ignored){}finally{try{m.release();}catch(Exception ignored){}}final Bitmap frame=image;runOnUiThread(()->{frameBusy=false;if(isDestroyed()){if(frame!=null)frame.recycle();return;}if(frame!=null)setVisualFrame(frame,ms);if(requestedVisual>=0)nextVisualFrame();});});}
    VisualState visualState(){return new VisualState(visualZoom,visualX,visualY,textX,textY,size.getProgress(),contour==null?null:contour.clone(),cutout,motionCut,new ArrayList<>(cues),cues.indexOf(linkedCue),mask,coverScope.getSelectedItemPosition());}
    void rememberGesture(){if(size==null)return;undoVisual.push(visualState());while(undoVisual.size()>15)undoVisual.removeLast();redoVisual.clear();}
    void undoGesture(boolean redo){if(working||cutting)return;ArrayDeque<VisualState> from=redo?redoVisual:undoVisual,to=redo?undoVisual:redoVisual;if(from.isEmpty())return;to.push(visualState());VisualState s=from.pop();visualZoom=s.zoom();visualX=s.x();visualY=s.y();textX=s.tx();textY=s.ty();size.setProgress(s.textSize());sizeLabel.setText("Tamaño del texto: "+(28+s.textSize()));contour=s.contour();cutout=s.photo();motionCut=s.motionCut();refreshBackgroundTools();cues.clear();cues.addAll(s.cues());linkedCue=s.linked()<0?null:cues.get(s.linked());mask=s.mask();if(mask!=null)coverStyle.setSelection(mask.mode());coverScope.setSelection(s.scope());if(visualMode==3&&mask==null)setVisualMode(0);refreshTimeline();invalidatePreview();}
    int visualCue(){if(cues.isEmpty())return -1;int at=total>=200?visualOutputTime():0;return Timeline.active(cues,Math.max(0,Math.min(finalDuration()-1,at)));}
    void smartCut(){if(!ready||working||cutting)return;
        if(isVideo||hasAnimatedSource){chooseMotionCut();return;}
        if(visualFrame==null)return;
        cutting=true;photoSmart.setEnabled(false);visualInfo.setText("Separando figura del fondo…");
        final Bitmap input=visualFrame;
        com.google.mlkit.vision.segmentation.subject.SubjectSegmenter engine=com.google.mlkit.vision.segmentation.subject.SubjectSegmentation.getClient(new com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions.Builder().enableForegroundBitmap().build());
        engine.process(com.google.mlkit.vision.common.InputImage.fromBitmap(input,0)).addOnSuccessListener(this,r->{if(isDestroyed())return;Bitmap fg=r.getForegroundBitmap();if(fg==null||Workshop.bounds(fg).isEmpty()){visualInfo.setText("Todavía no hay resultado. El modelo puede estar descargándose; probá de nuevo.");return;}rememberGesture();cutout=fg;contour=null;setVisualMode(0);visualInfo.setText("Fondo separado · ajustá la figura");invalidatePreview();}).addOnFailureListener(this,ex->visualInfo.setText("No se pudo separar el fondo. Revisá Google Play Services o probá el recorte libre.")).addOnCompleteListener(task->{engine.close();cutting=false;if(!isDestroyed())photoSmart.setEnabled(true);});
    }
    final class VisualCanvas extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);float lastX,lastY,dist;int activeCue=-1;ArrayList<Float> path=new ArrayList<>();Bitmap keyedCache,keyedSource;boolean gesture;Timeline.Mask rectangleAtDown;RectangleGeometry.Box rectangleOrigin;int rectangleHandle;float rectangleDownX,rectangleDownY;
        VisualCanvas(){super(EditorActivity.this);setContentDescription("Lienzo de sticker de 512 por 512");setFocusable(true);}
        @Override protected void onMeasure(int w,int h){int width=Math.min(MeasureSpec.getSize(w),dp(330));setMeasuredDimension(width,width);}
        @Override protected void onDraw(Canvas c){super.onDraw(c);float side=getWidth();if(side<=0)return;c.save();c.scale(side/512,side/512);
            for(int y=0;y<512;y+=32)for(int x=0;x<512;x+=32){paint.setColor((((x+y)/32)&1)==0?0xff3c2c4c:0xff2a1e38);paint.setStyle(Paint.Style.FILL);c.drawRect(x,y,x+32,y+32,paint);}
            int imageLayer=c.saveLayer(0,0,512,512,null);
            Bitmap b=cutout!=null?cutout:visualFrame;VisualLayout.Spec spec=visualSpec();
            if(b!=null){if(green!=null&&green.isChecked()){if(keyedSource!=b){if(keyedCache!=null)keyedCache.recycle();keyedCache=Workshop.keyed(b,true);keyedSource=b;}b=keyedCache;}
                VisualLayout.image(c,b,new VisualLayout.Spec(spec.square(),spec.zoom(),spec.x(),spec.y(),spec.contour(),null));}
            int index=visualCue();
            if(Timeline.shouldCover(mask,coverScope.getSelectedItemPosition(),cues.indexOf(linkedCue),index))Timeline.drawMask(c,mask);
            c.restoreToCount(imageLayer);
            if(!movingTextOnly()&&cues.isEmpty()&&phrase!=null&&size!=null)VisualLayout.text(c,phrase.getText().toString(),style.getSelectedItemPosition(),28+size.getProgress(),textX,Float.isFinite(textY)?textY:VisualLayout.defaultY(position.getSelectedItemPosition()),font.getSelectedItemPosition());
            else if(index>=0){Timeline.Cue cue=cues.get(index);VisualLayout.text(c,cue.text(),cue.style(),cue.size(),Float.isFinite(cue.x())?cue.x():.5f,Float.isFinite(cue.y())?cue.y():VisualLayout.defaultY(cue.position()),cue.font());}
            if(layerPanel!=null){int t=layerPanel.time();LayerStack.TrackContext context=layerPanel.context();LayerStack.draw(c,layerPanel.layers,t,context);if(visualMode==4&&layerPanel.selected!=null)LayerStack.outline(c,layerPanel.selected,t,context);}
            if(visualMode==2&&path.size()>=4&&b!=null){RectF r=VisualLayout.rect(b.getWidth(),b.getHeight(),spec);Path trace=new Path();trace.moveTo(r.left+path.get(0)*r.width(),r.top+path.get(1)*r.height());for(int i=2;i<path.size();i+=2)trace.lineTo(r.left+path.get(i)*r.width(),r.top+path.get(i+1)*r.height());paint.setColor(Brand.YELLOW);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(4);c.drawPath(trace,paint);}
            if(visualMode==3&&mask!=null){
                float l=mask.left()*512,t=mask.top()*512,r=mask.right()*512,bottom=mask.bottom()*512;
                paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(5);paint.setColor(Brand.INK);c.drawRect(l,t,r,bottom,paint);paint.setStrokeWidth(2);paint.setColor(Brand.YELLOW);c.drawRect(l,t,r,bottom,paint);
                paint.setStyle(Paint.Style.FILL);float radius=dp(7)*512f/getWidth();
                for(float xx:new float[]{l,r})for(float yy:new float[]{t,bottom}){paint.setColor(Brand.INK);c.drawCircle(xx,yy,radius+2,paint);paint.setColor(Brand.YELLOW);c.drawCircle(xx,yy,radius,paint);}
            }
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(4);paint.setColor(Brand.CYAN);c.drawRect(2,2,510,510,paint);paint.setStyle(Paint.Style.FILL);c.restore();
        }
        float coord(float v){return v*512/getWidth();}
        float distance(MotionEvent e){return (float)Math.hypot(e.getX(1)-e.getX(0),e.getY(1)-e.getY(0));}
        void addPoint(float x,float y){Bitmap b=cutout!=null?cutout:visualFrame;if(b==null)return;RectF r=VisualLayout.rect(b.getWidth(),b.getHeight(),visualSpec());float nx=VisualLayout.clamp((x-r.left)/r.width(),0,1),ny=VisualLayout.clamp((y-r.top)/r.height(),0,1);if(path.size()<1200){path.add(nx);path.add(ny);}}
        void moveText(float dx,float dy,float factor){
            if(!cues.isEmpty()){if(activeCue<0||activeCue>=cues.size())return;Timeline.Cue old=cues.get(activeCue);float x=Float.isFinite(old.x())?old.x():.5f,y=Float.isFinite(old.y())?old.y():VisualLayout.defaultY(old.position());Timeline.Cue next=new Timeline.Cue(old.start(),old.end(),old.text(),old.style(),old.position(),Math.round(VisualLayout.clamp(old.size()*factor,28,96)),VisualLayout.clamp(x+dx,0,1),VisualLayout.clamp(y+dy,0,1),old.font());cues.set(activeCue,next);if(linkedCue==old)linkedCue=next;
            }else if(!movingTextOnly()){textX=VisualLayout.clamp(textX+dx,0,1);textY=VisualLayout.clamp((Float.isFinite(textY)?textY:VisualLayout.defaultY(position.getSelectedItemPosition()))+dy,0,1);size.setProgress(Math.round(VisualLayout.clamp((28+size.getProgress())*factor,28,96))-28);sizeLabel.setText("Tamaño del texto: "+(28+size.getProgress()));}
        }
        boolean editRectangle(MotionEvent e,float x,float y){
            float nx=x/512,ny=y/512;
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    if(mask==null)return false;
                    rectangleAtDown=mask;rectangleOrigin=new RectangleGeometry.Box(mask.left(),mask.top(),mask.right(),mask.bottom());
                    rectangleHandle=RectangleGeometry.hit(rectangleOrigin,nx,ny,dp(20)/(float)getWidth());
                    if(rectangleHandle==RectangleGeometry.NONE)return false;
                    pauseSource();getParent().requestDisallowInterceptTouchEvent(true);rectangleDownX=nx;rectangleDownY=ny;return true;
                case MotionEvent.ACTION_MOVE:
                    if(rectangleAtDown==null)return false;
                    RectangleGeometry.Box b=RectangleGeometry.drag(rectangleOrigin,rectangleHandle,nx-rectangleDownX,ny-rectangleDownY);
                    mask=new Timeline.Mask(b.left(),b.top(),b.right(),b.bottom(),rectangleAtDown.mode());invalidate();return true;
                case MotionEvent.ACTION_UP:
                    if(rectangleAtDown==null)return false;
                    Timeline.Mask edited=mask;mask=rectangleAtDown;
                    if(!edited.equals(mask)){rememberGesture();mask=edited;invalidatePreview();}
                    rectangleAtDown=null;getParent().requestDisallowInterceptTouchEvent(false);performClick();invalidate();return true;
                case MotionEvent.ACTION_CANCEL:
                    if(rectangleAtDown==null)return false;mask=rectangleAtDown;rectangleAtDown=null;getParent().requestDisallowInterceptTouchEvent(false);invalidate();return true;
                default:return rectangleAtDown!=null;
            }
        }
        float layerDownX,layerDownY,layerDownScale;KeyframeMotion.Path layerDownKeys;
        boolean editLayer(MotionEvent e,float x,float y){
            LayerStack.Layer l=layerPanel.selected;if(l==null||!l.visible)return false;
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:if(l.tracking!=null&&LayerStack.facePose(l,layerPanel.time(),layerPanel.context())==null){layerPanel.toast("Buscá un instante donde el rostro sea visible.");return false;}pauseSource();getParent().requestDisallowInterceptTouchEvent(true);lastX=x;lastY=y;dist=0;gesture=true;layerPanel.freezeMoment();layerDownKeys=l.keys;layerDownX=l.x;layerDownY=l.y;layerDownScale=l.scale;return true;
                case MotionEvent.ACTION_POINTER_DOWN:if(e.getPointerCount()>1)dist=distance(e);return true;
                case MotionEvent.ACTION_MOVE:if(!gesture)return true;if(e.getPointerCount()>1){float d=distance(e);if(dist>2&&d>2)layerPanel.drag(0,0,d/dist);dist=d;}else if(dist==0)layerPanel.drag((x-lastX)/512,(y-lastY)/512,1);lastX=x;lastY=y;return true;
                case MotionEvent.ACTION_POINTER_UP:dist=-1;return true;
                case MotionEvent.ACTION_CANCEL:l.keys=layerDownKeys;l.x=layerDownX;l.y=layerDownY;l.scale=layerDownScale;layerPanel.sync();invalidate();gesture=false;getParent().requestDisallowInterceptTouchEvent(false);return true;
                case MotionEvent.ACTION_UP:gesture=false;getParent().requestDisallowInterceptTouchEvent(false);layerPanel.change();performClick();return true;
                default:return true;
            }
        }
        @Override public boolean onTouchEvent(MotionEvent event){if(!ready||working||cutting||getWidth()==0)return false;float x=coord(event.getX()),y=coord(event.getY());
            if(visualMode==3)return editRectangle(event,x,y);
            if(visualMode==4)return editLayer(event,x,y);
            switch(event.getActionMasked()){
                case MotionEvent.ACTION_DOWN:if(visualMode==1&&movingTextOnly()&&visualCue()<0){if(tools!=null)tools.show("Texto");visualInfo.setText("Agregá una frase o buscá un instante donde aparezca.");return false;}pauseSource();getParent().requestDisallowInterceptTouchEvent(true);rememberGesture();activeCue=visualCue();lastX=x;lastY=y;dist=0;gesture=true;if(visualMode==2){path.clear();addPoint(x,y);}invalidate();return true;
                case MotionEvent.ACTION_POINTER_DOWN:if(event.getPointerCount()>1)dist=distance(event);return true;
                case MotionEvent.ACTION_MOVE:if(!gesture)return true;
                    if(visualMode==2){addPoint(x,y);invalidate();return true;}
                    if(event.getPointerCount()>1){float d=distance(event);if(dist>2&&d>2){float factor=d/dist;if(visualMode==0){float fx=coord((event.getX(0)+event.getX(1))/2)/512,fy=coord((event.getY(0)+event.getY(1))/2)/512;float next=VisualLayout.clamp(visualZoom*factor,.25f,6f);float ratio=next/visualZoom;visualX=VisualLayout.clamp(fx+(visualX-fx)*ratio,-1,2);visualY=VisualLayout.clamp(fy+(visualY-fy)*ratio,-1,2);visualZoom=next;}else moveText(0,0,factor);}dist=d;
                    }else if(dist==0){float dx=(x-lastX)/512,dy=(y-lastY)/512;if(visualMode==0){visualX=VisualLayout.clamp(visualX+dx,-1,2);visualY=VisualLayout.clamp(visualY+dy,-1,2);}else moveText(dx,dy,1);}
                    lastX=x;lastY=y;invalidate();return true;
                case MotionEvent.ACTION_POINTER_UP:dist=-1;return true;
                case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:
                    getParent().requestDisallowInterceptTouchEvent(false);if(visualMode==2&&event.getActionMasked()==MotionEvent.ACTION_UP&&path.size()>=12){contour=new float[path.size()];for(int i=0;i<contour.length;i++)contour[i]=path.get(i);setVisualMode(0);visualInfo.setText("Recorte aplicado · mové o pellizcá la figura");}path.clear();gesture=false;refreshTimeline();invalidatePreview();performClick();return true;
                default:return true;
            }
        }
        @Override public boolean performClick(){super.performClick();return true;}
    }
    final class Checker extends Drawable{
        final Paint p=new Paint();
        @Override public void draw(Canvas c){Rect r=getBounds();int tile=dp(12);for(int y=r.top;y<r.bottom;y+=tile)for(int x=r.left;x<r.right;x+=tile){p.setColor((((x-r.left)/tile+(y-r.top)/tile)&1)==0?0xff4c3859:0xff34263e);c.drawRect(x,y,Math.min(x+tile,r.right),Math.min(y+tile,r.bottom),p);}}
        @Override public void setAlpha(int a){}@Override public void setColorFilter(ColorFilter cf){}@Override public int getOpacity(){return PixelFormat.OPAQUE;}
    }
}


