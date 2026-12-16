package com.sirena.stickers;
import android.app.*;
import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import java.util.List;
public final class AudioLibraryActivity extends Activity{
    AudioActions.Player player;LinearLayout root;boolean pick;
    int dp(int n){return Brand.dp(this,n);}
    void button(LinearLayout row,String title,int color,int ink,Runnable action){Button b=new Button(this);b.setText(title);Brand.action(b,color,ink);b.setOnClickListener(v->action.run());LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(46),1);lp.setMargins(dp(3),dp(3),dp(3),dp(3));row.addView(b,lp);}
    TextView text(String s,int size){TextView t=new TextView(this);Brand.type(t,size,size>=20);t.setTextColor(Brand.WHITE);t.setText(s);return t;}
    @Override public void onCreate(Bundle state){super.onCreate(state);pick=getIntent().getBooleanExtra("pick",false);player=new AudioActions.Player(this);render();}
    void render(){
        ScrollView scroll=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(16),dp(16),dp(16));scroll.addView(root);setContentView(Brand.fixed(this,scroll));
        root.addView(Brand.artwork(this,false),new LinearLayout.LayoutParams(-1,-2));root.addView(text("Mis audios",27));
        List<AudioStore.Item> items=AudioStore.list(this);root.addView(text(items.size()+" sonidos guardados",14));
        if(items.isEmpty())root.addView(text("Guardá un recorte desde cualquier editor para reutilizarlo acá.",15));
        for(AudioStore.Item item:items){
            LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(10),dp(8),dp(10),dp(8));card.setBackground(Brand.panel(this,Brand.CARD,12));card.addView(text(item.name(),18));
            LinearLayout row=new LinearLayout(this);button(row,"Escuchar",Brand.VIOLET,Brand.WHITE,()->player.play(AudioStore.file(this,item.id()),()->{},this::message));
            if(pick)button(row,"Usar",Brand.CYAN,Brand.INK,()->{setResult(RESULT_OK,new Intent().putExtra("library_id",item.id()).putExtra("library_name",item.name()));finish();});
            button(row,"Borrar",Brand.CARD,Brand.WHITE,()->new AlertDialog.Builder(this).setTitle("¿Eliminar audio?").setMessage("Los stickers ya creados se conservan.").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w)->{player.stop();try{AudioStore.delete(this,item.id());render();}catch(Exception ex){message(ex.getMessage());}}).show());
            card.addView(row);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(8),0,0);root.addView(card,lp);
        }
        LinearLayout back=new LinearLayout(this);button(back,"Volver",Brand.INK,Brand.WHITE,this::finish);root.addView(back);
    }
    void message(String s){Toast.makeText(this,s==null?"Error de audio":s,Toast.LENGTH_SHORT).show();}
    @Override protected void onPause(){player.stop();super.onPause();}
    @Override protected void onDestroy(){player.stop();super.onDestroy();}
}
