package com.sirena.stickers;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.concurrent.*;

public final class MotionLibraryActivity extends Activity {
    final ExecutorService worker=Executors.newSingleThreadExecutor();LinearLayout root;boolean busy;String exportId;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    GradientDrawable bg(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(14));return d;}
    void space(LinearLayout l,int n){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));}
    void button(LinearLayout l,String label,View.OnClickListener cb){Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setTextColor(0xffffedf9);b.setTextSize(16);b.setBackground(bg(0xffa82789));b.setOnClickListener(cb);b.setEnabled(!busy);l.addView(b,new LinearLayout.LayoutParams(-1,dp(48)));space(l,8);}
    @Override public void onCreate(Bundle state){super.onCreate(state);if(state!=null)exportId=state.getString("exportId");render();}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("exportId",exportId);}
    @Override protected void onResume(){super.onResume();if(!busy)render();}
    void render(){
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xff190f25);root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(22),dp(18),dp(22));scroll.addView(root);setContentView(scroll);
        if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,in)->{Insets b=in.getInsets(WindowInsets.Type.systemBars());v.setPadding(dp(18)+b.left,dp(22)+b.top,dp(18)+b.right,dp(22)+b.bottom);return in;});
        root.addView(text("✧ Mis movimientos",28,0xfff472b6));root.addView(text("Guardá tus videos base una vez. Reutilizalos con cualquier frase, sin conexión.",15,0xffd1b5df));space(root,14);
        button(root,busy?"Procesando…":"+ Guardar video base",v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("video/*").addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,201);});
        for(MotionStore.Item item:MotionStore.list(this)){
            LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(12),dp(12),dp(12),dp(12));card.setBackground(bg(0xff382044));card.addView(text(item.name(),20,0xffffedf9));space(card,8);
            button(card,"Usar movimiento",v->startActivity(new Intent(this,EditorActivity.class).putExtra("motion_id",item.id()).putExtra("name",item.name())));
            button(card,"Guardar copia del video",v->{exportId=item.id();startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("video/mp4").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,item.name().replaceAll("[^a-zA-Z0-9 _-]","_")+".mp4"),202);});
            button(card,"Eliminar base",v->new AlertDialog.Builder(this).setTitle("Eliminar "+item.name()).setMessage("Solo se borra el video base. Los stickers creados se conservan.").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w)->{try{MotionStore.delete(this,item.id());render();}catch(Exception e){message(e.getMessage());}}).show());
            root.addView(card);space(root,10);
        }
        if(MotionStore.list(this).isEmpty())root.addView(text("Todavía no hay movimientos. Agregá, por ejemplo, el video de aplausos aprobado.",14,0xffd1b5df));
        button(root,"Volver",v->finish());
    }
    void message(String s){new AlertDialog.Builder(this).setMessage(s==null?"No se pudo completar":s).setPositiveButton("Aceptar",null).show();}
    @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(res!=RESULT_OK||data==null||data.getData()==null||busy)return;Uri uri=data.getData();
        if(req==201){EditText name=new EditText(this);name.setSingleLine(true);name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(128)});name.setHint("Ej.: Aplausos");new AlertDialog.Builder(this).setTitle("Nombre del movimiento").setView(name).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w)->{String n=name.getText().toString().trim();final String title=n.isEmpty()?"Movimiento Sirena":n;busy=true;render();worker.execute(()->{String msg;try{MotionStore.save(this,uri,title);msg="Base guardada. Ya podés reutilizarla.";}catch(Exception e){msg=e.getMessage();}finishJob(msg);});}).show();}
        if(req==202&&exportId!=null){String id=exportId;exportId=null;busy=true;render();worker.execute(()->{String msg;try{MotionStore.export(this,id,uri);msg="Video guardado.";}catch(Exception e){msg=e.getMessage();}finishJob(msg);});}
    }
    void finishJob(String msg){runOnUiThread(()->{busy=false;if(!isDestroyed()){render();message(msg);}});}
    @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
