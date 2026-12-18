package com.sirena.stickers;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.AtomicFile;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** A project has its own local assets, independent from downloads, cache or gallery permissions.
 * State is committed atomically only after all required assets have been written. */
final class DraftStore {
    static final long MAX_MEDIA=512L*1024*1024;
    record Draft(String id,JSONObject state,long updated){
        String title(){return state.optString("title","Sin título");}
        boolean text(){return state.optString("kind").equals("text");}
    }
    static File root(Context c){File f=new File(c.getFilesDir(),"drafts");f.mkdirs();return f;}
    static File dir(Context c,String id){if(id==null||!id.matches("[a-f0-9]{32}"))throw new IllegalArgumentException("Borrador inválido");return new File(root(c),id);}
    static String newId(){return UUID.randomUUID().toString().replace("-","");}
    static AtomicFile stateFile(File d){return new AtomicFile(new File(d,"state.json"));}
    static JSONObject read(File f)throws Exception{byte[] bytes=stateFile(f).readFully();if(bytes.length>4*1024*1024)throw new IOException("Borrador demasiado grande");return new JSONObject(new String(bytes,StandardCharsets.UTF_8));}
    static Draft get(Context c,String id)throws Exception{File f=dir(c,id);JSONObject s=read(f);if(s.optInt("version")!=1)throw new IOException("Versión de borrador no compatible");return new Draft(id,s,new File(f,"state.json").lastModified());}
    static List<Draft> list(Context c){
        ArrayList<Draft> out=new ArrayList<>();File[] files=root(c).listFiles();if(files!=null)for(File f:files)if(f.isDirectory()&&f.getName().matches("[a-f0-9]{32}"))try{out.add(get(c,f.getName()));}catch(Exception ignored){}
        out.sort(Comparator.comparingLong(Draft::updated).reversed());return out;
    }
    static File asset(Context c,Draft d,String key)throws IOException{
        String name=d.state().optString(key,"");if(name.isEmpty())return null;
        if(!name.matches("(source|audio|original|cut)-[a-f0-9]{32}\\.[a-z0-9]{1,8}"))throw new IOException("Archivo de borrador inválido");
        File f=new File(dir(c,d.id()),name);if(!f.isFile())throw new IOException("Falta un archivo del borrador");return f;
    }
    static File layerAsset(Context c,Draft d,String name)throws IOException{
        if(!name.matches("layer-[a-f0-9]{32}\\.[a-z0-9]{1,8}"))throw new IOException("Archivo de capa inválido");
        File f=new File(dir(c,d.id()),name);if(!f.isFile())throw new IOException("Falta un archivo de capa");return f;
    }
    static Uri uri(Context c,Draft d,String key)throws IOException{File f=asset(c,d,key);return f==null?null:Uri.fromFile(f);}
    static Bitmap cutout(Context c,Draft d)throws IOException{File f=asset(c,d,"cutout");if(f==null)return null;Bitmap b=BitmapFactory.decodeFile(f.getPath());if(b==null)throw new IOException("No se pudo recuperar el recorte");return b;}
    static String extension(Context c,Uri uri,boolean video,boolean audio){
        String mime=c.getContentResolver().getType(uri);String segment=uri.getLastPathSegment();
        if(segment!=null){int dot=segment.lastIndexOf('.');if(dot>=0){String ext=segment.substring(dot+1).toLowerCase(Locale.ROOT);if(ext.matches("jpg|jpeg|png|webp|gif|heic|heif|bmp|avif|mp4|m4v|mov|mkv|webm|3gp|mp3|aac|m4a|wav|ogg|opus|flac|amr"))return ext;}}
        if(mime!=null){String e=android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(mime);if(e!=null&&e.matches("[a-z0-9]{1,8}"))return e;}
        return audio?"m4a":video?"mp4":"png";
    }
    static String copy(Context c,File folder,Uri uri,String prefix,boolean video,boolean audio,List<File> staged)throws Exception{
        if(uri==null)return "";
        if("file".equals(uri.getScheme())&&uri.getPath()!=null){
            File src=new File(uri.getPath());if(folder.getCanonicalFile().equals(src.getCanonicalFile().getParentFile())&&src.getName().matches(prefix+"-[a-f0-9]{32}\\.[a-z0-9]{1,8}")&&src.isFile())return src.getName();
        }
        File out=new File(folder,prefix+"-"+newId()+"."+extension(c,uri,video,audio));staged.add(out);
        try(InputStream in=c.getContentResolver().openInputStream(uri);FileOutputStream dst=new FileOutputStream(out)){
            if(in==null)throw new IOException("No se pudo abrir el archivo original");byte[] b=new byte[65536];long total=0;int n;while((n=in.read(b))!=-1){total+=n;if(total>MAX_MEDIA)throw new IOException("El archivo supera 512 MB para un borrador local.");dst.write(b,0,n);}if(total==0)throw new IOException("Archivo vacío");dst.getFD().sync();
        }return out.getName();
    }
    static Draft save(Context c,String id,JSONObject state,Uri source,boolean video,Uri audio,Bitmap cut)throws Exception{
        return save(c,id,state,source,video,audio,cut,Collections.emptyList());
    }
    static synchronized Draft save(Context c,String id,JSONObject state,Uri source,boolean video,Uri audio,Bitmap cut,List<LayerStack.Layer> layers)throws Exception{
        return save(c,id,state,source,video,audio,cut,layers,null);
    }
    static synchronized Draft save(Context c,String id,JSONObject state,Uri source,boolean video,Uri audio,Bitmap cut,List<LayerStack.Layer> layers,Uri originalAudio)throws Exception{
        if(id==null)id=newId();File folder=dir(c,id);if(!folder.isDirectory()&&!folder.mkdirs())throw new IOException("No se pudo crear el borrador");
        ArrayList<File> staged=new ArrayList<>();boolean committed=false;
        try{
            state.put("version",1);state.put("source",copy(c,folder,source,"source",video,false,staged));
            state.put("audio",copy(c,folder,audio,"audio",false,true,staged));state.put("originalAudio",copy(c,folder,originalAudio,"original",false,true,staged));String png="";
            if(cut!=null){File f=new File(folder,"cut-"+newId()+".png");staged.add(f);try(FileOutputStream out=new FileOutputStream(f)){if(!cut.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("No se pudo guardar el recorte");out.getFD().sync();}png=f.getName();}
            state.put("cutout",png);
            JSONArray layerData=new JSONArray();Set<String> layerFiles=new HashSet<>();
            for(LayerStack.Layer l:layers){JSONObject j=l.json();String asset=copy(c,folder,l.uri,"layer",l.video,false,staged);j.put("asset",asset);layerData.put(j);if(!asset.isEmpty())layerFiles.add(asset);}
            state.put("layers",layerData);
            AtomicFile atomic=stateFile(folder);FileOutputStream out=atomic.startWrite();
            try{out.write(state.toString().getBytes(StandardCharsets.UTF_8));atomic.finishWrite(out);}catch(Exception e){atomic.failWrite(out);throw e;}
            committed=true;
            Draft verified=get(c,id);if(!verified.state().toString().equals(state.toString()))throw new IOException("No se pudo verificar la escritura del borrador");
            // Old assets are obsolete only after new state is safely readable.
            Set<String> used=new HashSet<>(Arrays.asList(state.optString("source"),state.optString("audio"),state.optString("originalAudio"),state.optString("cutout")));used.addAll(layerFiles);
            File[] files=folder.listFiles();if(files!=null)for(File f:files)if(f.getName().matches("(source|audio|original|cut|layer)-[a-f0-9]{32}\\.[a-z0-9]{1,8}")&&!used.contains(f.getName()))f.delete();
            return verified;
        }finally{if(!committed){for(File f:staged)f.delete();if(!new File(folder,"state.json").exists())folder.delete();}}
    }
    static synchronized void delete(Context c,String id)throws IOException{File folder=dir(c,id);File[] files=folder.listFiles();if(files!=null)for(File f:files)if(!f.delete())throw new IOException("No se pudo eliminar el borrador");if(folder.exists()&&!folder.delete())throw new IOException("No se pudo eliminar el borrador");}
}
