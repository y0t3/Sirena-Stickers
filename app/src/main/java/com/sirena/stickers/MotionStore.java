package com.sirena.stickers;
import android.content.*;
import android.net.Uri;
import android.media.MediaMetadataRetriever;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

final class MotionStore {
    record Item(String id,String name){}
    static File root(Context c){File f=new File(c.getFilesDir(),"motions");f.mkdirs();return f;}
    static File file(Context c,String id){if(id==null||!id.matches("[a-f0-9]{32}"))throw new IllegalArgumentException("Base inválida");return new File(root(c),id+".mp4");}
    static File label(Context c,String id){file(c,id);return new File(root(c),id+".txt");}
    static void save(Context c,Uri uri,String name)throws Exception{
        String id=UUID.randomUUID().toString().replace("-","");File tmp=new File(root(c),id+".tmp"),dest=file(c,id);
        try{
            try(InputStream in=c.getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(tmp)){
                if(in==null)throw new IOException("No se pudo abrir el video");byte[] buf=new byte[65536];long total=0;int n;
                while((n=in.read(buf))!=-1){total+=n;if(total>100L*1024*1024)throw new IOException("Máximo 100 MB por base");out.write(buf,0,n);}
            }
            MediaMetadataRetriever retriever=new MediaMetadataRetriever();
            try{retriever.setDataSource(tmp.getAbsolutePath());if(!"yes".equals(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)))throw new IOException("Elegí un video válido");}finally{retriever.release();}
            PackStore.write(label(c,id),name.getBytes(StandardCharsets.UTF_8));if(!tmp.renameTo(dest))throw new IOException("No se pudo guardar la base");
        }finally{tmp.delete();if(!dest.exists())label(c,id).delete();}
    }
    static List<Item> list(Context c){
        ArrayList<Item> list=new ArrayList<>();File[] files=root(c).listFiles();if(files==null)return list;
        Arrays.sort(files,Comparator.comparingLong(File::lastModified).reversed());
        for(File f:files)if(f.getName().matches("[a-f0-9]{32}\\.mp4"))try{String id=f.getName().substring(0,32);String n="Movimiento";if(label(c,id).exists())try(InputStream in=new FileInputStream(label(c,id))){n=new String(PackStore.read(in,2048),StandardCharsets.UTF_8);}list.add(new Item(id,n));}catch(Exception ignored){}
        return list;
    }
    static void delete(Context c,String id)throws IOException{File f=file(c,id);if(f.exists()&&!f.delete())throw new IOException("No se pudo borrar");label(c,id).delete();}
    static void export(Context c,String id,Uri uri)throws IOException{try(InputStream in=new FileInputStream(file(c,id));OutputStream out=c.getContentResolver().openOutputStream(uri,"w")){if(out==null)throw new IOException("No se pudo abrir destino");byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}}
}
