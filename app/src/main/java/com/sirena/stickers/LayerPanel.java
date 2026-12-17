package com.sirena.stickers;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.util.*;

/** UI controller for independent overlay layers in the existing media editor. */
final class LayerPanel {
    static final int PICK=451;
    final EditorActivity a;final LinearLayout panel,list,details;
    final ArrayList<LayerStack.Layer> layers=new ArrayList<>();final File session;
    LayerStack.Layer selected;SeekBar scale,rotation,opacity,time;TextView scaleLabel,rotationLabel,opacityLabel,timeLabel,keyLabel;Button add,keyRemove;LinearLayout keyChips;String keyTimes="";
    int previewMs=-1;long lastKeyLimitHint;boolean syncing=false;FaceTracking.Analysis analysisCache;
    LayerPanel(EditorActivity a,LinearLayout root){
        this.a=a;session=new File(a.getCacheDir(),"layers-"+UUID.randomUUID());panel=a.panel(root,"Capas");
        panel.addView(a.label("Superponé imágenes, videos, stickers o textos. La imagen original queda debajo.",13,Brand.MUTED));
        a.space(panel,8);add=a.btn("+ Agregar capa",v->choose());Brand.action(add,Brand.CYAN,Brand.INK);a.button(panel,add);
        list=new LinearLayout(a);list.setOrientation(LinearLayout.VERTICAL);panel.addView(list);
        details=new LinearLayout(a);details.setOrientation(LinearLayout.VERTICAL);panel.addView(details);render();
    }
    boolean idle(){return a.ready&&!a.working&&!a.cutting&&!a.recording&&!a.isDestroyed();}
    int longest(){return LayerStack.longest(layers);}
    List<LayerStack.Layer> snapshot(){return LayerStack.snapshot(layers);}
    void change(){if(time!=null){syncing=true;time.setMax(Math.max(1,a.finalDuration()-1));if(previewMs>=0){previewMs=Math.min(previewMs,time.getMax());time.setProgress(previewMs);}syncing=false;}a.refreshTimeline();a.refreshAudio();a.invalidatePreview();keysChanged();}
    void select(LayerStack.Layer l){selected=l;a.setVisualMode(4);render();if(a.visual!=null)a.visual.invalidate();}
    void enter(){if(selected==null&&!layers.isEmpty())selected=layers.get(layers.size()-1);if(selected!=null)a.setVisualMode(4);render();}
    void leave(){previewMs=-1;if(a.visualMode==4)a.setVisualMode(0);}
    int time(){if(previewMs>=0)return previewMs;return a.total>=200?Math.max(0,Math.round((a.visualTime-a.start.getProgress())/a.speedValue())):0;}
    LayerStack.TrackContext context(){
        int start=a.total>=200?a.start.getProgress():0,duration=a.total>=200?a.span.getProgress()+200:2500;
        return new LayerStack.TrackContext(a.visualSpec(),start,duration,a.speedValue(),a.total>=200?a.visualTime:-1);
    }
    void scrollToCanvas(){android.view.ViewParent parent=panel.getParent();while(parent!=null&&!(parent instanceof ScrollView))parent=parent.getParent();if(parent instanceof ScrollView scroll)scroll.smoothScrollTo(0,0);}
    void choose(){
        if(!idle())return;if(layers.size()>=LayerStack.MAX_LAYERS){toast("Máximo cinco capas adicionales.");return;}
        new BrandDialog(a).setTitle("Agregar capa").setItems(new String[]{"Foto o video del celular","Sticker de mi biblioteca","Texto independiente"},(d,i)->{
            if(i==2){editText(null);return;}if(LayerStack.mediaCount(layers)>=LayerStack.MAX_MEDIA_LAYERS){toast("Máximo tres capas de imagen o video.");return;}
            if(i==1)chooseSticker();else{
                Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/*","video/*"});
                try{a.startActivityForResult(intent,PICK);}catch(Exception ex){toast("No se pudo abrir la galería.");}
            }
        }).setNegativeButton("Cancelar",null).show();
    }
    void chooseSticker(){
        List<SingleStore.Item> items=SingleStore.list(a);if(items.isEmpty()){toast("Todavía no tenés stickers guardados.");return;}
        LinearLayout outer=new LinearLayout(a);outer.setOrientation(LinearLayout.VERTICAL);outer.setPadding(a.dp(12),0,a.dp(12),a.dp(8));
        EditText search=new EditText(a);Brand.field(search);search.setSingleLine(true);search.setHint("Buscar sticker…");outer.addView(search,ToolSections.spaced(a,0,8));
        ScrollView scroll=new ScrollView(a);LinearLayout rows=new LinearLayout(a);rows.setOrientation(LinearLayout.VERTICAL);scroll.addView(rows);outer.addView(scroll,new LinearLayout.LayoutParams(-1,a.dp(Math.max(150,Math.min(360,a.getResources().getConfiguration().screenHeightDp-290)))));
        final AlertDialog[] dialog=new AlertDialog[1];int[] limit={30};Runnable[] refresh=new Runnable[1];
        refresh[0]=()->{
            rows.removeAllViews();int shown=0,total=0;String query=LibraryFilter.normalize(search.getText().toString());
            for(SingleStore.Item item:items)if(LibraryFilter.normalize(item.name()).contains(query)){
                total++;if(shown>=limit[0])continue;shown++;
                LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(a.dp(8),a.dp(8),a.dp(8),a.dp(8));row.setBackground(Brand.touch(a,Brand.CARD,0xff513768,12));
                ImageView img=StickerGallery.thumbnail(a,SingleStore.file(a,item.id()));row.addView(img,new LinearLayout.LayoutParams(a.dp(64),a.dp(64)));
                TextView name=a.label(item.name()+"\n"+StickerGallery.type(a,item),14,Brand.WHITE);name.setMaxLines(3);name.setPadding(a.dp(10),0,0,0);row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
                row.setContentDescription("Agregar "+item.name());row.setOnClickListener(v->{dialog[0].dismiss();importMedia(Uri.fromFile(SingleStore.file(a,item.id())),item.name(),false);});rows.addView(row,ToolSections.spaced(a,0,7));
            }
            if(shown==0)rows.addView(a.label("No hay coincidencias.",14,Brand.MUTED));
            if(shown<total)a.button(rows,a.btn("Ver más",v->{limit[0]+=30;refresh[0].run();}));
        };
        search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int af){}public void onTextChanged(CharSequence s,int st,int b,int c){limit[0]=30;refresh[0].run();}public void afterTextChanged(android.text.Editable e){}});
        refresh[0].run();dialog[0]=new BrandDialog(a).setTitle("Elegí un sticker").setView(outer).setNegativeButton("Cerrar",null).show();
        if(dialog[0].getWindow()!=null)dialog[0].getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }
    void pick(Intent data){if(data==null||data.getData()==null||!idle())return;
        Uri uri=data.getData();String type=a.getContentResolver().getType(uri),name="Archivo";
        if(type!=null&&!type.startsWith("image/")&&!type.startsWith("video/")){toast("Elegí una imagen, GIF, WebP o video.");return;}
        try(android.database.Cursor c=a.getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst()&&!c.isNull(0))name=c.getString(0);}catch(Exception ignored){}
        String guessed=type==null?java.net.URLConnection.guessContentTypeFromName(name):type;importMedia(uri,name,guessed!=null&&guessed.startsWith("video/"));
    }
    void startBusy(){a.working=true;a.preview.setEnabled(false);a.save.setEnabled(false);a.pauseSource();a.clipPlayer.stop();a.stopSound();}
    void finishBusy(){a.working=false;a.preview.setEnabled(a.ready);a.save.setEnabled(a.hasPreview());}
    void importMedia(Uri uri,String title,boolean video){
        if(!idle()||layers.size()>=LayerStack.MAX_LAYERS||LayerStack.mediaCount(layers)>=LayerStack.MAX_MEDIA_LAYERS)return;
        startBusy();BrandDialog.Progress progress=new BrandDialog.Progress(a);progress.setMessage("Preparando capa…");progress.setCancelable(false);progress.show();
        a.worker.execute(()->{
            ArrayList<File> staged=new ArrayList<>();LayerStack.Layer l=null;String error=null;
            try{if(!session.isDirectory()&&!session.mkdirs())throw new IOException("No se pudo preparar la capa");
                String filename=DraftStore.copy(a,session,uri,"layer",video,false,staged);
                File file=new File(session,filename);l=LayerStack.readMedia(a,Uri.fromFile(file),title,video);l.sessionFile=file;
            }catch(Exception|OutOfMemoryError e){for(File f:staged)f.delete();error=e.getMessage();}
            final LayerStack.Layer value=l;final String issue=error;
            a.runOnUiThread(()->{if(a.isDestroyed()){if(value!=null)value.release();return;}progress.dismiss();finishBusy();
                if(value==null){toast(issue==null?"No se pudo abrir la capa.":issue);return;}
                layers.add(value);select(value);change();
            });
        });
    }
    void editText(LayerStack.Layer previous){
        if(!idle())return;
        LinearLayout box=new LinearLayout(a);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(a.dp(14),0,a.dp(14),a.dp(8));
        EditText field=a.field(box,"Escribí el texto…",previous==null?"":previous.text,140,true);
        Spinner color=a.choices(box,"Color",StickerText.STYLES);color.setSelection(previous==null?4:previous.style);
        Spinner font=FontCatalog.selector(a,box);font.setSelection(previous==null?0:previous.font);
        AlertDialog dialog=new BrandDialog(a).setTitle(previous==null?"Nueva capa de texto":"Editar texto de la capa").setView(box).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",null).show();
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(v->{
            String value=field.getText().toString().trim();if(value.isEmpty()){field.setError("Escribí un texto");return;}
            try{
                LayerStack.Layer l=LayerStack.words(value,color.getSelectedItemPosition(),font.getSelectedItemPosition());
                if(previous==null){if(layers.size()>=LayerStack.MAX_LAYERS){l.release();return;}layers.add(l);}
                else{int i=layers.indexOf(previous);if(i<0){l.release();return;}l.x=previous.x;l.y=previous.y;l.scale=previous.scale;l.rotation=previous.rotation;l.opacity=previous.opacity;l.visible=previous.visible;l.tracking=previous.tracking;l.keys=previous.keys;layers.set(i,l);}
                dialog.dismiss();select(l);change();if(previous!=null)previous.release();
            }catch(Exception e){field.setError(e.getMessage());}
        });
    }
    void render(){
        list.removeAllViews();details.removeAllViews();scale=rotation=opacity=time=null;keyLabel=null;keyChips=null;keyRemove=null;keyTimes="";
        if(add!=null)add.setEnabled(layers.size()<LayerStack.MAX_LAYERS);
        TextView count=a.label(layers.size()+" de "+LayerStack.MAX_LAYERS+" capas adicionales · Máx. "+LayerStack.MAX_MEDIA_LAYERS+" archivos visuales",12,Brand.MUTED);list.addView(count,ToolSections.spaced(a,0,8));
        for(int i=layers.size()-1;i>=0;i--){
            LayerStack.Layer l=layers.get(i);boolean active=l==selected;
            LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(a.dp(8),a.dp(8),a.dp(8),a.dp(8));
            row.setBackground(Brand.touch(a,Brand.INK,active?Brand.CYAN:0xff513768,12));
            ImageView img=new ImageView(a);img.setScaleType(ImageView.ScaleType.FIT_CENTER);img.setBackground(new StickerGallery.Checker(a));img.setImageBitmap(l.first());img.setAlpha(l.visible?1f:.4f);row.addView(img,new LinearLayout.LayoutParams(a.dp(44),a.dp(44)));
            LinearLayout words=new LinearLayout(a);words.setOrientation(LinearLayout.VERTICAL);words.setPadding(a.dp(8),0,a.dp(4),0);
            TextView title=a.label(l.title,14,Brand.WHITE);title.setMaxLines(1);title.setEllipsize(android.text.TextUtils.TruncateAt.END);words.addView(title);
            words.addView(a.label((l.isText()?"Texto":l.moving()?"Animado":"Imagen")+(l.tracking!=null?" · Sigue rostro":"")+(l.keys!=null?" · Animación propia":"")+(l.visible?"":" · Oculta"),11,Brand.MUTED));row.addView(words,new LinearLayout.LayoutParams(0,-2,1));
            Button vis=a.btn(l.visible?"Ocultar":"Mostrar",v->{if(!idle())return;l.visible=!l.visible;render();change();});Brand.action(vis,Brand.CARD,Brand.WHITE);vis.setTextSize(11);row.addView(vis,new LinearLayout.LayoutParams(-2,a.dp(40)));
            row.setOnClickListener(v->{if(idle())select(l);});row.setContentDescription("Editar capa "+l.title);list.addView(row,ToolSections.spaced(a,0,7));
        }
        TextView base=a.label("Capa base · original",13,Brand.MUTED);base.setPadding(a.dp(10),a.dp(8),a.dp(10),a.dp(8));base.setBackground(Brand.outline(a,Brand.INK,0xff513768,10));list.addView(base,ToolSections.spaced(a,0,8));
        if(selected==null){details.addView(a.label("Agregá una capa o elegí una de la lista.",13,Brand.MUTED));return;}
        LayerStack.Layer l=selected;details.addView(a.label("Ajustar capa seleccionada",16,Brand.CYAN));details.addView(a.label("Arrastrala o pellizcala en el lienzo. Lo que aparece arriba en la lista queda al frente.",12,Brand.MUTED));
        a.button(details,a.btn("Ver lienzo",v->scrollToCanvas()));
        details.addView(a.label("Animación personalizada",16,Brand.CYAN));
        if(l.keys==null){
            details.addView(a.label("Marcá momentos y mové la capa; la app anima el recorrido entre ellos.",12,Brand.MUTED));
            a.button(details,a.btn("Animar por momentos",v->{if(!idle())return;int duration=a.total>=200||a.motionId()!=0?a.finalDuration():Math.max(3000,longest());l.keys=KeyframeMotion.start(Math.max(200,duration),LayerStack.basePose(l));previewMs=0;render();seekMoment(0);change();}));
        }else{
            details.addView(a.label("Elegí un instante y cambiá posición, tamaño, giro u opacidad. Cada ajuste crea o actualiza un punto.",12,Brand.MUTED));
            keyLabel=a.label("",13,Brand.WHITE);details.addView(keyLabel,ToolSections.spaced(a,4,5));
            HorizontalScrollView keyScroll=new HorizontalScrollView(a);keyScroll.setHorizontalScrollBarEnabled(false);keyChips=new LinearLayout(a);keyScroll.addView(keyChips,new HorizontalScrollView.LayoutParams(-2,-2));details.addView(keyScroll,ToolSections.spaced(a,0,6));
            LinearLayout keysRow=new LinearLayout(a);Button mark=a.btn("+ Marcar punto",v->{if(!idle())return;setCurrent(l,current(l));keysChanged();change();});keyRemove=a.btn("Quitar punto",v->{if(!idle()||l.keys==null)return;int t=keyTime();if(l.keys.keys().size()>1&&l.keys.indexAt(t)>=0){l.keys=l.keys.remove(t);sync();keysChanged();change();}});
            for(Button b:new Button[]{mark,keyRemove}){b.setTextSize(12);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,a.dp(46),1);p.setMargins(a.dp(2),0,a.dp(2),0);keysRow.addView(b,p);}details.addView(keysRow,ToolSections.spaced(a,0,7));
            if(a.total<200&&a.motionId()==0)a.button(details,a.btn("Duración de animación · "+a.precise(l.keys.duration())+" s",v->chooseKeyDuration(l)));
            Button clear=a.btn("Quitar animación",v->{if(!idle())return;new BrandDialog(a).setTitle("Quitar animación").setMessage("La capa queda fija en el instante que estás viendo.").setNegativeButton("Cancelar",null).setPositiveButton("Quitar",(d,w)->{LayerStack.setBase(l,current(l));l.keys=null;render();change();}).show();});Brand.action(clear,Brand.INK,Brand.WHITE);a.button(details,clear);
        }
        if(l.isText())a.button(details,a.btn("Editar texto y estilo",v->editText(l)));
        else if(!l.moving())a.button(details,a.btn("Recortar / quitar fondo de capa",v->editLayerImage(l)));
        if(a.total>=200){
            a.space(details,5);details.addView(a.label("Seguimiento inteligente",16,Brand.CYAN));
            if(l.tracking==null){
                details.addView(a.label("Vinculá esta capa a una cara del video. Podés colocar otra cabeza, un emoji o un texto.",12,Brand.MUTED));
                Button track=a.btn("Seguir un rostro",v->chooseTracking(l));Brand.action(track,Brand.CYAN,Brand.INK);a.button(details,track);
            }else{
                boolean valid=l.tracking.path().covers(a.start.getProgress(),a.span.getProgress()+200);
                details.addView(a.label(valid?"Rostro vinculado · "+l.tracking.path().visible()+" de "+l.tracking.path().samples().size()+" cuadros. Se oculta cuando se pierde la cara.":"El tramo cambió. Volvé a analizar antes de generar.",13,valid?Brand.CYAN:Brand.PINK));
                CheckBox followSize=new CheckBox(a);Brand.toggle(followSize);followSize.setText("Acompañar tamaño");followSize.setChecked(l.tracking.followSize());details.addView(followSize);followSize.setOnCheckedChangeListener((b,checked)->{if(idle()&&l.tracking!=null){l.tracking=l.tracking.options(checked,l.tracking.followRotation());change();}});
                CheckBox followRotation=new CheckBox(a);Brand.toggle(followRotation);followRotation.setText("Acompañar giro");followRotation.setChecked(l.tracking.followRotation());details.addView(followRotation);followRotation.setOnCheckedChangeListener((b,checked)->{if(idle()&&l.tracking!=null){l.tracking=l.tracking.options(l.tracking.followSize(),checked);change();}});
                a.button(details,a.btn("Elegir rostro / reanalizar",v->chooseTracking(l)));
                Button unlink=a.btn("Quitar seguimiento",v->unlink(l));Brand.action(unlink,Brand.INK,Brand.WHITE);a.button(details,unlink);
            }
        }
        if(a.total>=200||a.motionId()!=0||longest()>0||l.keys!=null){
            timeLabel=a.label("Instante de capas: "+a.precise(Math.max(0,time()))+" s",13,Brand.MUTED);details.addView(timeLabel);
            time=new SeekBar(a);time.setMax(Math.max(1,a.finalDuration()-1));time.setProgress(Math.min(time.getMax(),Math.max(0,time())));Brand.slider(time);details.addView(time);
            time.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int ms,boolean user){if(!user||!idle())return;seekMoment(ms);}public void onStartTrackingTouch(SeekBar b){a.pauseSource();}public void onStopTrackingTouch(SeekBar b){}});
            details.addView(a.label(l.keys!=null?"Deslizá para elegir el momento que querés animar.":l.tracking!=null?"Deslizá para comprobar el seguimiento en distintos momentos. Arrastrá la capa para corregir su encaje.":"Las capas animadas se repiten dentro del tramo principal.",12,Brand.MUTED));
        }
        LinearLayout order=new LinearLayout(a);Button up=a.btn("↑ Subir",v->moveOrder(l,1)),down=a.btn("↓ Bajar",v->moveOrder(l,-1));
        int index=layers.indexOf(l);up.setEnabled(index<layers.size()-1);down.setEnabled(index>0);order.addView(up,new LinearLayout.LayoutParams(0,a.dp(44),1));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,a.dp(44),1);lp.setMarginStart(a.dp(8));order.addView(down,lp);details.addView(order,ToolSections.spaced(a,8,8));
        KeyframeMotion.Pose pose=current(l);
        scaleLabel=a.label("",14,Brand.WHITE);scale=slider(scaleLabel,196,Math.round(pose.scale()*100)-4,()->"Tamaño: "+Math.round(current(l).scale()*100)+"%",n->{KeyframeMotion.Pose p=current(l);setCurrent(l,new KeyframeMotion.Pose(p.x(),p.y(),(n+4)/100f,p.rotation(),p.opacity()));});
        rotationLabel=a.label("",14,Brand.WHITE);rotation=slider(rotationLabel,360,Math.round(pose.rotation())+180,()->"Giro: "+Math.round(current(l).rotation())+"°",n->{KeyframeMotion.Pose p=current(l);setCurrent(l,new KeyframeMotion.Pose(p.x(),p.y(),p.scale(),n-180,p.opacity()));});
        opacityLabel=a.label("",14,Brand.WHITE);opacity=slider(opacityLabel,100,Math.round(pose.opacity()),()->"Opacidad: "+Math.round(current(l).opacity())+"%",n->{KeyframeMotion.Pose p=current(l);setCurrent(l,new KeyframeMotion.Pose(p.x(),p.y(),p.scale(),p.rotation(),n));});
        a.button(details,a.btn("Centrar capa",v->{if(!idle())return;KeyframeMotion.Pose p=current(l);if(l.tracking!=null)setCurrent(l,new KeyframeMotion.Pose(l.tracking.reference().x(),l.tracking.reference().y(),p.scale(),l.tracking.reference().angle(),p.opacity()));else setCurrent(l,new KeyframeMotion.Pose(.5f,.5f,p.scale(),0,p.opacity()));sync();keysChanged();change();}));
        keysChanged();
        Button del=a.btn("Eliminar esta capa",v->{if(!idle())return;new BrandDialog(a).setTitle("Eliminar capa").setMessage("Se quita solo de esta composición. El archivo original se conserva.").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w)->{layers.remove(l);selected=layers.isEmpty()?null:layers.get(layers.size()-1);if(selected==null)a.setVisualMode(0);render();change();l.release();}).show();});Brand.action(del,Brand.INK,Brand.PINK);a.button(details,del);
        details.addView(a.label("El audio se elige en Sonido. Las capas adicionales aportan imagen, no audio.",12,Brand.MUTED));
    }
    SeekBar slider(TextView label,int max,int value,java.util.function.Supplier<String> caption,java.util.function.IntConsumer change){
        details.addView(label);SeekBar b=new SeekBar(a);b.setMax(max);b.setProgress(value);Brand.slider(b);details.addView(b);label.setText(caption.get());
        b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar bar,int p,boolean user){if(user&&idle()&&!syncing){change.accept(p);label.setText(caption.get());keysChanged();LayerPanel.this.change();}}public void onStartTrackingTouch(SeekBar bar){}public void onStopTrackingTouch(SeekBar bar){}});return b;
    }
    int keyTime(){return Math.max(0,Math.min(a.finalDuration()-1,time()));}
    KeyframeMotion.Pose current(LayerStack.Layer l){return LayerStack.localPose(l,keyTime());}
    void freezeMoment(){if(selected!=null&&selected.keys!=null&&previewMs<0)previewMs=keyTime();}
    void setCurrent(LayerStack.Layer l,KeyframeMotion.Pose p){
        if(l.keys==null){LayerStack.setBase(l,p);return;}
        freezeMoment();int t=keyTime();
        if(l.keys.indexAt(t)<0&&l.keys.keys().size()>=KeyframeMotion.MAX_KEYS){long now=android.os.SystemClock.elapsedRealtime();if(now-lastKeyLimitHint>1500){lastKeyLimitHint=now;toast("Máximo 16 puntos por capa. Quitá uno o elegí un punto existente.");}return;}
        l.keys=l.keys.put(t,p);
    }
    void seekMoment(int ms){
        previewMs=Math.max(0,Math.min(a.finalDuration()-1,ms));if(time!=null&&time.getProgress()!=previewMs){syncing=true;time.setProgress(previewMs);syncing=false;}
        if(timeLabel!=null)timeLabel.setText("Instante de capas: "+a.precise(previewMs)+" s");
        if(a.total>=200)a.showSourceAt(a.start.getProgress()+Math.round(previewMs*a.speedValue()));sync();keysChanged();if(a.visual!=null)a.visual.invalidate();
    }
    void keysChanged(){
        if(selected==null||selected.keys==null||keyLabel==null||keyChips==null)return;
        int at=keyTime();KeyframeMotion.Path path=selected.keys;keyLabel.setText(path.keys().size()+" / "+KeyframeMotion.MAX_KEYS+" puntos · "+(path.indexAt(at)>=0?"Punto en "+a.precise(at)+" s":"Entre puntos · "+a.precise(at)+" s"));if(keyRemove!=null)keyRemove.setEnabled(path.keys().size()>1&&path.indexAt(at)>=0);
        StringBuilder sig=new StringBuilder();for(KeyframeMotion.Key k:path.keys())sig.append(k.ms()).append(',');sig.append('/').append(path.indexAt(at));
        String fingerprint=sig.toString();if(fingerprint.equals(keyTimes))return;keyTimes=fingerprint;keyChips.removeAllViews();
        for(KeyframeMotion.Key k:path.keys()){
            Button b=a.btn("◆ "+a.precise(k.ms())+" s",v->{if(!idle())return;if(k.ms()<a.finalDuration())seekMoment(k.ms());else new BrandDialog(a).setTitle("Punto fuera del tramo").setMessage("Este punto está después del final del sticker. Podés alargar el tramo o quitarlo.").setNegativeButton("Conservar",null).setPositiveButton("Quitar",(d,w)->{if(selected!=null&&selected.keys!=null&&selected.keys.keys().size()>1){selected.keys=selected.keys.remove(k.ms());keysChanged();change();}}).show();});Brand.action(b,k.ms()==at?Brand.CYAN:Brand.CARD,k.ms()==at?Brand.INK:Brand.WHITE);b.setTextSize(12);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,a.dp(40));lp.setMarginEnd(a.dp(5));keyChips.addView(b,lp);
        }
    }
    void chooseKeyDuration(LayerStack.Layer l){
        if(!idle()||l.keys==null)return;String[] labels={"1 s","2 s","3 s","5 s","8 s","9,8 s"};int[] values={1000,2000,3000,5000,8000,9800};
        new BrandDialog(a).setTitle("Duración de la capa").setItems(labels,(d,i)->{if(!idle()||l.keys==null)return;int old=l.keys.duration();l.keys=l.keys.resize(values[i]);previewMs=Math.max(0,Math.min(values[i]-1,Math.round(Math.max(0,time())*(values[i]-1f)/Math.max(1,old-1))));render();change();}).setNegativeButton("Cancelar",null).show();
    }
    void sync(){if(selected==null||scale==null)return;KeyframeMotion.Pose p=current(selected);syncing=true;scale.setProgress(Math.round(p.scale()*100)-4);rotation.setProgress(Math.round(p.rotation())+180);opacity.setProgress(Math.round(p.opacity()));scaleLabel.setText("Tamaño: "+Math.round(p.scale()*100)+"%");rotationLabel.setText("Giro: "+Math.round(p.rotation())+"°");opacityLabel.setText("Opacidad: "+Math.round(p.opacity())+"%");syncing=false;}
    void moveOrder(LayerStack.Layer l,int step){if(!idle())return;int i=layers.indexOf(l);if(i<0||i+step<0||i+step>=layers.size())return;Collections.swap(layers,i,i+step);render();change();}
    void drag(float dx,float dy,float factor){
        if(selected==null||!selected.visible)return;
        if(selected.tracking!=null){
            LayerTracking tr=selected.tracking;FaceTrackMath.Pose face=LayerStack.facePose(selected,time(),context());if(face==null)return;
            float[] inverse=FaceTrackMath.inverseDrag(dx,dy,tr.reference(),face,tr.followSize(),tr.followRotation());dx=inverse[0];dy=inverse[1];
        }
        KeyframeMotion.Pose p=current(selected);setCurrent(selected,new KeyframeMotion.Pose(p.x()+dx,p.y()+dy,p.scale()*factor,p.rotation(),p.opacity()));sync();a.visual.invalidate();
    }
    void chooseTracking(LayerStack.Layer l){
        if(!idle()||a.total<200||!layers.contains(l))return;if(l.keys!=null){toast("Quitá la animación propia antes de vincular otro rostro. Después podés volver a animar la capa.");return;}
        int start=a.start.getProgress(),duration=a.span.getProgress()+200,wanted=Math.max(start,Math.min(start+duration-1,previewMs>=0?start+Math.round(previewMs*a.speedValue()):a.visualTime));
        if(analysisCache!=null&&analysisCache.start()==start&&analysisCache.duration()==duration&&Math.abs(analysisCache.anchorMs()-wanted)<=350){pickFace(l,analysisCache);return;}
        final Uri source=a.uri;final boolean permitCache=a.motionCut==MotionCutout.Mode.NONE;
        startBusy();java.util.concurrent.atomic.AtomicBoolean stop=new java.util.concurrent.atomic.AtomicBoolean(false);
        BrandDialog.Progress progress=new BrandDialog.Progress(a);progress.setMessage("Preparando fotogramas para seguir rostros…");progress.setCancelable(false);progress.setButton(DialogInterface.BUTTON_NEGATIVE,"Cancelar",(dialog,w)->stop.set(true));progress.show();
        a.worker.execute(()->{
            FaceTracking.Analysis found=null;Workshop.Clip clip=null;boolean borrowed=false;String error=null;
            FrameCache.Key cacheKey=new FrameCache.Key(source,start,duration,MotionCutout.Mode.NONE);
            try{
                clip=a.renderCache.peek(cacheKey);borrowed=clip!=null;if(clip==null)clip=Workshop.decode(a,source,start,duration);
                found=FaceTracking.analyze(clip,start,duration,wanted,stop,(done,count)->a.runOnUiThread(()->{if(!a.isDestroyed()&&!stop.get())progress.setMessage("Siguiendo rostros · "+done+" / "+count);}));
                if(!borrowed&&permitCache&&!stop.get())borrowed=a.renderCache.put(cacheKey,clip);
            }catch(Exception|OutOfMemoryError ex){error=ex.getMessage()==null?"No se pudo analizar el video":ex.getMessage();}
            finally{if(!borrowed)Workshop.release(clip);}
            final FaceTracking.Analysis result=found;final String issue=error;
            a.runOnUiThread(()->{
                if(a.isDestroyed()){if(result!=null)result.release();return;}
                progress.dismiss();finishBusy();
                if(stop.get()){if(result!=null)result.release();toast("Seguimiento cancelado.");return;}
                if(result==null){toast(issue==null?"No se encontró un rostro visible.":issue);return;}
                if(!layers.contains(l)||a.start.getProgress()!=start||a.span.getProgress()+200!=duration){result.release();toast("El tramo cambió. Volvé a analizarlo.");return;}
                if(analysisCache!=null)analysisCache.release();analysisCache=result;pickFace(l,result);
            });
        });
    }
    void pickFace(LayerStack.Layer l,FaceTracking.Analysis analysis){
        if(!idle()||!layers.contains(l))return;
        FacePickerView.show(a,analysis,index->{
            if(!idle()||!layers.contains(l))return;
            FaceTrackMath.Path path=analysis.select(index);
            if(path.visible()<2){toast("La cara se detectó en muy pocos cuadros. Probá otro rostro o un tramo más claro.");return;}
            FaceTrackMath.Pose ref=LayerTracking.project(path,path.at(analysis.anchorMs()),a.visualSpec());
            if(ref==null||ref.size()<.008f){toast("No se pudo vincular ese rostro.");return;}
            l.tracking=new LayerTracking(path,ref,true,true);
            l.x=LayerStack.clamp(ref.x(),-.5f,1.5f);l.y=LayerStack.clamp(ref.y()-.08f*ref.size(),-.5f,1.5f);
            l.scale=LayerStack.clamp(ref.size()*1.35f,.04f,2f);l.rotation=FaceTrackMath.angle(ref.angle());
            previewMs=Math.max(0,Math.round((analysis.anchorMs()-a.start.getProgress())/a.speedValue()));
            Bitmap still=analysis.thumbnail().copy(Bitmap.Config.ARGB_8888,false);if(still!=null)a.setVisualFrame(still,analysis.anchorMs());
            a.showSourceAt(analysis.anchorMs());select(l);change();scrollToCanvas();
            toast("Rostro vinculado. Ajustá la cabeza sobre la cara y probá otros instantes.");
        });
    }
    void unlink(LayerStack.Layer l){
        if(!idle()||l.tracking==null)return;if(l.keys!=null){toast("Quitá primero la animación propia para desvincular el rostro.");return;}
        FaceTrackMath.Transform v=LayerStack.pose(l,time(),context());
        if(v!=null){l.x=LayerStack.clamp(v.x(),-.5f,1.5f);l.y=LayerStack.clamp(v.y(),-.5f,1.5f);l.scale=LayerStack.clamp(v.scale(),.04f,2f);l.rotation=v.rotation();}
        l.tracking=null;render();change();
    }
    void editLayerImage(LayerStack.Layer l){
        if(!idle()||l.isText()||l.moving()||l.first()==null)return;
        new BrandDialog(a).setTitle("Editar imagen de la capa").setItems(new String[]{"Recortar a mano","Quitar fondo · persona","Quitar fondo · objeto","Ajustar a la transparencia"},(dialog,index)->{
            if(index==0)LayerCropView.show(a,l.first(),r->prepareImageLayer(l,r,null,false));
            else if(index==1)prepareImageLayer(l,null,MotionCutout.Mode.PERSON,true);
            else if(index==2)prepareImageLayer(l,null,MotionCutout.Mode.SUBJECT,true);
            else prepareImageLayer(l,null,null,true);
        }).setNegativeButton("Cancelar",null).show();
    }
    void prepareImageLayer(LayerStack.Layer old,Rect region,MotionCutout.Mode mode,boolean trim){
        if(!idle()||!layers.contains(old))return;startBusy();
        BrandDialog.Progress progress=new BrandDialog.Progress(a);progress.setMessage(mode==null?"Recortando capa…":"Separando el fondo de la capa…");progress.setCancelable(false);progress.show();
        Bitmap original=old.first();
        a.worker.execute(()->{
            Bitmap bitmap=null;File dest=null;LayerStack.Layer updated=null;String error=null;
            try{
                if(!session.isDirectory()&&!session.mkdirs())throw new IOException("No se pudo preparar la capa");
                if(region!=null){bitmap=Bitmap.createBitmap(original,region.left,region.top,region.width(),region.height());if(bitmap==original)bitmap=original.copy(Bitmap.Config.ARGB_8888,false);}
                else if(mode!=null){try(MotionCutout engine=new MotionCutout(mode)){bitmap=engine.cut(original);}}
                else bitmap=original.copy(Bitmap.Config.ARGB_8888,false);
                if(bitmap==null)throw new IOException("No se pudo preparar la figura");
                Rect bounds=Workshop.bounds(bitmap);if(bounds.isEmpty())throw new IOException("No quedó ninguna figura visible.");
                if(trim){bounds.inset(-2,-2);bounds.intersect(0,0,bitmap.getWidth(),bitmap.getHeight());Bitmap cropped=Bitmap.createBitmap(bitmap,bounds.left,bounds.top,bounds.width(),bounds.height());if(cropped!=bitmap){bitmap.recycle();bitmap=cropped;}}
                dest=new File(session,"layer-"+UUID.randomUUID().toString().replace("-","")+".png");
                try(FileOutputStream out=new FileOutputStream(dest)){if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("No se pudo guardar el recorte");out.getFD().sync();}
                updated=new LayerStack.Layer(old.id,old.title,old.text,Uri.fromFile(dest),false,Collections.singletonList(new Workshop.Frame(bitmap,100)));
                updated.x=old.x;updated.y=old.y;updated.scale=old.scale;updated.rotation=old.rotation;updated.opacity=old.opacity;updated.visible=old.visible;updated.tracking=old.tracking;updated.keys=old.keys;updated.style=old.style;updated.font=old.font;updated.sessionFile=dest;bitmap=null;dest=null;
            }catch(Exception|OutOfMemoryError ex){error=ex.getMessage()==null?"No se pudo editar esta capa":ex.getMessage();}
            finally{if(bitmap!=null&&bitmap!=original)bitmap.recycle();if(dest!=null)dest.delete();}
            final LayerStack.Layer result=updated;final String issue=error;
            a.runOnUiThread(()->{
                if(a.isDestroyed()){if(result!=null)result.release();return;}progress.dismiss();finishBusy();
                if(result==null){toast(issue);return;}int pos=layers.indexOf(old);if(pos<0){result.release();return;}
                layers.set(pos,result);select(result);change();old.release();toast("Capa editada. El archivo original no se modificó.");
            });
        });
    }
    void restore(DraftStore.Draft d){
        JSONArray array=d.state().optJSONArray("layers");if(array==null||array.length()==0)return;
        startBusy();BrandDialog.Progress progress=new BrandDialog.Progress(a);progress.setMessage("Recuperando capas del borrador…");progress.setCancelable(false);progress.show();
        a.worker.execute(()->{ArrayList<LayerStack.Layer> restored=new ArrayList<>();String error=null;
            try{if(array.length()>LayerStack.MAX_LAYERS)throw new IOException("Demasiadas capas");for(int i=0;i<array.length();i++){
                JSONObject j=array.getJSONObject(i);String asset=j.optString("asset","");LayerStack.Layer l;
                if(asset.isEmpty())l=LayerStack.words(j.getString("text"),j.optInt("style",4),j.optInt("font"));
                else{File f=DraftStore.layerAsset(a,d,asset);l=LayerStack.readMedia(a,Uri.fromFile(f),j.optString("title","Capa"),j.optBoolean("video"));}
                l.restore(j);restored.add(l);
            }if(LayerStack.mediaCount(restored)>LayerStack.MAX_MEDIA_LAYERS)throw new IOException("Demasiadas capas visuales");
            }catch(Exception|OutOfMemoryError ex){for(LayerStack.Layer l:restored)l.release();restored.clear();error=ex.getMessage()==null?"No se pudieron recuperar las capas":ex.getMessage();}
            final String issue=error;
            a.runOnUiThread(()->{if(a.isDestroyed()){for(LayerStack.Layer l:restored)l.release();return;}progress.dismiss();finishBusy();
                if(issue!=null){new BrandDialog(a).setTitle("No se pudo abrir el proyecto").setMessage(issue+". Se conserva el borrador original.").setPositiveButton("Cerrar",(dialog,w)->a.finish()).setCancelable(false).show();return;}
                layers.addAll(restored);selected=layers.get(layers.size()-1);render();change();a.tools.show("Capas");enter();
            });
        });
    }
    void dispose(){
        // A worker may still be drawing a snapshot during Activity destruction. Never recycle
        // its bitmaps in that case; releasing references lets the GC free them safely.
        if(!a.working)for(LayerStack.Layer l:layers)l.release();layers.clear();selected=null;
        if(!a.working)PackStore.remove(session);
        if(analysisCache!=null){analysisCache.release();analysisCache=null;}
    }
    void toast(String s){Toast.makeText(a,s,Toast.LENGTH_LONG).show();}
}
