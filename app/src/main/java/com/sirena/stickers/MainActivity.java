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
    final int BG=0xff190f25,CARD=0xff382044,PINK=0xfff472b6,WHITE=0xffffedf9,MUTED=0xffd1b5df;
    LinearLayout content; String pendingName; boolean busy=false;
    final java.util.concurrent.ExecutorService io=Executors.newSingleThreadExecutor();
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle state){super.onCreate(state);if(state!=null)pendingName=state.getString("name");render();}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("name",pendingName);}
    TextView text(String s,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);if(bold)v.setTypeface(null,Typeface.BOLD);return v;}
    GradientDrawable bg(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(16));return d;}
    Button button(String label, View.OnClickListener listener){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(WHITE);b.setTextSize(16);b.setBackground(bg(0xffa82789));b.setOnClickListener(listener);return b;}
    void render(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(18),dp(26),dp(18),dp(28));scroll.addView(content);setContentView(scroll);
        if(android.os.Build.VERSION.SDK_INT>=35)content.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets bars=in.getInsets(WindowInsets.Type.systemBars());v.setPadding(dp(18)+bars.left,dp(18)+bars.top,dp(18)+bars.right,dp(18)+bars.bottom);return in;});
        content.addView(text("✧ Sirena Stickers",29,PINK,true));content.addView(text("Nuestra sirena, nuestra onda.",15,MUTED,false));space(content,22);
        Button create=button(busy?"Importando…":"+ Importar pack",v->namePack());create.setEnabled(!busy);content.addView(create,new LinearLayout.LayoutParams(-1,dp(56)));space(content,10);
        content.addView(text("Elegí un ZIP o de 3 a 30 WebP. Los animados conservan su movimiento y transparencia.",14,MUTED,false));space(content,24);
        content.addView(text("Mis colecciones",20,WHITE,true));space(content,10);
        List<PackStore.Pack> packs=PackStore.list(this);
        if(packs.isEmpty()){content.addView(text("Todavía no hay packs. Importá la primera colección para empezar.",16,MUTED,false));}
        for(PackStore.Pack p:packs)addCard(p);
        space(content,18);content.addView(text("v0.1.0 · Local · Sin publicidad ni registro",12,MUTED,false));
    }
    void space(LinearLayout l,int height){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(height)));}
    void addCard(PackStore.Pack p){
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(14),dp(14),dp(14),dp(14));card.setBackground(bg(CARD));
        card.addView(text(p.name(),20,WHITE,true));card.addView(text(p.count()+" stickers · "+(p.animated()?"Animados":"Estáticos"),13,MUTED,false));space(card,10);
        for(int i=0;i<p.count();i+=3){
            LinearLayout row=new LinearLayout(this);for(int j=i;j<Math.min(i+3,p.count());j++){
                final int idx=j+1;ImageView v=new ImageView(this);v.setScaleType(ImageView.ScaleType.FIT_CENTER);try{File f=new File(PackStore.dir(this,p.id()),String.format(Locale.ROOT,"%02d.webp",idx));Drawable d=ImageDecoder.decodeDrawable(ImageDecoder.createSource(f));v.setImageDrawable(d);if(d instanceof AnimatedImageDrawable a)a.start();}catch(Exception ignored){}
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(104),1);lp.setMargins(dp(2),dp(2),dp(2),dp(2));row.addView(v,lp);
            }card.addView(row);
        }
        space(card,12);card.addView(button("Añadir a WhatsApp",v->add(p)),new LinearLayout.LayoutParams(-1,dp(50)));content.addView(card);space(content,12);
    }
    void namePack(){if(busy)return;EditText e=new EditText(this);e.setSingleLine();e.setHint("Sirena Navidad");e.setTextColor(WHITE);e.setHintTextColor(MUTED);
        new AlertDialog.Builder(this).setTitle("Nombre del pack").setView(e).setNegativeButton("Cancelar",null).setPositiveButton("Elegir archivos",(d,w)->{String s=e.getText().toString().trim();pendingName=s.isEmpty()?"Sirena Navidad":s.substring(0,Math.min(128,s.length()));Intent in=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);in.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/webp","application/zip","application/x-zip-compressed","application/octet-stream"});startActivityForResult(in,101);}).show();}
    void add(PackStore.Pack p){
        Intent in=new Intent("com.whatsapp.intent.action.ENABLE_STICKER_PACK");in.putExtra("sticker_pack_id",p.id());in.putExtra("sticker_pack_authority",PackStore.AUTH);in.putExtra("sticker_pack_name",p.name());
        try{startActivityForResult(in,102);}catch(ActivityNotFoundException e){message("No encontramos WhatsApp compatible en este teléfono.");}
    }
    @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);
        if(req==101&&result==RESULT_OK&&data!=null&&!busy){ArrayList<Uri> uris=new ArrayList<>();if(data.getClipData()!=null){for(int i=0;i<data.getClipData().getItemCount();i++)uris.add(data.getClipData().getItemAt(i).getUri());}else if(data.getData()!=null)uris.add(data.getData());if(uris.isEmpty())return;
            String name=pendingName==null?"Sirena Navidad":pendingName;busy=true;render();io.execute(()->{String status;try{PackStore.save(this,name,uris);status="Pack listo. Tocá Añadir a WhatsApp.";}catch(Exception e){status=e.getMessage()==null?"Error al importar":e.getMessage();}final String msg=status;runOnUiThread(()->{busy=false;render();message(msg);});});}
        if(req==102){if(result==RESULT_OK)message("WhatsApp confirmó el pack.");else if(data!=null&&data.hasExtra("validation_error"))message(data.getStringExtra("validation_error"));else message("Importación no confirmada.");}
    }
    void message(String s){new AlertDialog.Builder(this).setMessage(s).setPositiveButton("Aceptar",null).show();}
}
