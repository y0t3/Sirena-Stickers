package com.sirena.stickers;

import android.app.*;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.nio.ByteBuffer;
import java.util.concurrent.*;

public final class TextEditorActivity extends Activity {
    final int BG=Brand.BG,CARD=Brand.CARD,PINK=Brand.PINK,WHITE=Brand.WHITE,MUTED=Brand.MUTED;
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    EditText phrase,name;Spinner palette,position,effect,font,background;SeekBar size,duration;
    CheckBox border,depth,shadow;TextView status,sizeLabel,durationLabel;Button generate,save;ImageView preview;
    Drawable drawable;byte[] result;boolean working;int revision;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    TextView label(String s,int sp,int color){TextView t=new TextView(this);t.setText(s);Brand.type(t,sp,sp>=19);t.setTextColor(color);return t;}
    GradientDrawable bg(int c){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(14));return g;}
    void space(LinearLayout l,int n){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));}
    Button button(LinearLayout l,String s,View.OnClickListener action){Button b=new Button(this);b.setText(s);Brand.action(b,Brand.VIOLET,WHITE);b.setOnClickListener(action);l.addView(b,new LinearLayout.LayoutParams(-1,dp(50)));space(l,8);return b;}
    LinearLayout panel(LinearLayout root,String title){LinearLayout p=new LinearLayout(this);p.setOrientation(LinearLayout.VERTICAL);p.setPadding(dp(12),dp(12),dp(12),dp(12));p.setBackground(bg(CARD));p.addView(label(title,19,WHITE));space(p,8);root.addView(p,new LinearLayout.LayoutParams(-1,-2));space(root,12);return p;}
    EditText field(LinearLayout l,String hint,int max,boolean multi){EditText e=new EditText(this);e.setTextColor(WHITE);e.setHintTextColor(MUTED);e.setHint(hint);e.setSingleLine(!multi);e.setMaxLines(multi?4:1);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});l.addView(e,new LinearLayout.LayoutParams(-1,-2));return e;}
    Spinner choices(LinearLayout l,String title,String[] values){l.addView(label(title,14,MUTED));Spinner s=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,values);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);l.addView(s,new LinearLayout.LayoutParams(-1,dp(46)));return s;}
    CheckBox check(LinearLayout l,String s,boolean value){CheckBox b=new CheckBox(this);b.setText(s);b.setTextColor(WHITE);b.setChecked(value);l.addView(b);return b;}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(android.graphics.Color.TRANSPARENT);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(20),dp(18),dp(22));scroll.addView(root);setContentView(Brand.fixed(this,scroll));
        if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets b=in.getInsets(WindowInsets.Type.systemBars());v.setPadding(dp(18)+b.left,dp(18)+b.top,dp(18)+b.right,dp(18)+b.bottom);return in;});
        root.addView(new Brand.Artwork(this,false),new LinearLayout.LayoutParams(-1,-2));space(root,10);root.addView(label("Solo texto",27,WHITE));root.addView(label("Frases, memes y texto animado.",15,MUTED));space(root,12);
        LinearLayout content=panel(root,"1. Escribí");
        phrase=field(content,"Ej.: No tengo sticker para este momento",140,true);
        name=field(content,"Nombre (opcional)",128,false);
        LinearLayout design=panel(root,"2. Estilo");
        palette=choices(design,"Color",StickerText.STYLES);palette.setSelection(4);
        font=choices(design,"Tipo de letra",new String[]{"Compacta","Redonda","Gruesa","Manuscrita","Serif"});background=choices(design,"Fondo",new String[]{"Transparente","Papel blanco","Papel crema","Negro","Amarillo"});
        position=choices(design,"Ubicación",new String[]{"Arriba","Centro","Abajo"});position.setSelection(1);
        sizeLabel=label("Tamaño: 100%",14,WHITE);design.addView(sizeLabel);size=new SeekBar(this);size.setMax(58);size.setProgress(58);design.addView(size);
        border=check(design,"Borde oscuro",true);depth=check(design,"Relieve 3D",false);shadow=check(design,"Sombra suave",false);
        LinearLayout motion=panel(root,"3. Animación");effect=choices(motion,"Efecto",TextSticker.EFFECTS);
        durationLabel=label("Duración: 2,0 s",14,WHITE);motion.addView(durationLabel);duration=new SeekBar(this);duration.setMax(20);duration.setProgress(10);motion.addView(duration);
        motion.addView(label("Estático no necesita duración. Los efectos se repiten en bucle.",12,MUTED));
        LinearLayout out=panel(root,"4. Vista previa");
        preview=new ImageView(this);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);preview.setBackground(new Checker());out.addView(preview,new LinearLayout.LayoutParams(-1,dp(260)));
        status=label("Generá la vista previa antes de guardar.",13,MUTED);out.addView(status);space(out,8);
        generate=button(out,"Generar vista previa",v->generate());save=button(out,"Guardar sticker",v->save());save.setEnabled(false);
        Button back=button(root,"Volver",v->finish());back.setBackground(bg(Brand.INK));
        if(getIntent().getBooleanExtra("meme",false)){palette.setSelection(5);font.setSelection(3);background.setSelection(1);border.setChecked(false);depth.setChecked(false);}
        if(state!=null){background.setSelection(state.getInt("background",0));phrase.setText(state.getString("phrase",""));name.setText(state.getString("name",""));palette.setSelection(state.getInt("palette"));font.setSelection(state.getInt("font"));position.setSelection(state.getInt("position",1));size.setProgress(state.getInt("size",58));effect.setSelection(state.getInt("effect"));duration.setProgress(state.getInt("duration",10));border.setChecked(state.getBoolean("border",true));depth.setChecked(state.getBoolean("depth",true));shadow.setChecked(state.getBoolean("shadow",false));}
        phrase.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int z){}public void onTextChanged(CharSequence s,int a,int b,int c){invalidateResult();}public void afterTextChanged(Editable e){}});
        AdapterView.OnItemSelectedListener choice=new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int i,long id){updateLabels();invalidateResult();}public void onNothingSelected(AdapterView<?> p){}};
        for(Spinner s:new Spinner[]{palette,font,position,effect,background})s.setOnItemSelectedListener(choice);
        for(CheckBox b:new CheckBox[]{border,depth,shadow})b.setOnCheckedChangeListener((v,c)->invalidateResult());
        SeekBar.OnSeekBarChangeListener slider=new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean user){updateLabels();if(user)invalidateResult();}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}};
        size.setOnSeekBarChangeListener(slider);duration.setOnSeekBarChangeListener(slider);updateLabels();
    }
    void updateLabels(){sizeLabel.setText("Tamaño: "+(42+size.getProgress())+"%");durationLabel.setText("Duración: "+String.format(java.util.Locale.forLanguageTag("es-AR"),"%.1f",(10+duration.getProgress())/10f)+" s");duration.setEnabled(effect.getSelectedItemPosition()!=0);}
    void invalidateResult(){revision++;result=null;if(save!=null)save.setEnabled(false);if(drawable instanceof AnimatedImageDrawable a)a.stop();drawable=null;if(preview!=null)preview.setImageDrawable(null);if(status!=null)status.setText("Generá la vista previa para comprobar los cambios.");}
    void generate(){
        if(working)return;String text=phrase.getText().toString().trim();if(text.isEmpty()){phrase.setError("Escribí una frase");return;}
        final int rev=revision;TextSticker.Options o=new TextSticker.Options(text,palette.getSelectedItemPosition(),position.getSelectedItemPosition(),42+size.getProgress(),effect.getSelectedItemPosition(),1000+duration.getProgress()*100,font.getSelectedItemPosition(),border.isChecked(),depth.isChecked(),shadow.isChecked(),background.getSelectedItemPosition());
        working=true;generate.setEnabled(false);save.setEnabled(false);status.setText("Generando…");
        worker.execute(()->{try{
            byte[] bytes=TextSticker.create(o);Drawable d=ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(bytes)));
            runOnUiThread(()->{if(isDestroyed())return;working=false;generate.setEnabled(true);if(revision!=rev){status.setText("Los ajustes cambiaron. Volvé a generar.");return;}
                if(drawable instanceof AnimatedImageDrawable a)a.stop();drawable=d;result=bytes;preview.setImageDrawable(d);
                if(d instanceof AnimatedImageDrawable a){a.setRepeatCount(AnimatedImageDrawable.REPEAT_INFINITE);a.start();}
                status.setText((d instanceof AnimatedImageDrawable?"Animado":"Estático")+" · "+(bytes.length/1024)+" KB · 512 × 512");save.setEnabled(true);
            });
        }catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;working=false;generate.setEnabled(true);status.setText(e.getMessage()==null?"No se pudo generar":e.getMessage());});}});
    }
    void save(){
        if(working||result==null)return;final byte[] bytes=result;String n=name.getText().toString().trim();if(n.isEmpty())n=phrase.getText().toString().trim().replace('\n',' ');if(n.length()>128)n=n.substring(0,128);final String label=n;
        working=true;generate.setEnabled(false);save.setEnabled(false);status.setText("Guardando…");
        worker.execute(()->{try{SingleStore.save(this,label,bytes);runOnUiThread(()->{if(!isDestroyed()){Toast.makeText(this,"Sticker guardado en Mis stickers",Toast.LENGTH_SHORT).show();finish();}});}catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;working=false;generate.setEnabled(true);save.setEnabled(result!=null);status.setText(e.getMessage());});}});
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("background",background.getSelectedItemPosition());b.putString("phrase",phrase.getText().toString());b.putString("name",name.getText().toString());b.putInt("palette",palette.getSelectedItemPosition());b.putInt("font",font.getSelectedItemPosition());b.putInt("position",position.getSelectedItemPosition());b.putInt("size",size.getProgress());b.putInt("effect",effect.getSelectedItemPosition());b.putInt("duration",duration.getProgress());b.putBoolean("border",border.isChecked());b.putBoolean("depth",depth.isChecked());b.putBoolean("shadow",shadow.isChecked());}
    @Override protected void onPause(){super.onPause();if(drawable instanceof AnimatedImageDrawable a)a.stop();}
    @Override protected void onResume(){super.onResume();if(drawable instanceof AnimatedImageDrawable a)a.start();}
    @Override protected void onDestroy(){if(drawable instanceof AnimatedImageDrawable a)a.stop();worker.shutdownNow();super.onDestroy();}
    final class Checker extends Drawable{
        final Paint p=new Paint();
        @Override public void draw(Canvas c){Rect r=getBounds();int tile=dp(12);for(int y=r.top;y<r.bottom;y+=tile)for(int x=r.left;x<r.right;x+=tile){p.setColor((((x-r.left)/tile+(y-r.top)/tile)&1)==0?0xff4c3859:0xff34263e);c.drawRect(x,y,Math.min(x+tile,r.right),Math.min(y+tile,r.bottom),p);}}
        @Override public void setAlpha(int a){}@Override public void setColorFilter(ColorFilter c){}@Override public int getOpacity(){return PixelFormat.OPAQUE;}
    }
}
