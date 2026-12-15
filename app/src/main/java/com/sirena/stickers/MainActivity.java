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
    final int BG=0xff14171f,CARD=0xff252a36,PINK=0xffb5a4ff,WHITE=0xfff4f2ff,MUTED=0xffb8bdce;
    String pendingWhatsApp,pendingPack;int pendingSounds;
    LinearLayout content; String pendingName; boolean busy=false; String exportId;
    List<Catalog.Entry> catalog=null; String catalogError=null;
    int workshopStart=0,workshopDuration=2500; boolean workshopGreen=false; String singleExportId;
    final java.util.concurrent.ExecutorService io=Executors.newSingleThreadExecutor();
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle state){super.onCreate(state);if(state!=null){pendingWhatsApp=state.getString("waPkg");pendingPack=state.getString("waPack");pendingSounds=state.getInt("waSounds");pendingName=state.getString("name");exportId=state.getString("exportId");workshopStart=state.getInt("wsStart");workshopDuration=state.getInt("wsDuration",2500);workshopGreen=state.getBoolean("wsGreen");singleExportId=state.getString("singleExportId");}render();if(state==null&&Intent.ACTION_SEND.equals(getIntent().getAction())){Object shared=getIntent().getParcelableExtra(Intent.EXTRA_STREAM);if(shared instanceof Uri u&&"content".equals(u.getScheme()))openEditor(u,"");else{CharSequence value=getIntent().getCharSequenceExtra(Intent.EXTRA_TEXT);if(value!=null)linkDialog(value.toString());}}}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("waPkg",pendingWhatsApp);b.putString("waPack",pendingPack);b.putInt("waSounds",pendingSounds);b.putString("name",pendingName);b.putString("exportId",exportId);b.putInt("wsStart",workshopStart);b.putInt("wsDuration",workshopDuration);b.putBoolean("wsGreen",workshopGreen);b.putString("singleExportId",singleExportId);}
    TextView text(String s,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);if(bold)v.setTypeface(null,Typeface.BOLD);return v;}
    GradientDrawable bg(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(16));return d;}
    Button button(String label, View.OnClickListener listener){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(WHITE);b.setTextSize(16);b.setBackground(bg(0xff6954de));b.setOnClickListener(listener);return b;}
    void render(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(18),dp(26),dp(18),dp(28));scroll.addView(content);setContentView(scroll);
        if(android.os.Build.VERSION.SDK_INT>=35)content.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets bars=in.getInsets(WindowInsets.Type.systemBars());v.setPadding(dp(18)+bars.left,dp(18)+bars.top,dp(18)+bars.right,dp(18)+bars.bottom);return in;});
        content.addView(text("✦ StickerLab",30,PINK,true));content.addView(text("Tu imaginación, tus stickers.",15,MUTED,false));space(content,20);
        Button internet=button("Importar desde Internet",v->linkDialog(""));internet.setEnabled(!busy);content.addView(internet,new LinearLayout.LayoutParams(-1,dp(58)));space(content,6);
        content.addView(text("Pegá o compartí un enlace de imagen, GIF o video.",13,MUTED,false));space(content,18);
        content.addView(text("¿Qué vamos a crear hoy?",21,WHITE,true));space(content,10);
        LinearLayout row=new LinearLayout(this);
        Button image=button("Imagen",v->workshopOptions("image/*"));image.setEnabled(!busy);row.addView(image,new LinearLayout.LayoutParams(0,dp(62),1)); 
        Button clip=button("Video o GIF",v->new AlertDialog.Builder(this).setTitle("Elegí el archivo").setItems(new String[]{"Video MP4 / otros videos","GIF animado"},(d,i)->workshopOptions(i==0?"video/*":"image/gif")).show());clip.setEnabled(!busy);LinearLayout.LayoutParams right=new LinearLayout.LayoutParams(0,dp(62),1);right.setMarginStart(dp(8));row.addView(clip,right);content.addView(row);space(content,8);
        LinearLayout row2=new LinearLayout(this);
        Button onlyText=button("Solo texto",v->startActivity(new Intent(this,TextEditorActivity.class)));onlyText.setEnabled(!busy);row2.addView(onlyText,new LinearLayout.LayoutParams(0,dp(62),1));
        Button meme=button("Texto gracioso",v->startActivity(new Intent(this,TextEditorActivity.class).putExtra("meme",true)));meme.setEnabled(!busy);LinearLayout.LayoutParams mr=new LinearLayout.LayoutParams(0,dp(62),1);mr.setMarginStart(dp(8));row2.addView(meme,mr);content.addView(row2);space(content,12);
        Button existing=button("Editar sticker existente",v->workshopOptions("*/*"));existing.setEnabled(!busy);content.addView(existing,new LinearLayout.LayoutParams(-1,dp(52)));space(content,8);
        Button bases=button("Mis videos base",v->startActivity(new Intent(this,MotionLibraryActivity.class)));bases.setEnabled(!busy);content.addView(bases,new LinearLayout.LayoutParams(-1,dp(48)));space(content,8);
        Button create=button(busy?"Procesando…":"+ Importar pack",v->namePack());create.setEnabled(!busy);content.addView(create,new LinearLayout.LayoutParams(-1,dp(48)));space(content,18);
        content.addView(text("Mis stickers",20,WHITE,true));space(content,8);
        List<SingleStore.Item> singles=SingleStore.list(this);
        if(singles.isEmpty())content.addView(text("Tus creaciones individuales aparecerán acá.",14,MUTED,false));
        else {
            Button pack=button("Armar pack con mis stickers",v->chooseSingles());pack.setEnabled(!busy&&singles.size()>=3);content.addView(pack,new LinearLayout.LayoutParams(-1,dp(48)));space(content,8);
            for(SingleStore.Item item:singles)addSingleCard(item);
        }
        space(content,24);content.addView(text("Colecciones disponibles",20,WHITE,true));space(content,10);
        Button refresh=button("Buscar colecciones",v->refreshCatalog());refresh.setEnabled(!busy);content.addView(refresh,new LinearLayout.LayoutParams(-1,dp(48)));
        if(catalogError!=null)content.addView(text(catalogError,13,MUTED,false));
        if(catalog!=null){
            if(catalog.isEmpty())content.addView(text("Todavía no hay colecciones publicadas.",14,MUTED,false));
            for(Catalog.Entry e:catalog){
                space(content,8);Button b=button(PackStore.dir(this,e.id()).exists()?"✓ "+e.name():"Descargar "+e.name(),v->installCatalog(e));
                b.setEnabled(!busy&&!PackStore.dir(this,e.id()).exists());content.addView(b,new LinearLayout.LayoutParams(-1,dp(48)));
            }
        }
        space(content,24);content.addView(text("Mis colecciones",20,WHITE,true));space(content,10);
        List<PackStore.Pack> packs=PackStore.list(this);
        if(packs.isEmpty()){content.addView(text("Todavía no hay packs. Importá la primera colección para empezar.",16,MUTED,false));}
        for(PackStore.Pack p:packs)addCard(p);
        space(content,18);content.addView(text("v0.9.3 · Sin publicidad ni registro",12,MUTED,false));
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
        space(card,12);
        Button addButton=button("Añadir a WhatsApp",v->add(p));addButton.setEnabled(!busy);card.addView(addButton,new LinearLayout.LayoutParams(-1,dp(50)));
        if(sounds>0){space(card,6);Button silent=button("Crear copia sin sonido",v->silentCopy(p));silent.setEnabled(!busy);silent.setBackground(bg(0xff41445a));card.addView(silent,new LinearLayout.LayoutParams(-1,dp(46)));space(card,6);Button test=button("Pruebas de sonido",v->soundTests(p));test.setEnabled(!busy);card.addView(test,new LinearLayout.LayoutParams(-1,dp(46)));}
        space(card,8);LinearLayout actions=new LinearLayout(this);
        Button export=button("Guardar ZIP",v->exportPack(p));export.setEnabled(!busy);export.setBackground(bg(0xff41445a));
        Button del=button("Eliminar pack",v->checkDelete(p));del.setEnabled(!busy);del.setBackground(bg(0xff73304d));
        LinearLayout.LayoutParams left=new LinearLayout.LayoutParams(0,dp(48),1);left.setMarginEnd(dp(5));actions.addView(export,left);
        LinearLayout.LayoutParams right=new LinearLayout.LayoutParams(0,dp(48),1);right.setMarginStart(dp(5));actions.addView(del,right);card.addView(actions);
        space(card,8);Button xl=button("Crear copia XL",v->optimizePack(p));xl.setEnabled(!busy);xl.setBackground(bg(0xff41445a));card.addView(xl,new LinearLayout.LayoutParams(-1,dp(45)));
        TextView status=text("Comprobando WhatsApp…",12,MUTED,false);card.addView(status);
        io.execute(()->{String result=statusText(p);runOnUiThread(()->{if(!isDestroyed())status.setText(result);});});
        content.addView(card);space(content,12);
    }
    String statusText(PackStore.Pack p){
        ArrayList<String> found=new ArrayList<>();boolean unknown=false;
        for(String pkg:WhatsAppStatus.PACKAGES){int result=WhatsAppStatus.check(this,p.id(),pkg);if(result==1)found.add(WhatsAppStatus.label(pkg));if(result==-1)unknown=true;}
        if(!found.isEmpty())return "Añadido en "+String.join(" y ",found)+(unknown?" · otro estado sin verificar":"");
        return unknown?"Estado de WhatsApp no disponible":"No aparece añadido en WhatsApp";
    }
    @Override protected void onResume(){super.onResume();if(content!=null&&!busy)render();}
    void checkDelete(PackStore.Pack p){
        if(busy)return;busy=true;render();
        io.execute(()->{ArrayList<String> open=new ArrayList<>();boolean uncertain=false;
            for(String pkg:WhatsAppStatus.PACKAGES){int result=WhatsAppStatus.check(this,p.id(),pkg);if(result==1||result==-1)open.add(pkg);if(result==-1)uncertain=true;}
            final boolean unknown=uncertain;runOnUiThread(()->{busy=false;if(isDestroyed())return;render();
                AlertDialog.Builder d=new AlertDialog.Builder(this).setTitle("Eliminar "+p.name());
                if(open.isEmpty())d.setMessage("Se borrará esta colección de StickerLab. Podés volver a importarla desde su ZIP.").setPositiveButton("Eliminar", (x,y)->deleteLocal(p));
                else {
                    String where=String.join(" y ",open.stream().map(WhatsAppStatus::label).toArray(String[]::new));
                    d.setMessage((unknown?"No pudimos confirmar todo el estado. ":"")+"Para quitar el pack de "+where+", abrí una conversación, entrá en stickers, tocá + / Mis stickers y eliminá la colección. Volvé a StickerLab y tocá Eliminar nuevamente. Si lo borrás solo de Sirena, WhatsApp podría conservar una copia.")
                    .setPositiveButton("Abrir WhatsApp",(x,y)->openWhatsApp(open))
                    .setNeutralButton("Solo de StickerLab",(x,y)->new AlertDialog.Builder(this).setTitle("¿Eliminar solo de Sirena?").setMessage("El pack puede seguir en WhatsApp. No se borrarán mensajes ni chats.").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(z,w)->deleteLocal(p)).show());
                }
                d.setNegativeButton("Cancelar",null).show();
            });
        });
    }
    void openWhatsApp(List<String> apps){
        if(apps.size()>1){String[] names=apps.stream().map(WhatsAppStatus::label).toArray(String[]::new);new AlertDialog.Builder(this).setTitle("¿Cuál WhatsApp?").setItems(names,(d,i)->openWhatsApp(Collections.singletonList(apps.get(i)))).show();return;}
        Intent launch=getPackageManager().getLaunchIntentForPackage(apps.get(0));
        if(launch==null){message("Abrí WhatsApp desde el inicio del teléfono.");return;}startActivity(launch);
    }
    void deleteLocal(PackStore.Pack p){if(busy)return;busy=true;render();io.execute(()->{String msg;try{PackStore.deletePack(this,p.id());msg="Colección eliminada de StickerLab.";}catch(Exception ex){msg=ex.getMessage();}finishTask(msg);});}
    void exportPack(PackStore.Pack p){exportId=p.id();Intent in=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/zip").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,p.name().replaceAll("[^a-zA-Z0-9 _-]","_")+".zip");startActivityForResult(in,103);}
    void refreshCatalog(){if(busy)return;busy=true;catalogError=null;render();io.execute(()->{List<Catalog.Entry> result=null;String error=null;try{result=Catalog.list();}catch(Exception ex){error="No se pudo consultar GitHub: "+ex.getMessage();}final List<Catalog.Entry> found=result;final String err=error;runOnUiThread(()->{busy=false;if(isDestroyed())return;if(found!=null)catalog=found;catalogError=err;render();});});}
    void installCatalog(Catalog.Entry e){if(busy)return;busy=true;render();io.execute(()->{String msg;try{Catalog.install(this,e);msg="Colección descargada. Añadila a WhatsApp desde Mis colecciones.";}catch(Exception ex){msg=ex.getMessage();}finishTask(msg);});}
    void finishTask(String msg){runOnUiThread(()->{busy=false;if(isDestroyed())return;render();message(msg==null?"No se pudo completar la operación":msg);});}
    void optimizePack(PackStore.Pack p){
        if(busy)return;new AlertDialog.Builder(this).setTitle("Crear copia XL").setMessage("Aprovecha el espacio de todos los cuadros sin cortar el movimiento. Conserva el pack original. Puede bajar algo la calidad para respetar el límite de WhatsApp.").setNegativeButton("Cancelar",null).setPositiveButton("Crear",(d,w)->{busy=true;render();io.execute(()->{String msg;try{Workshop.optimize(this,p);msg="Copia XL lista. El original no se modificó.";}catch(Exception e){msg=e.getMessage();}finishTask(msg);});}).show();
    }
    void addSingleCard(SingleStore.Item item){
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(12),dp(12),dp(12),dp(12));card.setBackground(bg(CARD));
        card.addView(text(item.name(),18,WHITE,true));card.addView(text((item.animated()?"Animado · WebP":"Estático · WebP")+(SingleStore.soundFile(this,item.id()).isFile()?" · Con sonido":""),13,MUTED,false));
        ImageView preview=new ImageView(this);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        try{Drawable d=ImageDecoder.decodeDrawable(ImageDecoder.createSource(SingleStore.file(this,item.id())));preview.setImageDrawable(d);if(d instanceof AnimatedImageDrawable anim)anim.start();}catch(Exception ignored){}
        card.addView(preview,new LinearLayout.LayoutParams(-1,dp(220)));
        Button edit=button("Editar copia",v->startActivity(new Intent(this,EditorActivity.class).putExtra("single_id",item.id()).putExtra("name",item.name()+" variante")));edit.setEnabled(!busy);card.addView(edit,new LinearLayout.LayoutParams(-1,dp(48)));space(card,6);
        Button save=button("Guardar WebP",v->{singleExportId=item.id();Intent in=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("image/webp").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,item.name().replaceAll("[^a-zA-Z0-9 _-]","_")+".webp");startActivityForResult(in,105);});save.setEnabled(!busy);card.addView(save,new LinearLayout.LayoutParams(-1,dp(48)));space(card,6);
        LinearLayout row=new LinearLayout(this);
        Button add=button("Sumar a un pack",v->choosePack(item));add.setEnabled(!busy);row.addView(add,new LinearLayout.LayoutParams(0,dp(48),1));
        Button del=button("Eliminar",v->new AlertDialog.Builder(this).setTitle("Eliminar sticker").setMessage("Se borrará solo esta creación individual.").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w)->{busy=true;render();io.execute(()->{String msg;try{SingleStore.delete(this,item.id());msg="Sticker eliminado.";}catch(Exception ex){msg=ex.getMessage();}finishTask(msg);});}).show());del.setEnabled(!busy);del.setBackground(bg(0xff73304d));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1);lp.setMarginStart(dp(5));row.addView(del,lp);card.addView(row);
        content.addView(card);space(content,8);
    }
    void choosePack(SingleStore.Item item){
        List<PackStore.Pack> packs=new ArrayList<>();for(PackStore.Pack p:PackStore.list(this))if(p.animated()==item.animated()&&p.count()<30)packs.add(p);
        if(packs.isEmpty()){message("No hay packs compatibles con espacio. Podés guardar este sticker y armar un pack cuando tengas tres.");return;}
        String[] names=packs.stream().map(p->p.name()+" · "+p.count()).toArray(String[]::new);
        new AlertDialog.Builder(this).setTitle("Sumar a una colección").setItems(names,(d,i)->{
            PackStore.Pack p=packs.get(i);new AlertDialog.Builder(this).setTitle("Crear copia actualizada").setMessage("Se creará un pack con los stickers de "+p.name()+" y el nuevo. No se modifica el original. Después podés añadir la copia a WhatsApp.").setNegativeButton("Cancelar",null).setPositiveButton("Crear",(x,y)->{busy=true;render();io.execute(()->{String msg;try{SingleStore.addToPack(this,p,item);msg="Pack actualizado listo para añadir a WhatsApp.";}catch(Exception e){msg=e.getMessage();}finishTask(msg);});}).show();
        }).setNegativeButton("Cancelar",null).show();
    }
    void chooseSingles(){
        List<SingleStore.Item> items=SingleStore.list(this);String[] names=items.stream().map(i->i.name()+(i.animated()?" · Animado":" · Estático")).toArray(String[]::new);boolean[] checked=new boolean[items.size()];
        new AlertDialog.Builder(this).setTitle("Elegí de 3 a 30 stickers").setMultiChoiceItems(names,checked,(d,i,b)->checked[i]=b).setNegativeButton("Cancelar",null).setPositiveButton("Continuar",(d,w)->{
            List<SingleStore.Item> selected=new ArrayList<>();for(int i=0;i<checked.length;i++)if(checked[i])selected.add(items.get(i));
            if(selected.size()<3||selected.size()>30){message("WhatsApp requiere de 3 a 30 por pack.");return;}boolean animated=selected.get(0).animated();for(SingleStore.Item item:selected)if(item.animated()!=animated){message("No mezcles animados y estáticos.");return;}
            EditText name=new EditText(this);name.setSingleLine();name.setHint("Mi colección");
            new AlertDialog.Builder(this).setTitle("Nombre del pack").setView(name).setNegativeButton("Cancelar",null).setPositiveButton("Crear",(x,y)->{String n=name.getText().toString().trim();String label=n.isEmpty()?"Mi colección":n.substring(0,Math.min(128,n.length()));busy=true;render();io.execute(()->{String msg;try{SingleStore.createPack(this,label,selected);msg="Pack listo. Añadilo a WhatsApp."; }catch(Exception e){msg=e.getMessage();}finishTask(msg);});}).show();
        }).show();
    }
    void linkDialog(String initial){
        if(busy)return;
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(16),dp(8),dp(16),dp(8));
        EditText link=new EditText(this);link.setTextColor(WHITE);link.setHintTextColor(MUTED);link.setHint("https://…");link.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);link.setSingleLine(true);
        link.setText(LinkImport.extract(initial));box.addView(link);
        Button paste=button("Pegar enlace",v->{android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);if(cm!=null&&cm.hasPrimaryClip()){ClipData clip=cm.getPrimaryClip();if(clip!=null&&clip.getItemCount()>0){CharSequence txt=clip.getItemAt(0).coerceToText(this);link.setText(LinkImport.extract(txt==null?"":txt.toString()));}}});
        box.addView(paste,new LinearLayout.LayoutParams(-1,dp(46)));
        RadioGroup types=new RadioGroup(this);types.setOrientation(LinearLayout.VERTICAL);final int allId=View.generateViewId(),videoId=View.generateViewId();String[] modes={"Buscar imágenes y videos","Buscar solo videos MP4"};for(int i=0;i<modes.length;i++){RadioButton option=new RadioButton(this);option.setId(i==0?allId:videoId);option.setText(modes[i]);option.setTextColor(WHITE);types.addView(option);}types.check(allId);box.addView(types);
        Button test=button("Usar MP4 de prueba",v->{link.setText(LinkImport.TEST_VIDEO);types.check(videoId);});box.addView(test,new LinearLayout.LayoutParams(-1,dp(46)));
        box.addView(text("Usá enlaces públicos a archivos que tengas permiso de utilizar. No descarga contenido protegido ni requiere iniciar sesión.",13,MUTED,false));
        new AlertDialog.Builder(this).setTitle("Importar desde Internet").setView(box).setNegativeButton("Cancelar",null).setPositiveButton("Obtener",(d,w)->importLink(link.getText().toString(),true,types.getCheckedRadioButtonId()==videoId)).show();
    }
    void importLink(String value,boolean allowPage,boolean videoOnly){importLink(value,allowPage,videoOnly,null);}
    void importLink(String value,boolean allowPage,boolean videoOnly,String page){
        if(busy)return;String link=LinkImport.extract(value);if(link.isEmpty()){message("Pegá un enlace HTTPS válido.");return;}
        busy=true;render();ProgressDialog progress=new ProgressDialog(this);progress.setMessage(allowPage?"Buscando contenido…":"Descargando y verificando archivo…");progress.setCancelable(false);progress.show();
        io.execute(()->{try{
            LinkImport.Result r=LinkImport.fetch(this,link,allowPage,videoOnly,page);
            runOnUiThread(()->{if(isDestroyed())return;progress.dismiss();busy=false;render();
                if(r.file()!=null){startActivity(new Intent(this,EditorActivity.class).putExtra("download_id",r.file().getName()));return;}
                if(r.candidates().isEmpty()){message(videoOnly?"No encontramos un MP4 público en esta página. Puede contener solo una miniatura o un reproductor sin archivo directo. Probá el enlace directo al video.":"No encontramos un archivo público compatible. Probá copiar el enlace directo de la imagen, GIF o video.");return;}
                String[] labels=new String[r.candidates().size()];for(int i=0;i<labels.length;i++){LinkImport.Candidate c=r.candidates().get(i);labels[i]=c.label()+"\n"+c.url();}
                new AlertDialog.Builder(this).setTitle("Enlaces detectados (por verificar)").setItems(labels,(d,i)->importLink(r.candidates().get(i).url(),false,videoOnly||r.candidates().get(i).video(),r.pageUrl())).setNegativeButton("Cancelar",null).show();
            });
        }catch(Exception ex){runOnUiThread(()->{if(isDestroyed())return;progress.dismiss();busy=false;render();String detail=ex.getMessage()==null?"No se pudo importar el enlace":ex.getMessage();new AlertDialog.Builder(this).setTitle("No se pudo importar").setMessage(detail).setNegativeButton("Cerrar",null).setNeutralButton("Copiar error",(d,w)->{android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);if(cm!=null)cm.setPrimaryClip(ClipData.newPlainText("Error de importación",detail));}).setPositiveButton("Probar otro enlace",(d,w)->linkDialog(page==null?link:page)).show();});}});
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
    void namePack(){if(busy)return;EditText e=new EditText(this);e.setSingleLine();e.setHint("Mi colección");e.setTextColor(WHITE);e.setHintTextColor(MUTED);
        new AlertDialog.Builder(this).setTitle("Nombre del pack").setView(e).setNegativeButton("Cancelar",null).setPositiveButton("Elegir archivos",(d,w)->{String s=e.getText().toString().trim();pendingName=s.isEmpty()?"Mi colección":s.substring(0,Math.min(128,s.length()));Intent in=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);in.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/webp","application/zip","application/x-zip-compressed","application/octet-stream"});startActivityForResult(in,101);}).show();}
    void soundTests(PackStore.Pack p){
        if(busy)return;
        new AlertDialog.Builder(this).setTitle("Pruebas de compatibilidad").setItems(new String[]{"Corregir tiempos de los audios","Probar sonido de referencia FFmpeg"},(d,i)->{
            busy=true;render();io.execute(()->{String msg;try{PackStore.soundTestCopy(this,p,i==1);msg="Copia de prueba lista. Añadila a WhatsApp; la colección original sigue intacta.";}catch(Exception ex){msg=ex.getMessage();}finishTask(msg);});
        }).setNegativeButton("Cancelar",null).show();
    }
    void silentCopy(PackStore.Pack p){
        if(busy)return;new AlertDialog.Builder(this).setTitle("Copia sin sonido").setMessage("Se mantienen los mismos stickers y el pack original con sonido. Sirve para comprobar si WhatsApp acepta las imágenes.").setNegativeButton("Cancelar",null).setPositiveButton("Crear",(d,w)->{busy=true;render();io.execute(()->{String msg;try{PackStore.silentCopy(this,p);msg="Copia sin sonido lista para añadir a WhatsApp.";}catch(Exception e){msg=e.getMessage();}finishTask(msg);});}).show();
    }
    String waVersion(String pkg){try{return getPackageManager().getPackageInfo(pkg,0).versionName;}catch(Exception e){return "desconocida";}}
    void add(PackStore.Pack p){
        ArrayList<String> apps=new ArrayList<>();for(String pkg:WhatsAppStatus.PACKAGES)try{if(getPackageManager().getApplicationInfo(pkg,0).enabled)apps.add(pkg);}catch(Exception ignored){}
        if(apps.isEmpty()){message("No encontramos WhatsApp compatible en este teléfono.");return;}
        if(apps.size()==1){addTo(p,apps.get(0));return;}
        String[] names=apps.stream().map(pkg->WhatsAppStatus.label(pkg)+" · "+waVersion(pkg)).toArray(String[]::new);
        new AlertDialog.Builder(this).setTitle("¿A cuál WhatsApp?").setItems(names,(d,i)->addTo(p,apps.get(i))).setNegativeButton("Cancelar",null).show();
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
        String detail=(pendingWhatsApp==null?"WhatsApp":WhatsAppStatus.label(pendingWhatsApp)+" "+waVersion(pendingWhatsApp))+"\n"+(result==RESULT_OK?"Pack confirmado":error==null?"Importación no confirmada":error)+"\nSonidos en el pack: "+pendingSounds+"\n"+trace;
        pendingPack=null;pendingWhatsApp=null;pendingSounds=0;
        new AlertDialog.Builder(this).setTitle("Resultado de WhatsApp").setMessage(detail).setPositiveButton("Cerrar",null).setNeutralButton("Copiar diagnóstico",(d,w)->{android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);if(cm!=null)cm.setPrimaryClip(ClipData.newPlainText("Diagnóstico StickerLab",detail));}).show();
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
        if(req==102)importReport(result,data);
    }
    void message(String s){new AlertDialog.Builder(this).setMessage(s).setPositiveButton("Aceptar",null).show();}
}
