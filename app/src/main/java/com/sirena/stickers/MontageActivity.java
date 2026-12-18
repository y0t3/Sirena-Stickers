package com.sirena.stickers;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public final class MontageActivity extends Activity {
    private static final int PICK=701,EDIT_PART=702;
    private final ArrayList<Clip> clips=new ArrayList<>();
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler handler=new Handler(Looper.getMainLooper());
    private LinearLayout cards,previewPanel;
    private ScrollView scroll;
    private TextView duration,notice;
    private Button add,build,edit;
    private ImageView preview;
    private AudioActions.Player audio;
    private AnimatedImageDrawable animation;
    private MontageRender.Output output;
    private boolean busy,handedOff,visible;
    private AlertDialog trimming;
    private static final class Clip{
        Uri uri,track;String name,temp;int total,start,end;boolean sound,sticker,still;
        Clip(Uri u,String n,int t){uri=u;name=n;total=t;end=Math.min(2000,t);sound=true;}
        int length(){return end-start;}
    }
    private int dp(int n){return Brand.dp(this,n);}
    private String sec(int ms){return String.format(Locale.forLanguageTag("es-AR"),ms%10==0?"%.2f s":"%.3f s",ms/1000.0);}
    private LinearLayout column(){LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.VERTICAL);return row;}
    private TextView label(String text,int size,int color,boolean title){TextView v=new TextView(this);v.setText(text);v.setTextColor(color);Brand.type(v,size,title);return v;}
    private Button button(String label,int color,int ink,Runnable click){Button b=new Button(this);b.setText(label);Brand.action(b,color,ink);b.setOnClickListener(v->click.run());return b;}
    private void attach(LinearLayout root,View v,int height){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,height<0?height:dp(height));lp.topMargin=dp(8);root.addView(v,lp);}
    private LinearLayout panel(){LinearLayout p=column();p.setPadding(dp(12),dp(12),dp(12),dp(12));p.setBackground(Brand.panel(this,Brand.CARD,16));return p;}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);audio=new AudioActions.Player(this);
        if(state!=null){ArrayList<String> uris=state.getStringArrayList("uris"),names=state.getStringArrayList("names");int[] totals=state.getIntArray("totals"),starts=state.getIntArray("starts"),ends=state.getIntArray("ends");boolean[] sounds=state.getBooleanArray("sounds");
            if(uris!=null&&names!=null&&totals!=null&&starts!=null&&ends!=null&&sounds!=null)for(int i=0;i<uris.size();i++){Clip c=new Clip(Uri.parse(uris.get(i)),names.get(i),totals[i]);c.start=starts[i];c.end=ends[i];c.sound=sounds[i];c.temp=state.getString("temp"+i);c.sticker=state.getBoolean("sticker"+i);c.still=state.getBoolean("still"+i);
                if(state.containsKey("track"+i))c.track=Uri.parse(state.getString("track"+i));clips.add(c);}
        }
        LinearLayout shell=column(),root=column();root.setPadding(dp(16),dp(12),dp(16),dp(26));
        scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.addView(root);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(Brand.fixed(this,shell));
        ToolSections.header(this,root,"Montaje",this::onBackPressed);
        attach(root,label("Uní hasta cinco clips en el orden que quieras.",15,Brand.MUTED,false),-2);
        duration=label("",19,Brand.CYAN,true);attach(root,duration,-2);
        cards=column();attach(root,cards,-2);
        add=button("+ Agregar clip",Brand.VIOLET,Brand.WHITE,this::pick);attach(root,add,50);
        notice=label("",14,Brand.MUTED,false);attach(root,notice,-2);
        previewPanel=panel();previewPanel.addView(label("Montaje completo",20,Brand.WHITE,true));
        preview=new ImageView(this);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);preview.setBackground(new Checks());attach(previewPanel,preview,240);
        attach(previewPanel,button("Reproducir desde el inicio",Brand.VIOLET,Brand.WHITE,this::playMontage),48);attach(root,previewPanel,-2);previewPanel.setVisibility(View.GONE);
        LinearLayout bottom=new LinearLayout(this);bottom.setPadding(dp(10),dp(10),dp(10),dp(10));bottom.setBackgroundColor(Brand.BG);
        build=button("Unir y ver",Brand.VIOLET,Brand.WHITE,this::compose);
        edit=button("Abrir editor",Brand.CYAN,Brand.INK,this::openEditor);
        LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(0,dp(52),1);a.rightMargin=dp(6);bottom.addView(build,a);bottom.addView(edit,new LinearLayout.LayoutParams(0,dp(52),1));shell.addView(bottom);
        redraw();
    }
    @Override protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);int n=clips.size();ArrayList<String> uris=new ArrayList<>(),names=new ArrayList<>();int[] totals=new int[n],starts=new int[n],ends=new int[n];boolean[] sounds=new boolean[n];
        for(int i=0;i<n;i++){Clip c=clips.get(i);uris.add(c.uri.toString());names.add(c.name);totals[i]=c.total;starts[i]=c.start;ends[i]=c.end;sounds[i]=c.sound;b.putString("temp"+i,c.temp);b.putBoolean("sticker"+i,c.sticker);b.putBoolean("still"+i,c.still);if(c.track!=null)b.putString("track"+i,c.track.toString());}
        b.putStringArrayList("uris",uris);b.putStringArrayList("names",names);b.putIntArray("totals",totals);b.putIntArray("starts",starts);b.putIntArray("ends",ends);b.putBooleanArray("sounds",sounds);
    }
    private int total(){return clips.stream().mapToInt(Clip::length).sum();}
    private void redraw(){
        cards.removeAllViews();int ms=total();duration.setText(sec(ms)+" / 10 s");duration.setTextColor(ms>MontageTiming.MAX?Brand.PINK:Brand.CYAN);
        if(clips.isEmpty())attach(cards,label("Elegí videos, stickers o borradores para empezar.",15,Brand.WHITE,false),-2);
        for(int i=0;i<clips.size();i++){
            final int at=i;Clip c=clips.get(i);LinearLayout p=panel();
            TextView title=label((i+1)+". "+c.name,17,Brand.WHITE,true);title.setMaxLines(2);p.addView(title);
            if(c.sticker){
                LinearLayout media=new LinearLayout(this);media.setGravity(Gravity.CENTER_VERTICAL);
                media.addView(StickerGallery.thumbnail(this,new File(c.uri.getPath())),new LinearLayout.LayoutParams(dp(50),dp(50)));
                TextView timing=label((c.still?"Imagen fija":"Animación")+" · "+sec(c.length())+(c.track==null?"":" · Audio"),14,Brand.CYAN,false);
                timing.setPadding(dp(10),0,0,0);media.addView(timing,new LinearLayout.LayoutParams(0,-2,1));attach(p,media,-2);
            }else attach(p,label(sec(c.start)+" → "+sec(c.end)+" · "+sec(c.length()),14,Brand.CYAN,false),-2);
            LinearLayout row=new LinearLayout(this);
            Button cut=button(c.still?"Duración":"Recortar",Brand.VIOLET,Brand.WHITE,()->trim(c));row.addView(cut,new LinearLayout.LayoutParams(0,dp(45),2));cut.setEnabled(!busy);
            Button up=button("↑",Brand.INK,Brand.WHITE,()->move(at,-1));up.setContentDescription("Mover clip hacia arriba");Button down=button("↓",Brand.INK,Brand.WHITE,()->move(at,1));down.setContentDescription("Mover clip hacia abajo");
            Button remove=button("×",Brand.INK,Brand.PINK,()->{invalidateMontage();Clip removed=clips.remove(at);if(removed.temp!=null)MontageAssets.discard(this,removed.temp);redraw();});remove.setContentDescription("Quitar clip");
            for(Button b:new Button[]{up,down,remove}){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(45),1);lp.leftMargin=dp(5);row.addView(b,lp);}
            up.setEnabled(!busy&&i>0);down.setEnabled(!busy&&i<clips.size()-1);remove.setEnabled(!busy);attach(p,row,-2);
            CheckBox check=new CheckBox(this);check.setText("Conservar sonido de este clip");check.setTextColor(Brand.WHITE);check.setChecked(c.sound);check.setEnabled(!busy);
            check.setButtonTintList(android.content.res.ColorStateList.valueOf(Brand.CYAN));check.setOnCheckedChangeListener((v,value)->{if(c.sound!=value){invalidateMontage();c.sound=value;redraw();}});if(!c.sticker||c.track!=null)attach(p,check,-2);
            attach(cards,p,-2);
        }
        add.setEnabled(!busy&&clips.size()<MontageTiming.CLIPS);
        build.setEnabled(!busy&&output==null&&clips.size()>=2&&ms<=MontageTiming.MAX);
        edit.setEnabled(!busy&&output!=null);
        if(!busy)notice.setText(ms>MontageTiming.MAX?"Acortá los clips para que el total no supere 10 segundos.":output!=null?"Montaje listo · "+output.frames()+" cuadros · "+(output.audio()!=null?"Con sonido":"Sin sonido"):"Cada tramo se une al siguiente, sin perder la duración elegida.");
    }
    private void pick(){
        if(busy||clips.size()>=MontageTiming.CLIPS)return;
        audio.stop();if(animation!=null)animation.stop();
        new BrandDialog(this).setTitle("Agregar clip").setItems(new String[]{"Videos de la galería","Mis stickers","Borradores"},(d,which)->{
            if(which==0)gallery();
            else MontagePicker.show(this,which==2,item->addSticker(SingleStore.file(this,item.id()),SingleStore.soundFile(this,item.id()),item.name(),null),EDIT_PART);
        }).setNegativeButton("Cancelar",null).show();
    }
    private void addSticker(File file,File track,String title,String temp){
        if(busy||clips.size()>=MontageTiming.CLIPS)return;
        busy=true;redraw();notice.setText("Abriendo clip…");
        worker.execute(()->{
            try{
                Uri uri=Uri.fromFile(file);
                byte[] bytes=MontageAssets.read(this,uri);
                int len=Arrays.stream(WebpTiming.durations(bytes)).sum();
                if(len>0&&len<MontageTiming.MIN)throw new IOException("La animación dura menos de 0,2 s.");
                Clip c=new Clip(uri,title==null||title.trim().isEmpty()?"Clip":title,len==0?MontageTiming.MAX:len);
                c.temp=temp;c.sticker=true;c.still=len==0;c.sound=track.isFile();
                if(c.sound)c.track=Uri.fromFile(track);
                if(!c.still)c.end=len;
                else if(c.sound){
                    MediaMetadataRetriever m=new MediaMetadataRetriever();
                    try{m.setDataSource(this,c.track);c.end=Math.min(c.total,Math.max(200,Integer.parseInt(m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION))));}
                    catch(Exception ignored){}finally{try{m.release();}catch(Exception ignored){}}
                }
                runOnUiThread(()->{if(isDestroyed()){if(temp!=null)MontageAssets.discard(this,temp);return;}
                    invalidateMontage();busy=false;clips.add(c);redraw();
                    scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
                });
            }catch(Exception|OutOfMemoryError e){
                if(temp!=null)MontageAssets.discard(this,temp);
                runOnUiThread(()->{if(!isDestroyed()){busy=false;redraw();notice.setText("No se pudo abrir el clip. "+(e.getMessage()==null?"":e.getMessage()));}});
            }
        });
    }
    private void gallery(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("video/*").addCategory(Intent.CATEGORY_OPENABLE);
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivityForResult(i,PICK);
    }
    @Override protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);if(result!=RESULT_OK||data==null)return;
        if(req==EDIT_PART){
            String id=data.getStringExtra("part");
            try{addSticker(MontageAssets.file(this,id,"webp"),MontageAssets.file(this,id,"opus"),data.getStringExtra("title"),id);}
            catch(Exception e){notice.setText("No se pudo recuperar el clip editado.");}
            return;
        }
        if(req!=PICK)return;
        ArrayList<Uri> uris=new ArrayList<>();if(data.getClipData()!=null){for(int i=0;i<data.getClipData().getItemCount();i++)uris.add(data.getClipData().getItemAt(i).getUri());}else if(data.getData()!=null)uris.add(data.getData());
        int slots=MontageTiming.CLIPS-clips.size();uris.removeIf(u->u==null||!"content".equals(u.getScheme()));if(uris.isEmpty()||slots<=0)return;boolean limited=uris.size()>slots;
        if(limited)uris.subList(slots,uris.size()).clear();
        busy=true;redraw();notice.setText("Abriendo videos…");
        worker.execute(()->{
            ArrayList<Clip> found=new ArrayList<>();int failures=0;
            for(Uri u:uris){
                MediaMetadataRetriever m=new MediaMetadataRetriever();
                try{m.setDataSource(this,u);String d=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);long total=Long.parseLong(d);if(total<MontageTiming.MIN||total>Integer.MAX_VALUE||m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)==null)throw new IOException("Video inválido");
                    String name="Video";try(Cursor cur=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(cur!=null&&cur.moveToFirst()&&cur.getString(0)!=null)name=cur.getString(0);}catch(Exception ignored){}
                    found.add(new Clip(u,name,(int)total));
                }catch(Exception e){failures++;}finally{try{m.release();}catch(Exception ignored){}}
            }
            final int skipped=failures;runOnUiThread(()->{if(isDestroyed())return;busy=false;if(!found.isEmpty()){invalidateMontage();clips.addAll(found);}redraw();if(skipped>0||limited)notice.setText((limited?"Máximo cinco clips. ":"")+(skipped>0?skipped+" video(s) no se pudieron abrir.":""));});
        });
    }
    private void move(int at,int delta){if(busy)return;invalidateMontage();Collections.swap(clips,at,at+delta);redraw();}
    private void invalidateMontage(){
        audio.stop();if(animation!=null)animation.stop();animation=null;preview.setImageDrawable(null);previewPanel.setVisibility(View.GONE);
        if(output!=null&&(!handedOff||isFinishing())){output.image().delete();if(output.audio()!=null)output.audio().delete();}
        output=null;handedOff=false;
    }
    private void compose(){
        if(busy||clips.size()<2||total()>MontageTiming.MAX)return;
        invalidateMontage();busy=true;redraw();notice.setText("Preparando montaje…");scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
        ArrayList<MontageRender.Part> parts=new ArrayList<>();for(Clip c:clips)parts.add(new MontageRender.Part(c.uri,c.name,c.start,c.length(),c.sound,c.sticker,c.track));
        worker.execute(()->{
            MontageRender.Output result=null;
            try{
                result=MontageRender.create(this,parts,msg->runOnUiThread(()->{if(!isDestroyed())notice.setText(msg);}));
                Drawable d=ImageDecoder.decodeDrawable(ImageDecoder.createSource(result.image()));
                if(!(d instanceof AnimatedImageDrawable drawable))throw new IOException("No se pudo abrir la animación montada");
                MontageRender.Output finalResult=result;
                runOnUiThread(()->{if(isDestroyed()){finalResult.image().delete();if(finalResult.audio()!=null)finalResult.audio().delete();return;}
                    output=finalResult;animation=drawable;animation.setRepeatCount(finalResult.audio()!=null?0:AnimatedImageDrawable.REPEAT_INFINITE);preview.setImageDrawable(animation);previewPanel.setVisibility(View.VISIBLE);busy=false;redraw();
                    previewPanel.post(()->{
                        if(isDestroyed()||output!=finalResult||!visible)return;
                        scroll.scrollTo(0,Math.max(0,previewPanel.getTop()-dp(40)));
                        playMontage();
                    });
                });
            }catch(Exception|OutOfMemoryError ex){
                if(result!=null){result.image().delete();if(result.audio()!=null)result.audio().delete();}
                runOnUiThread(()->{if(!isDestroyed()){busy=false;redraw();notice.setText("No se pudo unir: "+(ex.getMessage()==null?"memoria o formato no compatible":ex.getMessage()));}});
            }
        });
    }
    private void playMontage(){
        if(output==null||animation==null||!visible)return;
        animation.stop();
        if(output.audio()!=null)audio.play(output.audio(),()->{if(animation!=null){animation.stop();animation.start();}},notice::setText);
        else animation.start();
    }
    private void openEditor(){
        if(output==null||busy)return;
        handedOff=true;audio.stop();if(animation!=null)animation.stop();
        Intent i=new Intent(this,EditorActivity.class).putExtra("montage_file",output.image().getName());i.putExtra("montage",true);i.putExtra("name","Montaje");
        if(output.audio()!=null)i.putExtra("montage_audio",output.audio().getName());
        startActivity(i);
    }
    @Override public void onBackPressed(){
        if(busy){Toast.makeText(this,"Esperá a que termine el proceso",Toast.LENGTH_SHORT).show();return;}
        if(clips.isEmpty()){finish();return;}
        new BrandDialog(this).setTitle("¿Salir del montaje?").setMessage("Se perderá la selección de clips. Podés guardar el montaje como borrador desde el editor.").setNegativeButton("Seguir editando",null).setPositiveButton("Salir",(d,w)->finish()).show();
    }
    @Override protected void onResume(){super.onResume();visible=true;handedOff=false;}
    @Override protected void onPause(){super.onPause();visible=false;audio.stop();if(animation!=null)animation.stop();if(trimming!=null)trimming.dismiss();}
    @Override protected void onDestroy(){if(trimming!=null)trimming.dismiss();invalidateMontage();if(isFinishing())for(Clip c:clips)if(c.temp!=null)MontageAssets.discard(this,c.temp);worker.shutdownNow();handler.removeCallbacksAndMessages(null);super.onDestroy();}

    private void trim(Clip c){if(busy)return;audio.stop();if(animation!=null)animation.stop();new TrimDialog(c).show();}
    private final class TrimDialog {
        final ImageView localImage=new ImageView(MontageActivity.this);
        Workshop.Clip local;MediaPlayer localAudio;long startClock;int localPosition;
        final Runnable localTick=new Runnable(){
            public void run(){
                if(closed||!playing||local==null)return;
                int t=range.start()+(int)(SystemClock.uptimeMillis()-startClock);
                if(t>=range.end()){stop();seek(range.start());return;}
                seek(t);handler.postDelayed(this,20);
            }
        };
        Bitmap frameAt(int at){
            for(Workshop.Frame f:local.frames()){if(at<f.ms())return f.image();at-=f.ms();}
            return local.frames().get(local.frames().size()-1).image();
        }
        void loadSticker(){
            info.setText("Abriendo animación…");
            worker.execute(()->{
                try{
                    Workshop.Clip frames=MontageAssets.frames(MontageActivity.this,clip.uri,0,clip.total,256);
                    runOnUiThread(()->{
                        if(closed||isDestroyed()){Workshop.release(frames);return;}
                        local=frames;info.setText(clip.still?"Elegí cuánto tiempo se verá la imagen.":"");
                        play.setEnabled(true);load();seek(range.start());
                    });
                }catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(!closed)info.setText("No se pudo abrir la vista previa.");});}
            });
        }
        void startLocal(int token){
            if(closed||!playing||playbackId!=token)return;
            if(localAudio!=null)try{localAudio.start();}catch(Exception ignored){}
            startClock=SystemClock.uptimeMillis();localTick.run();
        }
        void playLocal(){
            if(playing){stop();return;}if(local==null)return;
            stop();int token=playbackId;playing=true;play.setText("Pausar");seek(range.start());
            if(clip.track==null||!clip.sound){startLocal(token);return;}
            try{
                MediaPlayer mp=new MediaPlayer();localAudio=mp;mp.setDataSource(MontageActivity.this,clip.track);
                mp.setOnPreparedListener(m->{
                    if(closed||token!=playbackId||m!=localAudio)return;
                    if(range.start()>=m.getDuration()){localAudio=null;m.release();startLocal(token);return;}
                    if(range.start()==0){startLocal(token);return;}
                    m.setOnSeekCompleteListener(done->{if(done==localAudio&&token==playbackId){done.setOnSeekCompleteListener(null);startLocal(token);}});
                    m.seekTo(range.start(),MediaPlayer.SEEK_CLOSEST);
                });
                mp.setOnErrorListener((m,w,x)->{if(m==localAudio){stop();info.setText("No se pudo escuchar el clip.");}return true;});
                mp.prepareAsync();
            }catch(Exception e){stop();info.setText("No se pudo escuchar el clip.");}
        }
        final Clip clip; AudioTrim.Range range;int lo,hi,window;volatile boolean closed;boolean updating,playing;
        final LinearLayout body=column(); final VideoView video=new VideoView(MontageActivity.this);
        final TextView values=label("",14,Brand.CYAN,false),info=label("",13,Brand.MUTED,false);
        final SeekBar explore=new SeekBar(MontageActivity.this);
        final Filmstrip strip=new Filmstrip();
        final Button play=button("Reproducir tramo",Brand.VIOLET,Brand.WHITE,this::play);
        MediaPlayer player;volatile int ticket=0;int playbackId;
        final Runnable tick=new Runnable(){public void run(){if(!playing||closed)return;if(video.getCurrentPosition()>=range.end()-20||!video.isPlaying()){stop();return;}strip.invalidate();handler.postDelayed(this,35);}};
        TrimDialog(Clip c){clip=c;range=new AudioTrim.Range(c.start,c.end);window=Math.min(c.total,Math.max(4000,c.length()*2));}
        void show(){
            body.setPadding(dp(14),dp(6),dp(14),dp(12));if(clip.sticker){localImage.setBackground(new Checks());localImage.setScaleType(ImageView.ScaleType.FIT_CENTER);attach(body,localImage,180);}
            else attach(body,video,180);attach(body,values,-2);attach(body,strip,80);
            attach(body,label("Deslizá los bordes o el tramo completo.",13,Brand.MUTED,false),-2);
            LinearLayout zoom=new LinearLayout(MontageActivity.this);for(int z:new int[]{-1,1}){Button b=button(z<0?"Acercar +":"Alejar −",Brand.CARD,Brand.WHITE,()->zoom(z));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(42),1);lp.rightMargin=dp(4);zoom.addView(b,lp);}attach(body,zoom,-2);
            attach(body,label("Mover tramo por todo el video",13,Brand.MUTED,false),-2);Brand.slider(explore);attach(body,explore,38);
            attach(body,play,46);play.setEnabled(false);attach(body,info,-2);
            ScrollView s=new ScrollView(MontageActivity.this);s.addView(body);
            trimming=new BrandDialog(MontageActivity.this).setTitle(clip.still?"Duración del sticker":"Recortar clip").setView(s).setNegativeButton("Cancelar",null).setPositiveButton("Aplicar",(d,w)->{invalidateMontage();clip.start=range.start();clip.end=range.end();redraw();}).show();
            trimming.setOnDismissListener(d->{closed=true;ticket++;stop();video.stopPlayback();strip.release();localImage.setImageDrawable(null);Workshop.release(local);local=null;trimming=null;});
            if(clip.sticker)loadSticker();else{
            video.setOnPreparedListener(mp->{if(closed)return;player=mp;mp.setVolume(clip.sound?1:0,clip.sound?1:0);play.setEnabled(true);seek(range.start());});
            video.setOnCompletionListener(mp->stop());video.setOnErrorListener((mp,w,x)->{stop();player=null;play.setEnabled(false);info.setText("No se pudo reproducir el original. Podés probar otro clip.");return true;});video.setVideoURI(clip.uri);}
            explore.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onStartTrackingTouch(SeekBar b){stop();}
                public void onProgressChanged(SeekBar b,int p,boolean user){if(!user||updating)return;range=AudioTrim.move(range,p,0,clip.total);recenter(false);refresh();seek(range.start());}
                public void onStopTrackingTouch(SeekBar b){load();seek(range.start());}
            });
            recenter(true);refresh();
        }
        void stop(){playbackId++;playing=false;handler.removeCallbacks(localTick);if(localAudio!=null){localAudio.release();localAudio=null;}handler.removeCallbacks(tick);try{video.pause();}catch(Exception ignored){}play.setText("Reproducir tramo");strip.invalidate();}
        void seek(int at){
            if(clip.sticker){if(local!=null&&!closed){localPosition=at;localImage.setImageBitmap(frameAt(at));strip.invalidate();}return;}
            if(player==null||closed)return;
            try{player.seekTo(Math.max(0,Math.min(clip.total-1,at)),MediaPlayer.SEEK_CLOSEST);}
            catch(IllegalStateException e){stop();info.setText("Volvé a abrir el recorte para reproducir el video.");}
        }
        void play(){
            if(clip.sticker){playLocal();return;}
            if(player==null||closed)return;if(playing){stop();return;}
            stop();MediaPlayer p=player;int request=playbackId;
            p.setOnSeekCompleteListener(mp->{if(closed||mp!=player||!playing||request!=playbackId)return;mp.setOnSeekCompleteListener(null);video.start();handler.postDelayed(tick,50);});
            playing=true;play.setText("Pausar");
            if(Math.abs(video.getCurrentPosition()-range.start())<=30){p.setOnSeekCompleteListener(null);video.start();handler.postDelayed(tick,50);}
            else{seek(range.start());handler.postDelayed(()->{if(playing&&!closed&&p==player&&request==playbackId&&!video.isPlaying()){p.setOnSeekCompleteListener(null);video.start();handler.postDelayed(tick,50);}},1200);}
        }
        void zoom(int direction){stop();window=Math.min(clip.total,Math.max(range.length(),direction<0?window/2:(int)Math.min(clip.total,window*2L)));recenter(true);refresh();}
        void recenter(boolean reload){window=Math.min(clip.total,Math.max(range.length(),window));lo=AudioTrim.centeredWindow(range.start(),range.end(),0,clip.total,window);hi=lo+window;if(reload)load();}
        void refresh(){values.setText("Inicio "+sec(range.start())+"  ·  Fin "+sec(range.end())+"\nTramo: "+sec(range.length()));updating=true;explore.setMax(clip.total-range.length());explore.setProgress(range.start());updating=false;strip.invalidate();}
        void load(){
            int seq=++ticket,l=lo,h=hi;
            if(clip.sticker){
                if(local==null)return;
                strip.thumbs=new Bitmap[5];
                for(int i=0;i<5;i++)strip.thumbs[i]=frameAt(l+(h-l)*(2*i+1)/10);
                strip.invalidate();return;
            }
            worker.execute(()->{
                Bitmap[] b=new Bitmap[5];MediaMetadataRetriever m=new MediaMetadataRetriever();
                try{m.setDataSource(MontageActivity.this,clip.uri);for(int k=0;k<b.length;k++){if(closed||seq!=ticket)break;long ms=l+(long)(h-l)*(2*k+1)/(2*b.length);b[k]=m.getScaledFrameAtTime(ms*1000L,MediaMetadataRetriever.OPTION_CLOSEST,120,90);}}
                catch(Exception ignored){}finally{try{m.release();}catch(Exception ignored){}}
                runOnUiThread(()->{if(closed||seq!=ticket||isDestroyed()){for(Bitmap f:b)if(f!=null)f.recycle();return;}strip.release();strip.thumbs=b;strip.invalidate();});
            });
        }
        final class Filmstrip extends View {
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
            Bitmap[] thumbs;int mode,down;AudioTrim.Range original;
            Filmstrip(){super(MontageActivity.this);setContentDescription("Línea de recorte. Arrastrá los bordes o el centro.");setFocusable(true);}
            void release(){if(!clip.sticker&&thumbs!=null)for(Bitmap b:thumbs)if(b!=null)b.recycle();thumbs=null;}
            float x(int ms){return dp(10)+(getWidth()-dp(20))*(float)(ms-lo)/Math.max(1,hi-lo);}
            int ms(float x){return AudioTrim.clamp(lo+Math.round((x-dp(10))*(hi-lo)/(float)Math.max(1,getWidth()-dp(20))),lo,hi);}
            @Override protected void onDraw(Canvas c){
                float left=dp(10),right=getWidth()-dp(10),top=dp(8),bottom=getHeight()-dp(18);
                p.setColor(Brand.INK);c.drawRoundRect(left,top,right,bottom,dp(8),dp(8),p);
                if(thumbs!=null){float w=(right-left)/thumbs.length;for(int i=0;i<thumbs.length;i++){if(thumbs[i]!=null)c.drawBitmap(thumbs[i],null,new RectF(left+i*w,top,left+(i+1)*w,bottom),p);}}
                float a=x(range.start()),b=x(range.end());p.setColor(0xb8000000);c.drawRect(left,top,a,bottom,p);c.drawRect(b,top,right,bottom,p);
                p.setColor(0x3322e4ed);c.drawRect(a,top,b,bottom,p);p.setColor(Brand.CYAN);c.drawRect(a-dp(3),top,a+dp(3),bottom,p);p.setColor(Brand.PINK);c.drawRect(b-dp(3),top,b+dp(3),bottom,p);
                if(playing){p.setColor(Brand.WHITE);float x=x(clip.sticker?localPosition:video.getCurrentPosition());if(x>=left&&x<=right)c.drawRect(x-1,top,x+1,bottom,p);}
                p.setColor(Brand.MUTED);p.setTextSize(dp(10));c.drawText(sec(lo),left,getHeight()-dp(3),p);String end=sec(hi);c.drawText(end,right-p.measureText(end),getHeight()-dp(3),p);
            }
            @Override public boolean onTouchEvent(android.view.MotionEvent e){
                int t=ms(e.getX());
                switch(e.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:
                        getParent().requestDisallowInterceptTouchEvent(true);stop();original=range;down=t;float a=Math.abs(e.getX()-x(range.start())),b=Math.abs(e.getX()-x(range.end()));
                        mode=Math.min(a,b)<=dp(18)?(a<=b?1:2):e.getX()>=x(range.start())&&e.getX()<=x(range.end())?3:4;
                        if(mode==4){range=AudioTrim.move(range,t-range.length()/2,lo,hi);original=range;mode=3;down=t;refresh();seek(range.start());}
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        range=mode==1?AudioTrim.resize(original,true,t,lo,hi,MontageTiming.MIN,MontageTiming.MAX):mode==2?AudioTrim.resize(original,false,t,lo,hi,MontageTiming.MIN,MontageTiming.MAX):AudioTrim.move(original,original.start()+t-down,lo,hi);
                        refresh();return true;
                    case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:
                        getParent().requestDisallowInterceptTouchEvent(false);seek(mode==2?range.end()-1:range.start());performClick();return true;
                    default:return true;
                }
            }
            @Override public boolean performClick(){super.performClick();return true;}
        }
    }
    private final class Checks extends Drawable {
        final Paint paint=new Paint();
        @Override public void draw(Canvas c){Rect b=getBounds();int side=dp(10);for(int y=b.top;y<b.bottom;y+=side)for(int x=b.left;x<b.right;x+=side){paint.setColor(((x-b.left)/side+(y-b.top)/side)%2==0?0xff483852:0xff35293f);c.drawRect(x,y,Math.min(b.right,x+side),Math.min(b.bottom,y+side),paint);}}
        @Override public void setAlpha(int a){}@Override public void setColorFilter(ColorFilter f){}@Override public int getOpacity(){return PixelFormat.OPAQUE;}
    }
}
