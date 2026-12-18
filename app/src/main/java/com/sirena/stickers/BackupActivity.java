package com.sirena.stickers;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.text.format.Formatter;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

public final class BackupActivity extends Activity {
    private static final int SAVE=731,OPEN=732;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private TextView inventory,status;
    private Button create,restore;
    private ProgressBar spinner;
    private boolean busy,hasItems;
    private File pending;
    private AlertDialog confirm;
    private int dp(int x){return Brand.dp(this,x);}
    private TextView label(String s,int size,int color){
        TextView t=new TextView(this);t.setText(s);Brand.type(t,size,size>=18);t.setTextColor(color);t.setLineSpacing(dp(3),1);return t;
    }
    private void add(LinearLayout root,View child){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(10);root.addView(child,p);
    }
    private Button action(String title,int color,int ink,Runnable r){
        Button b=new Button(this);b.setText(title);Brand.action(b,color,ink);b.setMinimumHeight(dp(50));b.setOnClickListener(v->r.run());return b;
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(12),dp(16),dp(30));
        ScrollView scroll=new ScrollView(this);scroll.addView(root);setContentView(Brand.fixed(this,scroll));
        ToolSections.header(this,root,"Copia de seguridad",this::onBackPressed);
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setBackground(Brand.panel(this,Brand.CARD,16));card.setPadding(dp(16),dp(15),dp(16),dp(18));
        card.addView(label("En este celular",20,Brand.WHITE));inventory=label("Leyendo biblioteca…",16,Brand.CYAN);add(card,inventory);
        add(card,label("Incluye favoritos, sonidos y los archivos de tus proyectos guardados.",14,Brand.MUTED));add(root,card);
        create=action("Guardar copia ZIP",Brand.CYAN,Brand.INK,this::exportFile);add(root,create);
        add(root,label("El ZIP contiene tus fotos, videos y audios sin contraseña. Guardalo en un lugar privado.",14,Brand.MUTED));
        restore=action("Restaurar desde una copia",Brand.VIOLET,Brand.WHITE,this::openFile);add(root,restore);
        add(root,label("Antes de restaurar vas a ver qué se agregará. Las creaciones que ya tenés se conservan.",14,Brand.MUTED));
        spinner=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);spinner.setIndeterminate(true);add(root,spinner);
        status=label("",15,Brand.WHITE);add(root,status);refresh();
    }
    private void state(boolean active,String message){
        busy=active;create.setEnabled(!active&&hasItems);restore.setEnabled(!active);spinner.setVisibility(active?View.VISIBLE:View.GONE);
        status.setText(message);if(active)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
    private void refresh(){
        String last=status.getText().toString();state(true,last);
        worker.execute(()->{try{
            BackupData.Inventory data=BackupData.scan(getFilesDir(),false);
            runOnUiThread(()->{if(!isDestroyed()){hasItems=!data.items().isEmpty();inventory.setText(BackupData.counts(data.items())+"\n"+Formatter.formatFileSize(this,data.bytes()));state(false,last);}});
        }catch(Exception e){runOnUiThread(()->{if(!isDestroyed()){hasItems=false;inventory.setText("No se pudo revisar la biblioteca.");state(false,error(e));}});}});
    }
    private void exportFile(){
        String date=new SimpleDateFormat("yyyy-MM-dd_HHmmss",Locale.ROOT).format(new Date());
        launch(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/zip").putExtra(Intent.EXTRA_TITLE,"Y0sTick3r_"+date+".zip"),SAVE);
    }
    private void openFile(){launch(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*"),OPEN);}
    private void launch(Intent i,int code){
        if(busy)return;
        try{startActivityForResult(i.addCategory(Intent.CATEGORY_OPENABLE),code);}
        catch(ActivityNotFoundException e){status.setText("No se encontró un selector de archivos en el celular.");}
    }
    private Consumer<Long> progress(String action){
        return bytes->runOnUiThread(()->{if(!isDestroyed()&&busy)status.setText(bytes<0?"Verificando los archivos de la biblioteca…":action+" · "+Formatter.formatFileSize(this,bytes));});
    }
    private String error(Throwable e){
        if(e instanceof OutOfMemoryError)return "No alcanzó la memoria para procesar la copia.";
        return e instanceof IOException&&e.getMessage()!=null?e.getMessage():"No se pudo completar la operación. Revisá la copia y el espacio disponible.";
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(result!=RESULT_OK||data==null||data.getData()==null||busy)return;
        Uri uri=data.getData();if(!"content".equals(uri.getScheme())){status.setText("Elegí un documento del celular.");return;}
        if(request==SAVE){
            state(true,"Preparando la copia…");
            worker.execute(()->{try{
                BackupData.Inventory saved=BackupData.export(this,uri,progress("Guardando"));
                runOnUiThread(()->{if(!isDestroyed())state(false,"Copia guardada.\n"+BackupData.counts(saved.items()));});
            }catch(Exception|OutOfMemoryError ex){runOnUiThread(()->{if(!isDestroyed())state(false,"No uses el ZIP incompleto. "+error(ex));});}});
        }else if(request==OPEN){
            state(true,"Leyendo la copia…");File stage=new File(getCacheDir(),"restore-"+DraftStore.newId());
            worker.execute(()->{try{
                BackupData.Plan plan=BackupData.check(this,uri,stage,progress("Leyendo"));
                runOnUiThread(()->{if(isDestroyed()||isFinishing())PackStore.remove(stage);else review(stage,plan);});
            }catch(Exception|OutOfMemoryError ex){PackStore.remove(stage);runOnUiThread(()->{if(!isDestroyed())state(false,"No se modificó tu biblioteca. "+error(ex));});}});
        }
    }
    private void discard(){
        File stage=pending;pending=null;if(stage!=null)worker.execute(()->PackStore.remove(stage));
    }
    private void review(File stage,BackupData.Plan plan){
        pending=stage;int skipped=plan.source().items().size()-plan.add().size();
        if(plan.add().isEmpty()){discard();state(false,"Ya tenés todos los elementos de esta copia. Se conservaron las versiones locales.");return;}
        String msg="Se agregarán a tu biblioteca\n\n"+BackupData.counts(plan.add())+"\n\n"+(skipped>0?"Se conservarán "+skipped+" elementos que ya existen en este celular.\n\n":"")+"Los packs se recuperan en la app. Podés volver a añadirlos a WhatsApp desde Packs.";
        state(true,"Copia verificada.");
        confirm=new BrandDialog(this).setTitle("¿Restaurar esta copia?").setMessage(msg).setNegativeButton("Cancelar",null).setPositiveButton("Restaurar",(d,w)->{
            pending=null;state(true,"Restaurando biblioteca…");
            worker.execute(()->{
                String feedback;
                try{BackupData.restore(this,stage,plan);feedback="Restauración completa.\n"+BackupData.counts(plan.add());}
                catch(Exception|OutOfMemoryError e){feedback="No se completó la restauración. "+error(e);}
                finally{PackStore.remove(stage);}
                String result=feedback;runOnUiThread(()->{if(!isDestroyed()){state(false,result);refresh();}});
            });
        }).show();
        confirm.setOnDismissListener(d->{confirm=null;if(pending!=null){discard();state(false,"Restauración cancelada. Tu biblioteca sigue igual.");}});
    }
    @Override public void onBackPressed(){if(busy){Toast.makeText(this,"Esperá a que termine el proceso.",Toast.LENGTH_SHORT).show();return;}finish();}
    @Override protected void onDestroy(){
        if(confirm!=null){confirm.setOnDismissListener(null);confirm.dismiss();}
        discard();worker.shutdown();super.onDestroy();
    }
}
