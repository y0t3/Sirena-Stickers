package com.sirena.stickers;

import android.content.*;
import android.graphics.BitmapFactory;
import android.net.Uri;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;

/** Only the app's saved, user-facing records and their referenced assets belong in a backup. */
final class BackupData {
    record Inventory(List<BackupArchive.Key> items,Set<String> files,long bytes){}
    record Plan(Inventory source,List<BackupArchive.Key> add,Set<String> favorites,String quality){}
    static String counts(List<BackupArchive.Key> items){
        int[] n=new int[4];for(BackupArchive.Key k:items)for(int i=0;i<4;i++)if(k.group().equals(BackupArchive.GROUPS[i]))n[i]++;
        return n[0]+" stickers · "+n[1]+" packs\n"+n[2]+" audios · "+n[3]+" borradores";
    }
    static byte[] read(File root,String name)throws IOException{
        int max=(int)BackupArchive.limit(name);
        try(InputStream in=new FileInputStream(new File(root,name))){return PackStore.read(in,max);}
    }
    static JSONObject json(File root,String name)throws Exception{return new JSONObject(new String(read(root,name),StandardCharsets.UTF_8));}
    static Inventory scan(File root,boolean validate)throws Exception{
        ArrayList<BackupArchive.Key> keys=new ArrayList<>();Set<String> files=new LinkedHashSet<>();long size=0;
        for(String group:BackupArchive.GROUPS){
            File base=new File(root,group);if(!base.exists())continue;
            File[] all=base.listFiles();if(all==null)throw new IOException("No se pudo leer la biblioteca.");
            for(File f:all){
                String filename=f.getName();String id;
                if(group.equals("packs")||group.equals("drafts")){
                    if(!f.isDirectory()||!filename.matches(BackupArchive.ID))continue;
                    id=filename;
                }else{
                    String ext=group.equals("singles")?".webp":".opus";
                    if(!filename.endsWith(ext)||!f.isFile())continue;
                    id=filename.substring(0,filename.length()-ext.length());if(!id.matches(BackupArchive.ID))continue;
                }
                BackupArchive.Key k=new BackupArchive.Key(group,id);keys.add(k);String prefix=k.prefix();
                if(group.equals("packs"))pack(root,prefix+"/",files,validate);
                else if(group.equals("drafts"))draft(root,prefix+"/",files);
                else{
                    if(group.equals("singles")){
                        files.add(prefix+".webp");
                        if(validate)PackStore.validate(read(root,prefix+".webp"));
                    }
                    if(new File(root,prefix+".txt").isFile())files.add(prefix+".txt");
                    if(group.equals("audio-library")||new File(root,prefix+".opus").exists()){
                        files.add(prefix+".opus");
                        if(validate)StickerSound.validate(read(root,prefix+".opus"));
                    }
                }
            }
        }
        for(String name:files){
            long max=BackupArchive.limit(name);File f=new File(root,name);
            if(!f.isFile()||f.length()>max||f.length()==0&&!name.endsWith(".txt"))throw new IOException("Falta un archivo de la biblioteca o está dañado.");
            size+=f.length();
        }
        return new Inventory(keys,files,size);
    }
    static void pack(File root,String prefix,Set<String> files,boolean validate)throws Exception{
        JSONObject j=json(root,prefix+"pack.json");files.add(prefix+"pack.json");files.add(prefix+"tray.png");
        int count=j.getInt("count");boolean animated=j.getBoolean("animated");j.getString("name");
        if(validate){
            BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
            BitmapFactory.decodeFile(new File(root,prefix+"tray.png").getAbsolutePath(),o);
            if(o.outWidth!=96||o.outHeight!=96)throw new IOException("Portada de pack inválida.");
        }
        List<Integer> slots=PackSlots.legacy(count);JSONArray arr=j.optJSONArray("slots");
        if(arr!=null){
            ArrayList<Integer> values=new ArrayList<>();for(int i=0;i<arr.length();i++)values.add(arr.getInt(i));
            slots=PackSlots.validate(values,count,j.optInt("next_slot",count+1));
        }
        for(int slot:slots){
            String image=prefix+PackSlots.image(slot),sound=prefix+PackSlots.audio(slot);
            files.add(image);
            if(validate&&PackStore.validate(read(root,image))!=animated)throw new IOException("Contenido de pack incompatible.");
            if(new File(root,sound).exists()){files.add(sound);if(validate)StickerSound.validate(read(root,sound));}
        }
    }
    static void draft(File root,String prefix,Set<String> files)throws Exception{
        JSONObject j=json(root,prefix+"state.json");files.add(prefix+"state.json");
        String kind=j.getString("kind");
        if(j.getInt("version")!=1||(!kind.equals("text")&&!kind.equals("media")))throw new IOException("Versión de proyecto incompatible.");
        if(kind.equals("media")&&j.optString("source").isEmpty())throw BackupArchive.invalid();
        for(String key:new String[]{"source","audio","originalAudio","cutout"}){
            String asset=j.optString(key,"");if(asset.isEmpty())continue;
            String tag=key.equals("cutout")?"cut":key.equals("originalAudio")?"original":key;
            if(!asset.matches(tag+"-"+BackupArchive.ID+"\\.[a-z0-9]{1,8}"))throw BackupArchive.invalid();
            files.add(prefix+asset);
        }
        JSONArray layers=j.optJSONArray("layers");
        if(layers!=null){
            if(layers.length()>LayerStack.MAX_LAYERS)throw BackupArchive.invalid();
            for(int i=0;i<layers.length();i++){
                JSONObject layer=layers.getJSONObject(i);String asset=layer.optString("asset","");
                if(asset.isEmpty()){layer.getString("text");continue;}
                if(!asset.matches("layer-"+BackupArchive.ID+"\\.[a-z0-9]{1,8}"))throw BackupArchive.invalid();
                files.add(prefix+asset);
            }
        }
        if(j.optInt("soundMode")==2&&j.optString("audio","").isEmpty())throw BackupArchive.invalid();
    }
    static Inventory export(Context c,Uri uri,Consumer<Long> progress)throws Exception{
        synchronized(DraftStore.class){synchronized(PackStore.class){
            Inventory data=scan(c.getFilesDir(),true);
            if(data.items().isEmpty())throw new IOException("Todavía no hay contenido para copiar.");
            JSONArray favorites=new JSONArray();
            for(BackupArchive.Key k:data.items())if(k.group().equals("singles")&&StickerGallery.favorite(c,k.id()))favorites.put(k.id());
            byte[] prefs=new JSONObject().put("favorites",favorites).put("quality",DownloadQuality.mode(c)).toString().getBytes(StandardCharsets.UTF_8);
            try(OutputStream out=c.getContentResolver().openOutputStream(uri,"wt")){
                if(out==null)throw new IOException("No se puede guardar en esta ubicación.");
                BackupArchive.write(out,c.getFilesDir(),data.files(),prefs,progress);
            }
            return data;
        }}
    }
    static Plan check(Context c,Uri uri,File stage,Consumer<Long> progress)throws Exception{
        Set<String> files;
        try(InputStream in=c.getContentResolver().openInputStream(uri)){
            if(in==null)throw new IOException("No se pudo abrir el archivo.");
            files=BackupArchive.read(in,stage,progress);
        }
        progress.accept(-1L);
        Inventory source=scan(stage,true);
        if(source.items().isEmpty()||!files.equals(source.files()))throw BackupArchive.invalid();
        JSONObject settings=json(stage,BackupArchive.SETTINGS);
        String quality=settings.getString("quality");
        if(!Arrays.asList("balanced","fast","original").contains(quality))throw BackupArchive.invalid();
        Set<String> favorites=new HashSet<>();
        JSONArray fav=settings.getJSONArray("favorites");for(int i=0;i<fav.length();i++){
            String id=fav.getString(i);
            if(!id.matches(BackupArchive.ID)||!files.contains("singles/"+id+".webp"))throw BackupArchive.invalid();
            favorites.add(id);
        }
        List<BackupArchive.Key> add=new ArrayList<>();
        for(BackupArchive.Key k:source.items())if(!k.exists(c.getFilesDir()))add.add(k);
        return new Plan(source,add,favorites,quality);
    }
    static void restore(Context c,File stage,Plan plan)throws Exception{
        synchronized(DraftStore.class){synchronized(PackStore.class){
            SharedPreferences favorites=StickerGallery.prefs(c);
            SharedPreferences quality=c.getSharedPreferences("download_quality",Context.MODE_PRIVATE);
            BackupArchive.install(stage,c.getFilesDir(),plan.add(),()->{
                SharedPreferences.Editor edit=favorites.edit(),undo=favorites.edit();
                for(BackupArchive.Key k:plan.add())if(k.group().equals("singles")){
                    if(favorites.contains(k.id()))undo.putBoolean(k.id(),favorites.getBoolean(k.id(),false));else undo.remove(k.id());
                    if(plan.favorites().contains(k.id()))edit.putBoolean(k.id(),true);else edit.remove(k.id());
                }
                boolean initQuality=!quality.contains("mode");
                if(!edit.commit()||initQuality&&!quality.edit().putString("mode",plan.quality()).commit()){
                    undo.commit();if(initQuality)quality.edit().remove("mode").commit();
                    throw new IOException("No se pudieron restaurar las preferencias.");
                }
            });
        }}
        for(BackupArchive.Key k:plan.add())if(k.group().equals("packs"))try{PackStore.notifyChange(c,k.id());}catch(RuntimeException ignored){}
    }
}
