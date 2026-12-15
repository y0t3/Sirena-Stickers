package com.sirena.stickers;
import android.app.*;
import android.content.*;
import android.net.Uri;
import java.io.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.nio.ByteBuffer;
import java.util.concurrent.*;

public final class RigActivity extends Activity {
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    Spinner motion,tempo,palette;SeekBar smile;CheckBox blink,head,santa;EditText phrase;TextView status;ImageView output;Button generate,save;RigView live;byte[] bytes;Drawable drawable;boolean working;int revision;
    PortraitRig.Layers artwork;CheckBox classic;TextView artStatus;Button importArt;
    File artFile(){return new File(getFilesDir(),"sirena-classic-rig.png");}
    boolean useClassic(){return classic!=null&&classic.isChecked()&&artwork!=null;}
    void updateArtMode(){boolean on=useClassic();if(on)motion.setSelection(0);motion.setEnabled(!on);santa.setEnabled(!on);artStatus.setText(artwork==null?"Importá el PNG de Sirena clásica para probar su aplauso.":on?(artwork.upper()!=null?"Sirena clásica v2 · brazos ilustrados":"Sirena clásica v1 · importá el PNG v2 para mejorar los brazos"):"Personaje clásico guardado; podés activarlo cuando quieras.");invalidateResult();if(live!=null)live.invalidate();}
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    TextView text(String s,int sp){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(0xffffedf9);return t;}
    GradientDrawable bg(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(14));return d;}
    void space(LinearLayout l,int n){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));}
    Button button(LinearLayout l,String s,View.OnClickListener cb){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextColor(0xffffedf9);b.setTextSize(16);b.setBackground(bg(0xffa82789));b.setOnClickListener(cb);l.addView(b,new LinearLayout.LayoutParams(-1,dp(48)));space(l,8);return b;}
    Spinner spinner(LinearLayout l,String name,String[] values){l.addView(text(name,14));Spinner s=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,values);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);l.addView(s,new LinearLayout.LayoutParams(-1,dp(46)));return s;}
    CheckBox check(LinearLayout l,String label,boolean value){CheckBox c=new CheckBox(this);c.setText(label);c.setTextColor(0xffffedf9);c.setChecked(value);l.addView(c);return c;}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xff190f25);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(20),dp(18),dp(24));scroll.addView(root);setContentView(scroll);
        if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,in)->{Insets b=in.getInsets(WindowInsets.Type.systemBars());v.setPadding(dp(18)+b.left,dp(20)+b.top,dp(18)+b.right,dp(24)+b.bottom);return in;});
        TextView title=text("✧ Laboratorio Sirena",27);title.setTextColor(0xfff472b6);root.addView(title);root.addView(text("Animación local, sin IA ni créditos. Probá el personaje clásico o el modelo de laboratorio.",14));space(root,10);
        Bitmap loaded=BitmapFactory.decodeFile(artFile().getAbsolutePath());artwork=loaded==null?null:PortraitRig.layers(loaded);
        artStatus=text("",13);root.addView(artStatus);
        importArt=button(root,"Importar personaje clásico (PNG)",v->{if(!working)startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/png").addCategory(Intent.CATEGORY_OPENABLE),301);});
        classic=check(root,"Usar Sirena clásica · Aplausos",artwork!=null);classic.setEnabled(artwork!=null);space(root,8);
        live=new RigView();live.setBackgroundColor(0xff382044);root.addView(live,new LinearLayout.LayoutParams(-1,dp(270)));
        root.addView(text("Movimiento en vivo (sin texto)",13));space(root,12);
        motion=spinner(root,"Gesto",new String[]{"Aplausos","Saludo","Manos al frente"});tempo=spinner(root,"Ritmo",new String[]{"Normal","Rápido"});root.addView(text("Intensidad de sonrisa",14));smile=new SeekBar(this);smile.setMax(100);smile.setProgress(55);root.addView(smile);
        blink=check(root,"Parpadeo natural",true);head=check(root,"Movimiento suave de cabeza",false);santa=check(root,"Vestimenta navideña",true);
        phrase=new EditText(this);phrase.setHint("Texto opcional · ¡Felicitaciones!");phrase.setHintTextColor(0xffd1b5df);phrase.setTextColor(0xffffedf9);phrase.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});root.addView(phrase);
        palette=spinner(root,"Color del texto",new String[]{"Rosa + violeta","Violeta","Fucsia","Dorado"});space(root,10);
        output=new ImageView(this);output.setScaleType(ImageView.ScaleType.FIT_CENTER);output.setBackgroundColor(0xff382044);root.addView(output,new LinearLayout.LayoutParams(-1,dp(240)));
        status=text("Generá el WebP final para comprobarlo.",13);root.addView(status);space(root,8);
        generate=button(root,"Generar vista previa",v->generate());save=button(root,"Guardar sticker",v->save());save.setEnabled(false);button(root,"Volver",v->finish());
        AdapterView.OnItemSelectedListener changed=new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int i,long id){invalidateResult();}public void onNothingSelected(AdapterView<?> a){}};
        for(Spinner s:new Spinner[]{motion,tempo,palette})s.setOnItemSelectedListener(changed);
        for(CheckBox b:new CheckBox[]{blink,head,santa})b.setOnCheckedChangeListener((v,c)->invalidateResult());
        smile.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int n,boolean u){if(u)invalidateResult();}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
        phrase.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){invalidateResult();}public void afterTextChanged(Editable e){}});
        classic.setOnCheckedChangeListener((v,c)->updateArtMode());updateArtMode();
    }
    @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(req!=301||res!=RESULT_OK||data==null||data.getData()==null||working)return;final Uri uri=data.getData();working=true;importArt.setEnabled(false);generate.setEnabled(false);save.setEnabled(false);artStatus.setText("Importando personaje…");worker.execute(()->{try{byte[] raw;try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("No se pudo abrir el PNG");raw=PackStore.read(in,4*1024*1024);}BitmapFactory.Options info=new BitmapFactory.Options();info.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(raw,0,raw.length,info);if((info.outWidth!=512&&info.outWidth!=1024)||info.outHeight!=512||!"image/png".equals(info.outMimeType))throw new IOException("Usá el PNG clásico preparado v1 o v2");Bitmap b=BitmapFactory.decodeByteArray(raw,0,raw.length);if(b==null||!b.hasAlpha())throw new IOException("El PNG debe tener transparencia");File tmp=new File(getFilesDir(),"sirena-classic-rig.tmp");try{PackStore.write(tmp,raw);if(!tmp.renameTo(artFile()))throw new IOException("No se pudo guardar el personaje");}finally{tmp.delete();}runOnUiThread(()->{if(isDestroyed())return;working=false;importArt.setEnabled(true);generate.setEnabled(true);artwork=PortraitRig.layers(b);classic.setEnabled(true);classic.setChecked(true);updateArtMode();});}catch(Exception ex){runOnUiThread(()->{if(isDestroyed())return;working=false;importArt.setEnabled(true);generate.setEnabled(true);save.setEnabled(bytes!=null);artStatus.setText(ex.getMessage()==null?"Error al importar":ex.getMessage());});}});}

    SirenaRig.Options options(){return new SirenaRig.Options(motion.getSelectedItemPosition(),tempo.getSelectedItemPosition()+1,smile.getProgress(),blink.isChecked(),head.isChecked(),santa.isChecked(),phrase.getText().toString(),palette.getSelectedItemPosition());}
    void invalidateResult(){revision++;bytes=null;if(save!=null)save.setEnabled(false);if(drawable instanceof AnimatedImageDrawable a)a.stop();if(output!=null)output.setImageDrawable(null);drawable=null;if(status!=null)status.setText("Generá una nueva vista previa.");}
    void generate(){if(working)return;final int rev=revision;final SirenaRig.Options opt=options();final PortraitRig.Layers skin=useClassic()?artwork:null;working=true;generate.setEnabled(false);save.setEnabled(false);status.setText("Generando WebP…");worker.execute(()->{try{byte[] b=skin==null?SirenaRig.encode(opt):PortraitRig.encode(skin,opt);Drawable d=ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(b)));runOnUiThread(()->{if(isDestroyed())return;working=false;generate.setEnabled(true);if(rev!=revision){status.setText("Cambió el diseño; volvé a generar.");return;}if(drawable instanceof AnimatedImageDrawable a)a.stop();drawable=d;bytes=b;output.setImageDrawable(d);if(d instanceof AnimatedImageDrawable a){a.setRepeatCount(AnimatedImageDrawable.REPEAT_INFINITE);a.start();}status.setText("WebP real · "+b.length/1024+" KB · 2 segundos");save.setEnabled(true);});}catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;working=false;generate.setEnabled(true);status.setText(e.getMessage()==null?"No se pudo generar":e.getMessage());});}});}
    void save(){if(working||bytes==null)return;final byte[] b=bytes;String p=phrase.getText().toString().trim();final String name=p.isEmpty()?"Sirena laboratorio":p;working=true;save.setEnabled(false);generate.setEnabled(false);worker.execute(()->{try{SingleStore.save(this,name,b);runOnUiThread(()->{if(!isDestroyed()){Toast.makeText(this,"Guardado en Mis stickers",Toast.LENGTH_SHORT).show();finish();}});}catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;working=false;generate.setEnabled(true);save.setEnabled(bytes!=null);status.setText(e.getMessage());});}});}
    @Override protected void onPause(){super.onPause();if(drawable instanceof AnimatedImageDrawable a)a.stop();}
    @Override protected void onResume(){super.onResume();if(drawable instanceof AnimatedImageDrawable a)a.start();if(live!=null)live.invalidate();}
    @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
    final class RigView extends View{
        RigView(){super(RigActivity.this);}
        @Override protected void onDraw(Canvas c){super.onDraw(c);if(motion==null||tempo==null||smile==null||blink==null||head==null||santa==null||phrase==null||palette==null)return;SirenaRig.Options o=options();float scale=Math.min(getWidth(),getHeight())/512f;c.save();c.translate((getWidth()-512*scale)/2,(getHeight()-512*scale)/2);c.scale(scale,scale);float phase=(SystemClock.uptimeMillis()%2000)/2000f;if(useClassic())PortraitRig.draw(c,artwork,o,phase);else{float t=phase*o.tempo();SirenaRig.draw(c,o,t-(float)Math.floor(t));}c.restore();if(isShown()&&hasWindowFocus())postInvalidateOnAnimation();}
        @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)invalidate();}
    }
}
