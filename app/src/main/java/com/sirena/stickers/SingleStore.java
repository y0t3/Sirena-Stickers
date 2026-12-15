package com.sirena.stickers;
import android.content.Context;
import android.net.Uri;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

final class SingleStore {
    record Item(String id,String name,boolean animated){}
    static File root(Context c){File d=new File(c.getFilesDir(),"singles");d.mkdirs();return d;}
    static File file(Context c,String id){if(!id.matches("[a-f0-9]{32}"))throw new IllegalArgumentException("Sticker inválido");return new File(root(c),id+".webp");}
    static File nameFile(Context c,String id){file(c,id);return new File(root(c),id+".txt");}
    static File soundFile(Context c,String id){file(c,id);return new File(root(c),id+".opus");}
    static byte[] sound(Context c,String id)throws IOException{File f=soundFile(c,id);if(!f.isFile())return null;try(InputStream in=new FileInputStream(f)){return PackStore.read(in,StickerSound.MAX);}}
    static Item save(Context c,String name,byte[] b)throws Exception{return save(c,name,b,null);}
    static Item save(Context c,String name,byte[] b,byte[] audio)throws Exception{StickerSound.validate(audio);
        boolean animated=PackStore.validate(b);String id=UUID.randomUUID().toString().replace("-","");
        File dest=file(c,id),tmp=new File(root(c),id+".tmp");
        try{PackStore.write(tmp,b);PackStore.write(nameFile(c,id),name.getBytes(StandardCharsets.UTF_8));if(audio!=null)PackStore.write(soundFile(c,id),audio);if(!tmp.renameTo(dest))throw new IOException("No se pudo guardar");return new Item(id,name,animated);}
        finally{tmp.delete();if(!dest.exists()){nameFile(c,id).delete();soundFile(c,id).delete();}}
    }
    static byte[] bytes(Context c,String id)throws IOException{try(InputStream in=new FileInputStream(file(c,id))){return PackStore.read(in,PackStore.MAX_ANIM);}}
    static List<Item> list(Context c){
        List<Item> result=new ArrayList<>();File[] files=root(c).listFiles();if(files==null)return result;
        Arrays.sort(files,Comparator.comparingLong(File::lastModified).reversed());
        for(File f:files)if(f.getName().matches("[a-f0-9]{32}\\.webp"))try{
            String id=f.getName().substring(0,32),name="Sticker";
            if(nameFile(c,id).exists())try(InputStream in=new FileInputStream(nameFile(c,id))){name=new String(PackStore.read(in,2048),StandardCharsets.UTF_8);}
            // Existing files were validated before writing; read animation flag from VP8X.
            boolean animated=false;try(InputStream in=new FileInputStream(f)){byte[] h=new byte[21];int n=0,k;while(n<h.length&&(k=in.read(h,n,h.length-n))>0)n+=k;animated=n==21&&PackStore.tag(h,12,"VP8X")&&(h[20]&2)!=0;}
            result.add(new Item(id,name,animated));
        }catch(Exception ignored){}
        return result;
    }
    static void delete(Context c,String id)throws IOException{File f=file(c,id);if(f.exists()&&!f.delete())throw new IOException("No se pudo eliminar");nameFile(c,id).delete();soundFile(c,id).delete();}
    static void export(Context c,String id,Uri uri)throws IOException{
        try(OutputStream out=c.getContentResolver().openOutputStream(uri,"w")){if(out==null)throw new IOException("No se pudo guardar el archivo");out.write(bytes(c,id));}
    }
    static PackStore.Pack createPack(Context c,String name,List<Item> selected)throws Exception{
        ArrayList<byte[]> b=new ArrayList<>(),audio=new ArrayList<>();for(Item i:selected){b.add(bytes(c,i.id()));audio.add(sound(c,i.id()));}return PackStore.saveItems(c,name,b,null,audio);
    }
    static PackStore.Pack addToPack(Context c,PackStore.Pack p,Item item)throws Exception{
        ArrayList<byte[]> b=new ArrayList<>();for(int i=1;i<=p.count();i++)try(InputStream in=new FileInputStream(new File(PackStore.dir(c,p.id()),String.format(Locale.ROOT,"%02d.webp",i)))){b.add(PackStore.read(in,PackStore.MAX_ANIM));}
        ArrayList<byte[]> audio=new ArrayList<>();for(int i=1;i<=p.count();i++)audio.add(PackStore.sound(c,p.id(),i));b.add(bytes(c,item.id()));audio.add(sound(c,item.id()));return PackStore.saveItems(c,p.name()+" +1",b,null,audio);
    }
}
