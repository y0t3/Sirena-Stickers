package com.sirena.stickers;
import android.app.*;
import android.content.*;
import android.media.*;
import android.net.Uri;
import android.os.Build;
import android.widget.*;
import java.io.*;
import java.util.concurrent.ExecutorService;

final class AudioActions {
    static final int INTERNET=411,LIBRARY=412,LOCAL=413;
    record Pick(Uri uri,String label,int start,int end){Pick(Uri uri,String label,int start){this(uri,label,start,0);}}
    interface Report{void show(String text);}
    static void internet(Activity a){
        new BrandDialog(a).setTitle("Buscar audio en Internet").setItems(new String[]{"Navegador","Pegar enlace de audio o video"},(d,i)->{
            if(i==0)a.startActivityForResult(new Intent(a,BrowserActivity.class).putExtra("audio_mode",true),INTERNET);
            else{
                EditText url=new EditText(a);Brand.field(url);url.setSingleLine(true);url.setHint("https://…");url.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
                ClipboardManager cm=(ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE);
                if(cm!=null&&cm.hasPrimaryClip()){ClipData data=cm.getPrimaryClip();if(data!=null&&data.getItemCount()>0){CharSequence value=data.getItemAt(0).coerceToText(a);url.setText(LinkImport.extract(value==null?"":value.toString()));}}
                new BrandDialog(a).setTitle("Enlace público").setView(url).setNegativeButton("Cancelar",null).setPositiveButton("Obtener",(x,w)->{
                    String value=LinkImport.extract(url.getText().toString());if(!BrowserLinks.https(value)){Toast.makeText(a,"Pegá un enlace HTTPS válido",Toast.LENGTH_SHORT).show();return;}
                    a.startActivityForResult(new Intent(a,BrowserActivity.class).putExtra("audio_mode",true).putExtra("audio_paste",true).putExtra("browser_url",value),INTERNET);
                }).show();
            }
        }).setNegativeButton("Cancelar",null).show();
    }
    static void library(Activity a){a.startActivityForResult(new Intent(a,AudioLibraryActivity.class).putExtra("pick",true),LIBRARY);}
    static void local(Activity a){a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("audio/*").addCategory(Intent.CATEGORY_OPENABLE),LOCAL);}
    static Pick result(Activity a,int req,Intent data)throws Exception{
        if(data==null)return null;
        if(req==INTERNET)return new Pick(Uri.fromFile(AudioImport.file(a,data.getStringExtra("audio_id"))),"Audio de Internet",data.getIntExtra("range_start_ms",data.getIntExtra("initial_position_ms",0)),data.getIntExtra("end_position_ms",0));
        if(req==LIBRARY){File source=AudioStore.file(a,data.getStringExtra("library_id"));if(!source.isFile())throw new IOException("El audio ya no existe");
            File copy=File.createTempFile("library-", ".opus",a.getCacheDir());try(InputStream in=new FileInputStream(source)){PackStore.write(copy,PackStore.read(in,StickerSound.MAX));}return new Pick(Uri.fromFile(copy),data.getStringExtra("library_name"),0);}
        if(req==LOCAL&&data.getData()!=null){try{a.getContentResolver().takePersistableUriPermission(data.getData(),Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}return new Pick(data.getData(),"Audio del celular",0);}
        return null;
    }
    static int duration(Context c,Uri uri){MediaMetadataRetriever m=new MediaMetadataRetriever();try{m.setDataSource(c,uri);String d=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);return d==null?0:(int)Math.min(Integer.MAX_VALUE,Long.parseLong(d));}catch(Exception ignored){return 0;}finally{try{m.release();}catch(Exception ignored){}}}
    static void save(Activity a,ExecutorService worker,Uri uri,int start,int length,int volume,Report report){
        save(a,worker,uri,start,length,volume,1f,Integer.MAX_VALUE,VoiceEffect.ORIGINAL,report);
    }
    static void save(Activity a,ExecutorService worker,Uri uri,int start,int length,int volume,float speed,int maxSource,VoiceEffect.Settings effect,Report report){
        if(uri==null){report.show("Elegí un audio primero.");return;}
        EditText name=new EditText(a);Brand.field(name);name.setSingleLine(true);name.setHint("Ej.: Risa, aplauso, frase…");name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(80)});
        new BrandDialog(a).setTitle("Guardar recorte en Mis audios").setView(name).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w)->{
            String title=name.getText().toString().trim();final String label=title.isEmpty()?"Audio":title;report.show("Guardando audio…");
            worker.execute(()->{String msg;try{byte[] clip=StickerSound.createEdited(a,uri,start,length,0,volume,speed,maxSource,effect);AudioStore.save(a,label,clip);msg="Audio guardado en Mis audios.";}catch(Exception ex){msg=ex.getMessage();}final String answer=msg;a.runOnUiThread(()->{if(!a.isDestroyed())report.show(answer==null?"No se pudo guardar":answer);});});
        }).show();
    }
    static void saveTemporal(Activity a,ExecutorService worker,Uri uri,int start,TemporalMap map,int volume,VoiceEffect.Settings effect,Report report){
        EditText name=new EditText(a);Brand.field(name);name.setSingleLine(true);name.setHint("Nombre del audio editado");
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(80)});
        new BrandDialog(a).setTitle("Guardar sonido editado").setView(name).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w)->{
            String title=name.getText().toString().trim();String label=title.isEmpty()?"Audio":title;report.show("Guardando sonido…");
            worker.execute(()->{String msg;try{AudioStore.save(a,label,StickerSound.createTemporal(a,uri,start,map,volume,effect));msg="Audio guardado en Mis audios.";}catch(Exception ex){msg=ex.getMessage();}String answer=msg;a.runOnUiThread(()->{if(!a.isDestroyed())report.show(answer==null?"No se pudo guardar":answer);});});
        }).show();
    }
    static final class Player {
        final Activity a;MediaPlayer player;File temp;int generation;
        Player(Activity a){this.a=a;}
        void stop(){generation++;if(player!=null){try{player.release();}catch(Exception ignored){}player=null;}if(temp!=null){temp.delete();temp=null;}}
        void play(File file,Runnable onStart,Report report){
            stop();try{player=new MediaPlayer();MediaPlayer current=player;current.setDataSource(file.getAbsolutePath());
                current.setOnPreparedListener(m->{if(m!=player)return;onStart.run();m.start();});
                current.setOnCompletionListener(m->{if(m==player)stop();});
                current.setOnErrorListener((m,w,x)->{if(m==player){stop();report.show("No se pudo reproducir el audio");}return true;});
                current.prepareAsync();
            }catch(Exception ex){stop();report.show("No se pudo reproducir el audio");}
        }
        void bytes(byte[] data,Runnable onStart,Report report){
            stop();try{File f=File.createTempFile("clip-", ".opus",a.getCacheDir());PackStore.write(f,data);play(f,onStart,report);temp=f;}catch(Exception ex){stop();report.show("No se pudo preparar el audio");}
        }
        void sampleTemporal(ExecutorService worker,Uri uri,int start,TemporalMap map,int volume,VoiceEffect.Settings effect,Report report){
            stop();int token=generation;report.show("Preparando sonido editado…");
            worker.execute(()->{try{
                byte[] clip=StickerSound.createTemporal(a,uri,start,map,volume,effect);
                a.runOnUiThread(()->{if(!a.isDestroyed()&&token==generation){report.show("Escuchando sonido editado");bytes(clip,()->{},report);}});
            }catch(Exception ex){a.runOnUiThread(()->{if(!a.isDestroyed()&&token==generation)report.show(ex.getMessage()==null?"No se pudo leer audio":ex.getMessage());});}});
        }
        void sample(ExecutorService worker,Uri uri,int start,int len,int volume,Report report){
            sample(worker,uri,start,len,volume,1f,Integer.MAX_VALUE,VoiceEffect.ORIGINAL,report);
        }
        void sample(ExecutorService worker,Uri uri,int start,int len,int volume,float speed,int maxSource,VoiceEffect.Settings effect,Report report){
            if(uri==null){report.show("Elegí un audio primero.");return;}
            stop();int token=generation;report.show("Preparando recorte…");
            worker.execute(()->{try{byte[] clip=StickerSound.createEdited(a,uri,start,len,0,volume,speed,maxSource,effect);a.runOnUiThread(()->{if(!a.isDestroyed()&&token==generation){report.show("Escuchando recorte");bytes(clip,()->{},report);}});}catch(Exception ex){a.runOnUiThread(()->{if(!a.isDestroyed()&&token==generation)report.show(ex.getMessage()==null?"No se pudo leer audio":ex.getMessage());});}});
        }
    }
}
