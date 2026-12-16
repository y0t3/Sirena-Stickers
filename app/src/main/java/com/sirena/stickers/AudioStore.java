package com.sirena.stickers;
import android.content.Context;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
final class AudioStore {
    record Item(String id,String name){}
    static File root(Context c){File d=new File(c.getFilesDir(),"audio-library");d.mkdirs();return d;}
    static File file(Context c,String id){if(id==null||!id.matches("[a-f0-9]{32}"))throw new IllegalArgumentException("Audio inválido");return new File(root(c),id+".opus");}
    static File title(Context c,String id){file(c,id);return new File(root(c),id+".txt");}
    static void save(Context c,String name,byte[] clip)throws Exception{
        StickerSound.validate(clip);if(clip==null)throw new IOException("Audio vacío");
        String id=UUID.randomUUID().toString().replace("-","");File dest=file(c,id),tmp=new File(root(c),id+".tmp");
        try{PackStore.write(tmp,clip);PackStore.write(title(c,id),name.getBytes(StandardCharsets.UTF_8));if(!tmp.renameTo(dest))throw new IOException("No se pudo guardar el audio");}
        finally{tmp.delete();if(!dest.exists())title(c,id).delete();}
    }
    static List<Item> list(Context c){
        ArrayList<Item> out=new ArrayList<>();File[] all=root(c).listFiles();if(all==null)return out;
        Arrays.sort(all,Comparator.comparingLong(File::lastModified).reversed());
        for(File f:all)if(f.getName().matches("[a-f0-9]{32}\\.opus")){String id=f.getName().substring(0,32),name="Audio";try(InputStream in=new FileInputStream(title(c,id))){name=new String(PackStore.read(in,2048),StandardCharsets.UTF_8);}catch(Exception ignored){}out.add(new Item(id,name));}
        return out;
    }
    static void delete(Context c,String id)throws IOException{File f=file(c,id);if(f.exists()&&!f.delete())throw new IOException("No se pudo eliminar");title(c,id).delete();}
}
