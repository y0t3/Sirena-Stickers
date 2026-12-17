package com.sirena.stickers;
import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.*;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    final int BG=Brand.BG,CARD=Brand.CARD,PINK=Brand.PINK,WHITE=Brand.WHITE,MUTED=Brand.MUTED;
    int page=0; boolean launching=false;String cameraPath;
    String pendingWhatsApp,pendingPack;int pendingSounds;
    LinearLayout content; String pendingName; boolean busy=false; String exportId;
    int workshopStart=0,workshopDuration=2500; boolean workshopGreen=false; String singleExportId;
    final java.util.concurrent.ExecutorService io=Executors.newSingleThreadExecutor();
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle state){super.onCreate(state);if(state!=null){page=state.getInt("page",0);cameraPath=state.getString("cameraPath");pendingWhatsApp=state.getString("waPkg");pendingPack=state.getString("waPack");pendingSounds=state.getInt("waSounds");pendingName=state.getString("name");exportId=state.getString("exportId");workshopStart=state.getInt("wsStart");workshopDuration=state.getInt("wsDuration",2500);workshopGreen=state.getBoolean("wsGreen");singleExportId=state.getString("singleExportId");}if(state==null&&Intent.ACTION_MAIN.equals(getIntent().getAction()))showSplash();else render();if(state==null&&Intent.ACTION_SEND.equals(getIntent().getAction())){Object shared=getIntent().getParcelableExtra(Intent.EXTRA_STREAM);if(shared instanceof Uri u&&"content".equals(u.getScheme()))openEditor(u,"");else{CharSequence value=getIntent().getCharSequenceExtra(Intent.EXTRA_TEXT);if(value!=null)linkDialog(value.toString());}}}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("page",page);b.putString("cameraPath",cameraPath);b.putString("waPkg",pendingWhatsApp);b.putString("waPack",pendingPack);b.putInt("waSounds",pendingSounds);b.putString("name",pendingName);b.putString("exportId",exportId);b.putInt("wsStart",workshopStart);b.putInt("wsDuration",workshopDuration);b.putBoolean("wsGreen",workshopGreen);b.putString("singleExportId",singleExportId);}
    TextView text(String s,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(s);Brand.type(v,size,bold&&size>=20);v.setTextColor(color);if(bold&&size<20)v.setTypeface(Brand.BOLD);return v;}
    GradientDrawable bg(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(16));return d;}
    Button button(String label, View.OnClickListener listener){Button b=new Button(this);b.setText(label);Brand.action(b,Brand.VIOLET,WHITE);b.setOnClickListener(listener);return b;}
    void showSplash(){
        launching=true;FrameLayout cover=Brand.fixed(this,Brand.artwork(this,true));setContentView(cover);
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->{if(!isDestroyed()&&!isFinishing()){launching=false;render();}},650);
    }
    void render(){
        LinearLayout shell=new LinearLayout(this);shell.setOrientation(LinearLayout.VERTICAL);shell.setBackgroundColor(Color.TRANSPARENT);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);scroll.setBackgroundColor(Color.TRANSPARENT);
        content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(16),dp(15),dp(16),dp(18));scroll.addView(content);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout nav=new LinearLayout(this);nav.setPadding(dp(7),dp(8),dp(7),dp(8));nav.setBackgroundColor(CARD);String[] titles={"Crear","Mis stickers","Packs"};
        for(int i=0;i<titles.length;i++){final int dest=i;Button tab=button(titles[i],v->{if(!busy&&page!=dest){page=dest;render();}});Brand.action(tab,page==i?Brand.YELLOW:CARD,page==i?Brand.INK:WHITE);tab.setTextSize(12);tab.setCompoundDrawablePadding(dp(2));tab.setCompoundDrawablesWithIntrinsicBounds(null,Brand.glyph(this,titles[i],page==i?Brand.INK:Brand.CYAN,20),null,null);tab.setSelected(page==i);tab.setEnabled(!busy);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(58),1);lp.setMargins(dp(3),0,dp(3),0);nav.addView(tab,lp);}
        shell.addView(nav,new LinearLayout.LayoutParams(-1,-2));setContentView(Brand.fixed(this,shell));
        if(page==0)renderCreate();else if(page==1)renderSingles();else renderPacks();if(busy){space(content,8);content.addView(text("Procesando…",13,Brand.CYAN,false));}
    }
    void heading(String title,String subtitle){content.addView(text(title,28,WHITE,true));if(!subtitle.isEmpty())content.addView(text(subtitle,14,MUTED,false));space(content,12);}
    void fullButton(String title,int color,int ink,View.OnClickListener click){Button b=button(title,click);Brand.action(b,color,ink);b.setEnabled(!busy);content.addView(b,new LinearLayout.LayoutParams(-1,dp(50)));space(content,8);}
    void tile(LinearLayout row,String icon,String title,String subtitle,int color,View.OnClickListener click){
        LinearLayout tile=new LinearLayout(this);tile.setOrientation(LinearLayout.VERTICAL);tile.setPadding(dp(12),dp(12),dp(10),dp(12));tile.setGravity(Gravity.CENTER_VERTICAL);tile.setBackground(Brand.touch(this,CARD,color,16));ImageView glyph=new ImageView(this);glyph.setImageDrawable(Brand.glyph(this,title,color,28));glyph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);tile.addView(glyph,new LinearLayout.LayoutParams(dp(30),dp(30)));space(tile,5);tile.addView(text(title,18,WHITE,true));tile.addView(text(subtitle,12,MUTED,false));tile.setContentDescription(title+". "+subtitle);tile.setOnClickListener(click);tile.setEnabled(!busy);tile.setFocusable(true);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(122),1);lp.setMargins(dp(4),0,dp(4),0);row.addView(tile,lp);
    }
    static final int CAPTURE_PHOTO=106, CAPTURE_VIDEO=107;
    void chooseCamera(){
        if(busy)return;
        new BrandDialog(this).setTitle("Cámara")
            .setItems(new String[]{"Tomar foto","Grabar video"},(dialog,which)->captureCamera(which==1))
            .setNegativeButton("Cancelar",null).show();
    }
    void captureCamera(boolean video){
        if(busy)return;
        File file=null;
        try{
            File dir=new File(getCacheDir(),"camera");
            if(!dir.isDirectory()&&!dir.mkdirs())throw new java.io.IOException("No se pudo abrir la cámara");
            file=File.createTempFile(video?"video-":"photo-",video?".mp4":".jpg",dir);
            cameraPath=file.getAbsolutePath();
            Uri u=androidx.core.content.FileProvider.getUriForFile(this,getPackageName()+".camera",file);
            Intent capture=new Intent(video?android.provider.MediaStore.ACTION_VIDEO_CAPTURE:android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
                .putExtra(android.provider.MediaStore.EXTRA_OUTPUT,u)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            capture.setClipData(ClipData.newRawUri(video?"Video":"Foto",u));
            if(video)capture.putExtra(android.provider.MediaStore.EXTRA_VIDEO_QUALITY,1);
            startActivityForResult(capture,video?CAPTURE_VIDEO:CAPTURE_PHOTO);
        }catch(Exception ex){
            if(file!=null)file.delete();
            cameraPath=null;
            message("No se pudo abrir la cámara para "+(video?"grabar video":"tomar una foto")+".");
        }
    }
    void cameraResult(int request,int result,Intent data){
        boolean video=request==CAPTURE_VIDEO;
        File captured=cameraPath==null?null:new File(cameraPath);
        cameraPath=null;
        if(result!=RESULT_OK){if(captured!=null)captured.delete();return;}
        try{
            // Most camera apps write to EXTRA_OUTPUT. Some video cameras return their own URI.
            if(captured!=null&&captured.isFile()&&captured.length()>0){
                Uri uri=androidx.core.content.FileProvider.getUriForFile(this,getPackageName()+".camera",captured);
                openEditor(uri,video?"Video":"Foto");return;
            }
            if(captured!=null)captured.delete();
            Uri returned=data==null?null:data.getData();
            if(returned==null&&data!=null&&data.getClipData()!=null&&data.getClipData().getItemCount()==1)
                returned=data.getClipData().getItemAt(0).getUri();
            if(video&&returned!=null&&"content".equals(returned.getScheme())){
                // Confirm the returned media can be opened before sending it to the editor.
                try(java.io.InputStream stream=getContentResolver().openInputStream(returned)){
                    if(stream==null)throw new java.io.IOException();
                }
                openEditor(returned,"Video");return;
            }
            message(video?"La cámara no devolvió un video. Probá grabarlo nuevamente.":"No se pudo recuperar la foto. Probá de nuevo.");
        }catch(Exception ex){message("No se pudo abrir "+(video?"el video":"la foto")+" de la cámara.");}
    }
    void pickVideo(){new BrandDialog(this).setTitle("Elegí el archivo").setItems(new String[]{"Video MP4 / otros videos","GIF animado"},(d,i)->workshopOptions(i==0?"video/*":"image/gif")).setNegativeButton("Cancelar",null).show();}
    void renderCreate(){
        content.addView(Brand.artwork(this,false),new LinearLayout.LayoutParams(-1,-2));space(content,14);heading("¿Qué hacemos hoy?","Tu laboratorio de memes.");
        LinearLayout r=new LinearLayout(this);tile(r,"▧","Desde galería","Fotos, videos, GIF y stickers",Brand.CYAN,v->workshopOptions("*/*"));tile(r,"↗","Desde Internet","Navegador y enlaces",Brand.PINK,v->linkDialog(""));content.addView(r);space(content,8);
        LinearLayout r2=new LinearLayout(this);tile(r2,"📷","Cámara","Foto o video",Brand.YELLOW,v->chooseCamera());tile(r2,"T","Solo texto","Frases y memes",0xffb789ff,v->startActivity(new Intent(this,TextEditorActivity.class)));content.addView(r2);space(content,14);
        TextView footer=text("Y0sTick3r · by Guiy0t3 · v2.4.0",12,MUTED,false);footer.setGravity(Gravity.CENTER);content.addView(footer);
    }
    void renderSingles(){
        List<SingleStore.Item> singles=SingleStore.list(this);heading("Mis stickers",singles.size()+" creaciones · Tu colección personal");
        fullButton("＋ Armar un pack",Brand.YELLOW,Brand.INK,v->{if(singles.isEmpty()){message("Guardá un sticker para crear un pack.");return;}chooseSingles();});
        fullButton("Mis audios",CARD,WHITE,v->startActivity(new Intent(this,AudioLibraryActivity.class)));
        if(!MotionStore.list(this).isEmpty())fullButton("Videos base guardados",CARD,WHITE,v->startActivity(new Intent(this,MotionLibraryActivity.class)));
        if(singles.isEmpty()){space(content,16);content.addView(text("Todavía no hay stickers. ¡Creá el primero!",16,MUTED,false));fullButton("Crear sticker",Brand.VIOLET,WHITE,v->{page=0;render();});return;}
        for(SingleStore.Item item:singles)addSingleCard(item);
    }
    void renderPacks(){
        List<PackStore.Pack> packs=PackStore.list(this);heading("Mis packs",packs.size()+" colecciones · Listas para WhatsApp");
        fullButton("＋ Crear pack",Brand.YELLOW,Brand.INK,v->{if(SingleStore.list(this).isEmpty()){message("Guardá un sticker para crear un pack.");return;}chooseSingles();});
        if(packs.isEmpty())content.addView(text("Tus packs aparecerán acá. Armá uno con tus stickers.",15,MUTED,false));for(PackStore.Pack p:packs)addCard(p);
        space(content,8);fullButton("Restaurar respaldo ZIP",CARD,WHITE,v->namePack());
    }
    void space(LinearLayout l,int height){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(height)));}
    void addCard(PackStore.Pack p){
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(14),dp(14),dp(14),dp(14));card.setBackground(bg(CARD));
        int sounds=PackStore.soundCount(this,p);card.addView(text(p.name(),20,WHITE,true));card.addView(text(p.count()+" stickers · "+(p.animated()?"Animados":"Estáticos")+(sounds>0?" · "+sounds+" con sonido":""),13,MUTED,false));space(card,10);
        for(int i=0;i<p.count();i+=3){
            LinearLayout row=new LinearLayout(this);for(int j=i;j<Math.min(i+3,p.count());j++){
                final int idx=j+1;ImageView v=new ImageView(this);v.setScaleType(ImageView.ScaleType.FIT_CENTER);try{File f=new File(PackStore.dir(this,p.id()),String.format(Locale.ROOT,"%02d.webp",idx));Drawable d=ImageDecoder.decodeDrawable(ImageDecoder.createSource(f));v.setImageDrawable(d);if(d instanceof AnimatedImageDrawable a)a.start();}catch(Exception ignored){}
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(104),1);lp.setMargins(dp(2),dp(2),dp(2),dp(2));row.addView(v,lp);
            }card.addView(row);
        }
        space(card,10);LinearLayout actions=new LinearLayout(this);
        Button addButton=button("Añadir / actualizar",v->add(p));Brand.action(addButton,Brand.CYAN,Brand.INK);addButton.setEnabled(!busy);actions.addView(addButton,new LinearLayout.LayoutParams(0,dp(48),1));
        Button more=button("⋯",v->packMenu(p,sounds));Brand.action(more,Brand.INK,WHITE);more.setContentDescription("Más opciones del pack "+p.name());more.setEnabled(!busy);LinearLayout.LayoutParams moreLp=new LinearLayout.LayoutParams(dp(52),dp(48));moreLp.setMarginStart(dp(6));actions.addView(more,moreLp);card.addView(actions);space(card,6);
        TextView status=text("Comprobando WhatsApp…",12,MUTED,false);card.addView(status);
        io.execute(()->{String result=statusText(p);runOnUiThread(()->{if(!isDestroyed()){status.setText(result);if(result.startsWith("Añadido"))addButton.setText("Actualizar / añadir");}});});
        content.addView(card);space(content,12);
    }
    void advancedPack(PackStore.Pack p,int sounds){
        ArrayList<String> labels=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();labels.add("Crear copia XL");actions.add(()->optimizePack(p));
        if(sounds>0){labels.add("Crear copia sin sonido");actions.add(()->silentCopy(p));labels.add("Diagnóstico de audio");actions.add(()->soundTests(p));}
        new BrandDialog(this).setTitle("Opciones avanzadas").setItems(labels.toArray(new String[0]),(d,i)->actions.get(i).run()).setNegativeButton("Cerrar",null).show();
    }
    void packMenu(PackStore.Pack p,int sounds){
        ArrayList<String> labels=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
        labels.add("Guardar respaldo ZIP");actions.add(()->exportPack(p));labels.add("Opciones avanzadas");actions.add(()->advancedPack(p,sounds));
        labels.add("Eliminar pack");actions.add(()->checkDelete(p));new BrandDialog(this).setTitle(p.name()).setItems(labels.toArray(new String[0]),(d,i)->actions.get(i).run()).setNegativeButton("Cerrar",null).show();
    }
    String statusText(PackStore.Pack p){
        ArrayList<String> found=new ArrayList<>();boolean unknown=false;
        for(String pkg:WhatsAppStatus.PACKAGES){int result=WhatsAppStatus.check(this,p.id(),pkg);if(result==1)found.add(WhatsAppStatus.label(pkg));if(result==-1)unknown=true;}
        if(!found.isEmpty())return "Añadido en "+String.join(" y ",found)+" · revisión local "+p.version()+(p.version()>1?" · verificá actualización en WhatsApp":"")+(unknown?" · otro estado sin verificar":"");
        return unknown?"Estado de WhatsApp no disponible":"No aparece añadido en WhatsApp";
    }
    @Override protected void onResume(){super.onResume();if(content!=null&&!busy&&!launching)render();}
    void checkDelete(PackStore.Pack p){
        if(busy)return;busy=true;render();
        io.execute(()->{ArrayList<String> open=new ArrayList<>();boolean uncertain=false;
            for(String pkg:WhatsAppStatus.PACKAGES){int result=WhatsAppStatus.check(this,p.id(),pkg);if(result==1||result==-1)open.add(pkg);if(result==-1)uncertain=true;}
            final boolean unknown=uncertain;runOnUiThread(()->{busy=false;if(isDestroyed())return;render();
                AlertDialog.Builder d=new BrandDialog(this).setTitle("Eliminar "+p.name());
                if(open.isEmpty())d.setMessage("Se borrará esta colección de Y0sTick3r. Podés volver a importarla desde su ZIP.").setPositiveButton("Eliminar", (x,y)->deleteLocal(p));
                else {
                    String where=String.join(" y ",open.stream().map(WhatsAppStatus::label).toArray(String[]::new));
                    d.setMessage((unknown?"No pudimos confirmar todo el estado. ":"")+"Para quitar el pack de "+where+", abrí una conversación, entrá en stickers, tocá + / Mis stickers y eliminá la colección. Volvé a Y0sTick3r y tocá Eliminar nuevamente. Si lo borrás solo de Y0sTick3r, WhatsApp podría conservar una copia.")
                    .setPositiveButton("Abrir WhatsApp",(x,y)->openWhatsApp(open))
                    .setNeutralButton("Solo de Y0sTick3r",(x,y)->new BrandDialog(this).setTitle("¿Eliminar solo de Y0sTick3r?").setMessage("El pack puede seguir en WhatsApp. No se borrarán mensajes ni chats.").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(z,w)->deleteLocal(p)).show());
                }
                d.setNegativeButton("Cancelar",null).show();
            });
        });
    }
    void openWhatsApp(List<String> apps){
        if(apps.size()>1){String[] names=apps.stream().map(WhatsAppStatus::label).toArray(String[]::new);new BrandDialog(this).setTitle("¿Cuál WhatsApp?").setItems(names,(d,i)->openWhatsApp(Collections.singletonList(apps.get(i)))).show();return;}
        Intent launch=getPackageManager().getLaunchIntentForPackage(apps.get(0));
        if(launch==null){message("Abrí WhatsApp desde el inicio del teléfono.");return;}startActivity(launch);
    }
    void deleteLocal(PackStore.Pack p){if(busy)return;busy=true;render();io.execute(()->{String msg;try{PackStore.deletePack(this,p.id());msg="Colección eliminada de Y0sTick3r.";}catch(Exception ex){msg=ex.getMessage();}finishTask(msg);});}
    void exportPack(PackStore.Pack p){exportId=p.id();Intent in=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/zip").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,p.name().replaceAll("[^a-zA-Z0-9 _-]","_")+".zip");startActivityForResult(in,103);}
    void finishTask(String msg){runOnUiThread(()->{busy=false;if(isDestroyed())return;if(msg!=null&&(msg.startsWith("Pack listo")||msg.startsWith("Pack actualizado")||msg.startsWith("Copia de prueba")||msg.startsWith("Copia sin sonido")||msg.startsWith("Copia XL")))page=2;render();message(msg==null?"No se pudo completar la operación":msg);});}
    void optimizePack(PackStore.Pack p){
        if(busy)return;new BrandDialog(this).setTitle("Crear copia XL").setMessage("Aprovecha el espacio de todos los cuadros sin cortar el movimiento. Conserva el pack original. Puede bajar algo la calidad para respetar el límite de WhatsApp.").setNegativeButton("Cancelar",null).setPositiveButton("Crear",(d,w)->{busy=true;render();io.execute(()->{String msg;try{Workshop.optimize(this,p);msg="Copia XL lista. El original no se modificó.";}catch(Exception e){msg=e.getMessage();}finishTask(msg);});}).show();
    }
    void addSingleCard(SingleStore.Item item){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(9),dp(9),dp(9),dp(9));row.setBackground(bg(CARD));
        ImageView img=new ImageView(this);img.setScaleType(ImageView.ScaleType.FIT_CENTER);img.setBackground(bg(Brand.INK));try{Drawable d=ImageDecoder.decodeDrawable(ImageDecoder.createSource(SingleStore.file(this,item.id())));img.setImageDrawable(d);if(d instanceof AnimatedImageDrawable a)a.start();}catch(Exception ignored){}row.addView(img,new LinearLayout.LayoutParams(dp(84),dp(84)));
        LinearLayout info=new LinearLayout(this);info.setOrientation(LinearLayout.VERTICAL);info.setPadding(dp(10),0,dp(4),0);TextView title=text(item.name(),16,WHITE,true);title.setMaxLines(2);info.addView(title);info.addView(text((item.animated()?"Animado":"Estático")+(SingleStore.soundFile(this,item.id()).isFile()?" · Con audio":""),12,MUTED,false));space(info,6);
        Button send=button("Añadir a WhatsApp",v->addSingle(item));Brand.action(send,Brand.CYAN,Brand.INK);send.setEnabled(!busy);info.addView(send,new LinearLayout.LayoutParams(-1,dp(38)));Button edit=button("Editar copia",v->editSingle(item));edit.setEnabled(!busy);info.addView(edit,new LinearLayout.LayoutParams(-1,dp(36)));row.addView(info,new LinearLayout.LayoutParams(0,-2,1));
        Button menu=button("⋯",v->singleMenu(item));Brand.action(menu,Brand.INK,WHITE);menu.setContentDescription("Opciones de "+item.name());menu.setEnabled(!busy);row.addView(menu,new LinearLayout.LayoutParams(dp(44),dp(44)));content.addView(row);space(content,8);
    }
    void addSingle(SingleStore.Item item){
        if(busy)return;
        for(PackStore.Pack p:PackStore.list(this))if(p.id().equals(item.id())){add(p);return;}
        EditText name=new EditText(this);Brand.field(name);name.setSingleLine(true);name.setText(item.name());name.selectAll();name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(128)});
        new BrandDialog(this).setTitle("Añadir sticker a WhatsApp").setMessage("Crearemos un pack con este único sticker. WhatsApp podría exigir tres; si lo rechaza, el pack quedará guardado para ampliarlo después.").setView(name).setNegativeButton("Cancelar",null).setPositiveButton("Añadir",(d,w)->{
            String n=name.getText().toString().trim();final String title=n.isEmpty()?"Mi sticker":n;
            busy=true;render();io.execute(()->{try{PackStore.Pack pack=SingleStore.createPack(this,title,Collections.singletonList(item));runOnUiThread(()->{if(isDestroyed())return;busy=false;page=2;render();add(pack);});}catch(Exception ex){finishTask(ex.getMessage());}});
        }).show();
    }
    void editSingle(SingleStore.Item item){startActivity(new Intent(this,EditorActivity.class).putExtra("single_id",item.id()).putExtra("name",item.name()+" variante"));}
    void singleMenu(SingleStore.Item item){
        new BrandDialog(this).setTitle(item.name()).setItems(new String[]{"Ver sticker","Sumar a un pack","Guardar WebP (solo imagen)","Eliminar"},(d,i)->{
            if(i==0){ImageView v=new ImageView(this);v.setScaleType(ImageView.ScaleType.FIT_CENTER);try{Drawable art=ImageDecoder.decodeDrawable(ImageDecoder.createSource(SingleStore.file(this,item.id())));v.setImageDrawable(art);if(art instanceof AnimatedImageDrawable a)a.start();}catch(Exception ignored){}LinearLayout frame=new LinearLayout(this);frame.addView(v,new LinearLayout.LayoutParams(-1,dp(270)));new BrandDialog(this).setTitle(item.name()).setView(frame).setPositiveButton("Cerrar",null).show();}
            else if(i==1)choosePack(item);else if(i==2){singleExportId=item.id();Intent in=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("image/webp").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,item.name().replaceAll("[^a-zA-Z0-9 _-]","_")+".webp");startActivityForResult(in,105);}
            else new BrandDialog(this).setTitle("Eliminar sticker").setMessage("Se borrará solo esta creación individual.").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(x,w)->{busy=true;render();io.execute(()->{String msg;try{SingleStore.delete(this,item.id());msg="Sticker eliminado.";}catch(Exception ex){msg=ex.getMessage();}finishTask(msg);});}).show();
        }).setNegativeButton("Cerrar",null).show();
    }
    void choosePack(SingleStore.Item item){
        List<PackStore.Pack> packs=new ArrayList<>();for(PackStore.Pack p:PackStore.list(this))if(p.animated()==item.animated()&&p.count()<30)packs.add(p);
        if(packs.isEmpty()){new BrandDialog(this).setMessage("No hay packs compatibles con espacio. Podés crear uno con este sticker.").setNegativeButton("Cancelar",null).setPositiveButton("Crear",(d,w)->addSingle(item)).show();return;}
        String[] names=packs.stream().map(p->p.name()+" · "+p.count()).toArray(String[]::new);
        new BrandDialog(this).setTitle("Sumar a una colección").setItems(names,(d,i)->{
            PackStore.Pack p=packs.get(i);new BrandDialog(this).setTitle("Actualizar "+p.name()).setMessage("Se agrega al mismo pack, sin crear una copia. Después podés actualizarlo en WhatsApp.").setNegativeButton("Cancelar",null).setPositiveButton("Agregar",(x,y)->{busy=true;render();io.execute(()->{try{PackStore.Pack updated=SingleStore.addToPack(this,p,item);runOnUiThread(()->{if(isDestroyed())return;busy=false;page=2;render();if(updated.version()==p.version()){message("Este sticker ya estaba en el pack.");return;}new BrandDialog(this).setTitle("Pack actualizado").setMessage(updated.name()+" · "+updated.count()+" stickers. Conserva su identidad original.").setNegativeButton("Después",null).setPositiveButton("Actualizar en WhatsApp",(a,c)->add(updated)).show();});}catch(Exception e){finishTask(e.getMessage());}});}).show();
        }).setNegativeButton("Cancelar",null).show();
    }
    void chooseSingles(){
        List<SingleStore.Item> items=SingleStore.list(this);String[] names=items.stream().map(i->i.name()+(i.animated()?" · Animado":" · Estático")).toArray(String[]::new);boolean[] checked=new boolean[items.size()];
        new BrandDialog(this).setTitle("Elegí de 1 a 30 stickers").setMultiChoiceItems(names,checked,(d,i,b)->checked[i]=b).setNegativeButton("Cancelar",null).setPositiveButton("Continuar",(d,w)->{
            List<SingleStore.Item> selected=new ArrayList<>();for(int i=0;i<checked.length;i++)if(checked[i])selected.add(items.get(i));
            if(selected.isEmpty()||selected.size()>30){message("Elegí de 1 a 30 stickers.");return;}boolean animated=selected.get(0).animated();for(SingleStore.Item item:selected)if(item.animated()!=animated){message("No mezcles animados y estáticos.");return;}
            EditText name=new EditText(this);Brand.field(name);name.setSingleLine();name.setHint("Mi colección");
            new BrandDialog(this).setTitle("Nombre del pack").setView(name).setNegativeButton("Cancelar",null).setPositiveButton("Crear",(x,y)->{String n=name.getText().toString().trim();String label=n.isEmpty()?"Mi colección":n.substring(0,Math.min(128,n.length()));busy=true;render();io.execute(()->{String msg;try{SingleStore.createPack(this,label,selected);msg="Pack listo. Añadilo a WhatsApp."; }catch(Exception e){msg=e.getMessage();}finishTask(msg);});}).show();
        }).show();
    }
    void linkDialog(String initial){
        if(busy)return;
        String url=LinkImport.extract(initial==null?"":initial);
        if(!url.isEmpty()){linkInput(url);return;}
        new BrandDialog(this).setTitle("Desde Internet").setItems(new String[]{"Abrir navegador","Pegar enlace"},(d,i)->{
            if(i==0)startActivity(new Intent(this,BrowserActivity.class));
            else linkInput("");
        }).setNegativeButton("Cancelar",null).show();
    }
    void linkInput(String initial){
        if(busy)return;
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(16),dp(8),dp(16),dp(8));
        EditText link=new EditText(this);Brand.field(link);link.setHint("https://…");link.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);link.setSingleLine(true);
        link.setText(LinkImport.extract(initial));box.addView(link);
        Button paste=button("Pegar enlace",v->{android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);if(cm!=null&&cm.hasPrimaryClip()){ClipData clip=cm.getPrimaryClip();if(clip!=null&&clip.getItemCount()>0){CharSequence txt=clip.getItemAt(0).coerceToText(this);link.setText(LinkImport.extract(txt==null?"":txt.toString()));}}});
        space(box,8);box.addView(paste,new LinearLayout.LayoutParams(-1,dp(46)));space(box,8);
        box.addView(text("Importá contenido público que tengas permiso de utilizar.",13,MUTED,false));
        new BrandDialog(this).setTitle("Pegar enlace").setView(box).setNegativeButton("Cancelar",null).setNeutralButton("Navegador",(d,w)->startActivity(new Intent(this,BrowserActivity.class).putExtra("browser_url",LinkImport.extract(link.getText().toString())))).setPositiveButton("Importar",(d,w)->{String url=LinkImport.extract(link.getText().toString());if(AdvancedImport.supported(url)&&!BrowserLinks.directVideo(url))confirmAdvanced(url);else importLink(url,true,false);}).show();
    }
    void confirmAdvanced(String value){
        String url=LinkImport.extract(value);if(!AdvancedImport.supported(url)){message("Pegá un enlace HTTPS de una plataforma compatible con el extractor.");return;}
        new BrandDialog(this).setTitle("Importar video").setMessage("Usalo únicamente con contenido propio o cuya descarga esté autorizada por la fuente. No inicia sesión ni accede a contenido protegido.").setNegativeButton("Cancelar",null).setPositiveButton("Tengo permiso",(d,w)->advancedImport(url)).show();
    }
    void advancedImport(String url){
        if(busy)return;busy=true;render();
        java.util.concurrent.atomic.AtomicBoolean stop=new java.util.concurrent.atomic.AtomicBoolean(false);
        ProgressDialog progress=new BrandDialog.Progress(this);progress.setMessage("Preparando extractor local…");progress.setCancelable(false);
        progress.setButton(DialogInterface.BUTTON_NEGATIVE,"Cancelar",(d,w)->{stop.set(true);});progress.show();
        io.execute(()->{File result=null;String error=null;try{result=AdvancedImport.get(this,url,stop,t->runOnUiThread(()->{if(!isDestroyed()&&!stop.get())progress.setMessage(t);}));}catch(Exception|LinkageError ex){error=ex.getMessage()==null?ex.getClass().getSimpleName():ex.getMessage();}
            final File file=result;final String detail=error;
            runOnUiThread(()->{if(isDestroyed()){if(file!=null)file.delete();return;}progress.dismiss();busy=false;render();
                if(stop.get()){if(file!=null)file.delete();message("Importación cancelada.");return;}
                if(file!=null){startActivity(new Intent(this,EditorActivity.class).putExtra("download_id",file.getName()));return;}
                String safe=detail==null?"No se pudo obtener el video":detail.replaceAll("https?://[^\\s]+","[enlace]").trim();if(safe.length()>1200)safe=safe.substring(0,1200);
                final String report=safe;
                new BrandDialog(this).setTitle("No se pudo importar el video").setMessage(report).setNegativeButton("Cerrar",null).setNeutralButton("Copiar error",(d,w)->{android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);if(cm!=null)cm.setPrimaryClip(ClipData.newPlainText("Error extractor",report));}).setPositiveButton("Probar otra forma",(d,w)->importLink(url,true,false)).show();
            });
        });
    }
    void importLink(String value,boolean allowPage,boolean videoOnly){importLink(value,allowPage,videoOnly,null);}
    void importLink(String value,boolean allowPage,boolean videoOnly,String page){
        if(busy)return;String link=LinkImport.extract(value);if(link.isEmpty()){message("Pegá un enlace HTTPS válido.");return;}
        busy=true;render();java.util.concurrent.atomic.AtomicBoolean stop=new java.util.concurrent.atomic.AtomicBoolean(false);ProgressDialog progress=new BrandDialog.Progress(this);progress.setMessage(allowPage?"Buscando contenido…":"Descargando y verificando archivo…");progress.setCancelable(false);progress.setButton(DialogInterface.BUTTON_NEGATIVE,"Cancelar",(d,w)->stop.set(true));progress.show();
        io.execute(()->{try{
            LinkImport.Result r=LinkImport.fetch(this,link,allowPage,videoOnly,page,stop,t->runOnUiThread(()->{if(!isDestroyed()&&!stop.get())progress.setMessage(t);}));
            runOnUiThread(()->{if(isDestroyed()){if(r.file()!=null)r.file().delete();return;}progress.dismiss();busy=false;render();
                if(stop.get()){if(r.file()!=null)r.file().delete();message("Importación cancelada.");return;}
                if(r.file()!=null){startActivity(new Intent(this,EditorActivity.class).putExtra("download_id",r.file().getName()));return;}
                if(r.candidates().isEmpty()){message(videoOnly?"No encontramos un MP4 público en esta página. Puede contener solo una miniatura o un reproductor sin archivo directo. Probá el enlace directo al video.":"No encontramos un archivo público compatible. Probá copiar el enlace directo de la imagen, GIF o video.");return;}
                String[] labels=new String[r.candidates().size()];for(int i=0;i<labels.length;i++){LinkImport.Candidate c=r.candidates().get(i);labels[i]=c.label()+"\n"+c.url();}
                new BrandDialog(this).setTitle("Enlaces detectados (por verificar)").setItems(labels,(d,i)->importLink(r.candidates().get(i).url(),false,videoOnly||r.candidates().get(i).video(),r.pageUrl())).setNegativeButton("Cancelar",null).show();
            });
        }catch(Exception ex){runOnUiThread(()->{if(isDestroyed())return;progress.dismiss();busy=false;render();if(stop.get()){message("Importación cancelada.");return;}String detail=ex.getMessage()==null?"No se pudo importar el enlace":ex.getMessage();new BrandDialog(this).setTitle("No se pudo importar").setMessage(detail).setNegativeButton("Cerrar",null).setNeutralButton("Copiar error",(d,w)->{android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);if(cm!=null)cm.setPrimaryClip(ClipData.newPlainText("Error de importación",detail));}).setPositiveButton("Probar otro enlace",(d,w)->linkDialog(page==null?link:page)).show();});}});
    }
    void workshopOptions(String type){
        if(busy)return;
        Intent in=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType(type).addCategory(Intent.CATEGORY_OPENABLE);
        in.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,false);if(type.equals("*/*"))in.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"video/*","image/*"});startActivityForResult(in,104);
    }
    void openEditor(Uri uri,String name){
        Intent editor=new Intent(this,EditorActivity.class).setData(uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).putExtra("name",name);
        startActivity(editor);
    }
    void namePack(){if(busy)return;EditText e=new EditText(this);Brand.field(e);e.setSingleLine();e.setHint("Mi colección");e.setTextColor(WHITE);e.setHintTextColor(MUTED);
        new BrandDialog(this).setTitle("Nombre del pack").setView(e).setNegativeButton("Cancelar",null).setPositiveButton("Elegir archivos",(d,w)->{String s=e.getText().toString().trim();pendingName=s.isEmpty()?"Mi colección":s.substring(0,Math.min(128,s.length()));Intent in=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,false);in.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/zip","application/x-zip-compressed","application/octet-stream"});startActivityForResult(in,101);}).show();}
    void soundTests(PackStore.Pack p){
        if(busy)return;
        new BrandDialog(this).setTitle("Pruebas de compatibilidad").setItems(new String[]{"Corregir tiempos de los audios","Probar sonido de referencia FFmpeg"},(d,i)->{
            busy=true;render();io.execute(()->{String msg;try{PackStore.soundTestCopy(this,p,i==1);msg="Copia de prueba lista. Añadila a WhatsApp; la colección original sigue intacta.";}catch(Exception ex){msg=ex.getMessage();}finishTask(msg);});
        }).setNegativeButton("Cancelar",null).show();
    }
    void silentCopy(PackStore.Pack p){
        if(busy)return;new BrandDialog(this).setTitle("Copia sin sonido").setMessage("Se mantienen los mismos stickers y el pack original con sonido. Sirve para comprobar si WhatsApp acepta las imágenes.").setNegativeButton("Cancelar",null).setPositiveButton("Crear",(d,w)->{busy=true;render();io.execute(()->{String msg;try{PackStore.silentCopy(this,p);msg="Copia sin sonido lista para añadir a WhatsApp.";}catch(Exception e){msg=e.getMessage();}finishTask(msg);});}).show();
    }
    String waVersion(String pkg){try{return getPackageManager().getPackageInfo(pkg,0).versionName;}catch(Exception e){return "desconocida";}}
    void add(PackStore.Pack p){
        ArrayList<String> apps=new ArrayList<>();for(String pkg:WhatsAppStatus.PACKAGES)try{if(getPackageManager().getApplicationInfo(pkg,0).enabled)apps.add(pkg);}catch(Exception ignored){}
        if(apps.isEmpty()){message("No encontramos WhatsApp compatible en este teléfono.");return;}
        if(apps.size()==1){addTo(p,apps.get(0));return;}
        String[] names=apps.stream().map(pkg->WhatsAppStatus.label(pkg)+" · "+waVersion(pkg)).toArray(String[]::new);
        new BrandDialog(this).setTitle("¿A cuál WhatsApp?").setItems(names,(d,i)->addTo(p,apps.get(i))).setNegativeButton("Cancelar",null).show();
    }
    void addTo(PackStore.Pack p,String pkg){
        if(busy)return;busy=true;render();io.execute(()->{
            try{for(int i=1;i<=p.count();i++)StickerSound.validate(PackStore.sound(this,p.id(),i));}
            catch(Exception e){finishTask("Audio inválido: "+e.getMessage());return;}
            runOnUiThread(()->{busy=false;if(isDestroyed())return;render();pendingWhatsApp=pkg;pendingPack=p.id();pendingSounds=PackStore.soundCount(this,p);StickerProvider.beginTrace(p.id());
                Intent in=new Intent("com.whatsapp.intent.action.ENABLE_STICKER_PACK").setPackage(pkg);in.putExtra("sticker_pack_id",p.id());in.putExtra("sticker_pack_authority",PackStore.AUTH);in.putExtra("sticker_pack_name",p.name());
                try{startActivityForResult(in,102);}catch(ActivityNotFoundException e){StickerProvider.endTrace(p.id());message("No encontramos WhatsApp compatible en este teléfono.");}
            });
        });
    }
    void importReport(int result,Intent data){
        String trace=StickerProvider.endTrace(pendingPack);
        String error=data!=null?data.getStringExtra("validation_error"):null;
        boolean small=false;try{small=PackStore.find(this,pendingPack).count()<3;}catch(Exception ignored){}
        String hint=result==RESULT_OK?"Solicitud confirmada por WhatsApp. Revisá la colección en su selector de stickers.":((error==null?"WhatsApp no confirmó la operación.":error)+"\nSi el pack ya está añadido, abrilo en WhatsApp y buscá Actualizar pack, si está disponible.");
        if(small&&result!=RESULT_OK)hint+="\nEl pack se conserva. Si WhatsApp exige tres stickers, agregá otros dos al mismo pack y volvé a intentar.";
        final String userHint=hint;
        String detail=(pendingWhatsApp==null?"WhatsApp":WhatsAppStatus.label(pendingWhatsApp)+" "+waVersion(pendingWhatsApp))+"\n"+hint+"\nSonidos en el pack: "+pendingSounds+"\n"+trace;
        pendingPack=null;pendingWhatsApp=null;pendingSounds=0;
        new BrandDialog(this).setTitle("WhatsApp").setMessage(userHint).setPositiveButton("Cerrar",null).setNeutralButton("Detalles",(d,w)->new BrandDialog(this).setTitle("Diagnóstico").setMessage(detail).setPositiveButton("Cerrar",null).setNeutralButton("Copiar",(a,c)->{android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);if(cm!=null)cm.setPrimaryClip(ClipData.newPlainText("Diagnóstico Y0sTick3r",detail));}).show()).show();
    }
    @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);
        if(req==101&&result==RESULT_OK&&data!=null&&!busy){ArrayList<Uri> uris=new ArrayList<>();if(data.getClipData()!=null){for(int i=0;i<data.getClipData().getItemCount();i++)uris.add(data.getClipData().getItemAt(i).getUri());}else if(data.getData()!=null)uris.add(data.getData());if(uris.isEmpty())return;
            String name=pendingName==null?"Mi colección":pendingName;busy=true;render();io.execute(()->{String status;try{PackStore.save(this,name,uris);status="Pack listo. Tocá Añadir a WhatsApp.";}catch(Exception e){status=e.getMessage()==null?"Error al importar":e.getMessage();}final String msg=status;runOnUiThread(()->{busy=false;render();message(msg);});});}
        if(req==104&&result==RESULT_OK&&data!=null&&!busy){
            Uri uri=data.getData();if(uri==null&&data.getClipData()!=null&&data.getClipData().getItemCount()==1)uri=data.getClipData().getItemAt(0).getUri();
            if(uri==null){message("Elegí un solo archivo.");return;}
            openEditor(uri,"");
        }
        if(req==105&&result==RESULT_OK&&data!=null&&data.getData()!=null&&singleExportId!=null&&!busy){String id=singleExportId;singleExportId=null;Uri dest=data.getData();busy=true;render();io.execute(()->{String msg;try{SingleStore.export(this,id,dest);msg="WebP guardado."; }catch(Exception e){msg=e.getMessage();}finishTask(msg);});}
        if(req==103&&result==RESULT_OK&&data!=null&&data.getData()!=null&&exportId!=null&&!busy){String id=exportId;Uri dest=data.getData();exportId=null;PackStore.Pack p=PackStore.list(this).stream().filter(x->x.id().equals(id)).findFirst().orElse(null);if(p!=null){busy=true;render();io.execute(()->{String msg;try{PackStore.exportPack(this,p,dest);msg="ZIP guardado.";}catch(Exception ex){msg=ex.getMessage();}finishTask(msg);});}}
        if(req==CAPTURE_PHOTO||req==CAPTURE_VIDEO)cameraResult(req,result,data);
        if(req==102)importReport(result,data);
        
    }
    void message(String s){new BrandDialog(this).setMessage(s).setPositiveButton("Aceptar",null).show();}
}


