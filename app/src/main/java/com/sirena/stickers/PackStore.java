package com.sirena.stickers;

import android.content.Context;
import android.graphics.*;
import android.net.Uri;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;

final class PackStore {
    static final String AUTH="com.sirena.stickers.stickercontentprovider";
    static final int MAX_ANIM=500*1024, MAX_STATIC=100*1024;
    record Pack(String id,String name,boolean animated,int count,long version,List<Integer> slots,int nextSlot) {
        Pack(String id,String name,boolean animated,int count){this(id,name,animated,count,1,legacySlots(count),count+1);}
        Pack(String id,String name,boolean animated,int count,long version){this(id,name,animated,count,version,legacySlots(count),count+1);}
        int slot(int position){return slots.get(position-1);}
    }
    private static List<Integer> legacySlots(int count){try{return PackSlots.legacy(count);}catch(IOException ex){throw new IllegalArgumentException(ex);}}
    static String imageName(Pack p,int position){return PackSlots.image(p.slot(position));}
    static String audioName(Pack p,int position){return PackSlots.audio(p.slot(position));}
    static File imageFile(Context c,Pack p,int position){return new File(dir(c,p.id()),imageName(p,position));}
    static JSONArray slotJson(List<Integer> slots){JSONArray arr=new JSONArray();for(int slot:slots)arr.put(slot);return arr;}
    static File root(Context c){ File f=new File(c.getFilesDir(),"packs"); f.mkdirs(); return f; }
    static File dir(Context c,String id){ if(!id.matches("[a-f0-9]{32}")) throw new IllegalArgumentException("Pack inválido"); return new File(root(c),id); }
    static synchronized List<Pack> list(Context c){
        ArrayList<Pack> result=new ArrayList<>(); File[] dirs=root(c).listFiles();
        if(dirs!=null) for(File d:dirs) try{
            if(!d.getName().matches("[a-f0-9]{32}")) continue;
            JSONObject j=new JSONObject(new String(java.nio.file.Files.readAllBytes(new File(d,"pack.json").toPath()),java.nio.charset.StandardCharsets.UTF_8));
            int count=j.getInt("count"),next=j.optInt("next_slot",count+1);List<Integer> slots;
            JSONArray arr=j.optJSONArray("slots");
            if(arr==null)slots=PackSlots.legacy(count);
            else{ArrayList<Integer> values=new ArrayList<>();for(int i=0;i<arr.length();i++)values.add(arr.getInt(i));slots=PackSlots.validate(values,count,next);}
            result.add(new Pack(d.getName(),j.getString("name"),j.getBoolean("animated"),count,Math.max(1,j.optLong("image_data_version",1)),slots,next));
        }catch(Exception ignored){}
        result.sort(Comparator.comparing(Pack::name)); return result;
    }
    static byte[] read(InputStream in,int max)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream(); byte[] buf=new byte[8192]; int n;
        while((n=in.read(buf))!=-1){if(out.size()+n>max)throw new IOException("Archivo demasiado grande");out.write(buf,0,n);}return out.toByteArray();
    }
    static int le(byte[] b,int i){return (b[i]&255)|((b[i+1]&255)<<8)|((b[i+2]&255)<<16);}
    static long u32(byte[] b,int i){return (long)le(b,i)|((long)(b[i+3]&255)<<24);}
    static boolean tag(byte[] b,int i,String s){return i+4<=b.length&&b[i]==s.charAt(0)&&b[i+1]==s.charAt(1)&&b[i+2]==s.charAt(2)&&b[i+3]==s.charAt(3);}
    static boolean validate(byte[] b)throws IOException{
        if(b.length<20||!tag(b,0,"RIFF")||!tag(b,8,"WEBP")||u32(b,4)+8!=b.length)throw new IOException("Elegí archivos WebP válidos");
        BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(b,0,b.length,o);
        if(o.outWidth!=512||o.outHeight!=512)throw new IOException("Cada sticker debe medir 512 × 512");
        int frames=0;long duration=0;boolean animHeader=false,loopHeader=false;
        for(int i=12;i+8<=b.length;){
            long size=u32(b,i+4);long end=i+8L+size;if(end>b.length)throw new IOException("WebP dañado");
            if(tag(b,i,"VP8X")&&size>=10)animHeader=(b[i+8]&2)!=0;
            if(tag(b,i,"ANIM")&&size>=6)loopHeader=true;
            if(tag(b,i,"ANMF")){if(size<16)throw new IOException("Fotograma inválido");int ms=le(b,i+8+12);if(ms<8)throw new IOException("Fotograma demasiado breve");duration+=ms;frames++;}
            i=(int)(end+(size&1));
        }
        boolean animated=animHeader&&loopHeader&&frames>=2;
        if((animHeader||loopHeader||frames>0)&&!animated)throw new IOException("Animación WebP incompleta");
        if(duration>10000)throw new IOException("La animación debe durar hasta 10 segundos");
        if(b.length>(animated?MAX_ANIM:MAX_STATIC))throw new IOException("Límite: 500 KB animado / 100 KB estático");
        try{ImageDecoder.decodeDrawable(ImageDecoder.createSource(java.nio.ByteBuffer.wrap(b)));}catch(Exception e){throw new IOException("No se pudo decodificar el sticker",e);}
        return animated;
    }
    static void write(File f,byte[] b)throws IOException{try(FileOutputStream out=new FileOutputStream(f)){out.write(b);}}
    static void remove(File f){File[] children=f.listFiles();if(children!=null)for(File x:children)remove(x);f.delete();}
    static Pack save(Context c,String name,List<Uri> uris)throws Exception{
        ArrayList<byte[]> items=new ArrayList<>();ArrayList<String> names=new ArrayList<>();Map<String,byte[]> sounds=new HashMap<>();
        for(Uri u:uris)try(InputStream in=c.getContentResolver().openInputStream(u)){
            if(in==null)throw new IOException("No se pudo abrir el archivo");
            if(uris.size()==1&&isZip(in,u,c)){try(InputStream raw=c.getContentResolver().openInputStream(u);ZipInputStream zip=new ZipInputStream(raw)){
                ZipEntry e;while((e=zip.getNextEntry())!=null){if(!e.isDirectory()&&e.getName().toLowerCase(Locale.ROOT).endsWith(".webp")){if(items.size()==30)throw new IOException("Máximo 30 stickers por pack");items.add(read(zip,MAX_ANIM));names.add(e.getName());}else if(!e.isDirectory()&&e.getName().toLowerCase(Locale.ROOT).endsWith(".opus")){sounds.put(e.getName(),read(zip,StickerSound.MAX));}zip.closeEntry();}
            }}else{try(InputStream raw=c.getContentResolver().openInputStream(u)){items.add(read(raw,MAX_ANIM));}}
        }
        ArrayList<byte[]> audio=new ArrayList<>();for(int i=0;i<items.size();i++){String n=i<names.size()?names.get(i):"";audio.add(n.isEmpty()?null:sounds.get(n.substring(0,n.length()-5)+".opus"));}return saveItems(c,name,items,null,audio);
    }
    static int soundCount(Context c,Pack p){int count=0;for(int i=1;i<=p.count();i++)if(new File(dir(c,p.id()),audioName(p,i)).isFile())count++;return count;}
    static Pack silentCopy(Context c,Pack p)throws Exception{ArrayList<byte[]> images=new ArrayList<>();for(int i=1;i<=p.count();i++)try(InputStream in=new FileInputStream(imageFile(c,p,i))){images.add(read(in,MAX_ANIM));}String suffix=" sin sonido";String name=p.name().substring(0,Math.min(p.name().length(),128-suffix.length()))+suffix;return saveItems(c,name,images,null);}
    static Pack soundTestCopy(Context c,Pack p,boolean reference)throws Exception{
        ArrayList<byte[]> images=new ArrayList<>(),sounds=new ArrayList<>();byte[] tone=null;
        if(reference)try(InputStream in=c.getAssets().open("sound-test.opus")){tone=read(in,StickerSound.MAX);StickerSound.validate(tone);}
        for(int i=1;i<=p.count();i++){
            try(InputStream in=new FileInputStream(imageFile(c,p,i))){images.add(read(in,MAX_ANIM));}
            sounds.add(reference?(i==1?tone:null):OggTimeline.repair(sound(c,p,i),0));
        }
        String suffix=reference?" prueba FFmpeg":" audio corregido";String name=p.name().substring(0,Math.min(p.name().length(),128-suffix.length()))+suffix;
        return saveItems(c,name,images,null,sounds);
    }
    static String soundName(int i){return PackSlots.audio(i);}
    static byte[] sound(Context c,String id,int i)throws IOException{return sound(c,find(c,id),i);}
    static byte[] sound(Context c,Pack p,int i)throws IOException{File f=new File(dir(c,p.id()),audioName(p,i));if(!f.isFile())return null;try(InputStream in=new FileInputStream(f)){return read(in,StickerSound.MAX);}}
    static Pack saveItems(Context c,String name,List<byte[]> items,String fixedId)throws Exception{return saveItems(c,name,items,fixedId,Collections.nCopies(items.size(),null));}
    static Pack saveItems(Context c,String name,List<byte[]> items,String fixedId,List<byte[]> audio)throws Exception{
        if(audio.size()!=items.size())throw new IOException("Audio no asociado");for(byte[] a:audio)StickerSound.validate(a);
        if(items.isEmpty()||items.size()>30)throw new IOException("Seleccioná de 1 a 30 stickers WebP (o un ZIP con ellos)");
        Boolean animated=null;for(byte[] b:items){boolean a=validate(b);if(animated!=null&&animated!=a)throw new IOException("No se pueden mezclar estáticos y animados");animated=a;}
        String id=fixedId==null?UUID.randomUUID().toString().replace("-",""):fixedId; if(dir(c,id).exists())throw new IOException("Esta colección ya está en StickerLab"); File tmp=new File(root(c),".tmp-"+id+"-"+UUID.randomUUID());if(!tmp.mkdir())throw new IOException("No se pudo guardar");
        try{
            for(int i=0;i<items.size();i++){write(new File(tmp,String.format(Locale.ROOT,"%02d.webp",i+1)),items.get(i));if(audio.get(i)!=null)write(new File(tmp,soundName(i+1)),audio.get(i));}
            Bitmap bmp=ImageDecoder.decodeBitmap(ImageDecoder.createSource(java.nio.ByteBuffer.wrap(items.get(0))), (decoder,info,source)->{decoder.setTargetSize(96,96);decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);});
            try(FileOutputStream out=new FileOutputStream(new File(tmp,"tray.png"))){bmp.compress(Bitmap.CompressFormat.PNG,100,out);}bmp.recycle();
            JSONObject meta=new JSONObject().put("name",name).put("animated",animated).put("count",items.size()).put("image_data_version",1);write(new File(tmp,"pack.json"),meta.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            if(!tmp.renameTo(dir(c,id)))throw new IOException("No se pudo finalizar el pack");
            notifyChange(c,id);
            return new Pack(id,name,animated,items.size());
        }finally{if(tmp.exists())remove(tmp);}
    }
    static Pack find(Context c,String id)throws IOException{
        for(Pack p:list(c))if(p.id().equals(id))return p;throw new IOException("El pack ya no existe");
    }
    // Append assets first. Publish the new count and revision together via an atomic rename.
    // Old assets and the tray never move, so existing WhatsApp references remain valid.
    static synchronized Pack append(Context c,String id,byte[] image,byte[] audio)throws Exception{
        Pack old=find(c,id);boolean animated=validate(image);StickerSound.validate(audio);
        if(animated!=old.animated())throw new IOException("El sticker no es del mismo tipo que el pack");
        File folder=dir(c,id);
        for(int i=1;i<=old.count();i++){
            byte[] existing;try(InputStream in=new FileInputStream(imageFile(c,old,i))){existing=read(in,MAX_ANIM);}
            if(Arrays.equals(existing,image)&&Arrays.equals(sound(c,old,i),audio))return old;
        }
        if(old.count()>=30)throw new IOException("El pack ya tiene 30 stickers");
        int next=old.nextSlot();long version=Math.addExact(old.version(),1);ArrayList<Integer> slots=new ArrayList<>(old.slots());slots.add(next);int nextSlot=Math.addExact(next,1);
        JSONObject j=new JSONObject(new String(java.nio.file.Files.readAllBytes(new File(folder,"pack.json").toPath()),java.nio.charset.StandardCharsets.UTF_8));
        j.put("count",slots.size()).put("slots",slotJson(slots)).put("next_slot",nextSlot).put("image_data_version",version);
        PackAppendFiles.commit(folder,next,image,audio,j.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        notifyChange(c,id);return new Pack(id,old.name(),old.animated(),slots.size(),version,Collections.unmodifiableList(new ArrayList<>(slots)),nextSlot);
    }
    static synchronized Pack rename(Context c,String id,String requested)throws Exception{
        String name=LocalNames.validate(requested);Pack old=find(c,id);if(old.name().equals(name))return old;
        File metadata=new File(dir(c,id),"pack.json");
        JSONObject j=new JSONObject(new String(java.nio.file.Files.readAllBytes(metadata.toPath()),java.nio.charset.StandardCharsets.UTF_8));
        long version=Math.addExact(old.version(),1);j.put("name",name).put("image_data_version",version);
        LocalNames.replace(metadata,j.toString());notifyChange(c,id);
        return new Pack(id,name,old.animated(),old.count(),version,old.slots(),old.nextSlot());
    }
    static synchronized Pack removeSelected(Context c,Pack expected,Set<Integer> selected)throws Exception{
        Pack old=find(c,expected.id());
        if(old.version()!=expected.version()||!old.slots().equals(expected.slots()))throw new IOException("El pack cambió. Volvé a abrirlo.");
        List<Integer> kept=PackSlots.keep(old.slots(),selected);
        long version=Math.addExact(old.version(),1);File folder=dir(c,old.id());
        JSONObject j=new JSONObject(new String(java.nio.file.Files.readAllBytes(new File(folder,"pack.json").toPath()),java.nio.charset.StandardCharsets.UTF_8));
        j.put("count",kept.size()).put("slots",slotJson(kept)).put("next_slot",old.nextSlot()).put("image_data_version",version);
        PackAppendFiles.remove(folder,selected,j.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        notifyChange(c,old.id());
        return new Pack(old.id(),old.name(),old.animated(),kept.size(),version,kept,old.nextSlot());
    }
    static void notifyChange(Context c,String id){
        for(String path:new String[]{"metadata","metadata/"+id,"stickers/"+id})
            c.getContentResolver().notifyChange(Uri.parse("content://"+AUTH+"/"+path),null);
    }
    static synchronized void deletePack(Context c,String id)throws IOException{
        File f=dir(c,id);if(!f.exists())return;
        File trash=new File(root(c),".deleted-"+id+"-"+UUID.randomUUID());
        if(!f.renameTo(trash))throw new IOException("No se pudo quitar el pack");
        remove(trash);notifyChange(c,id);
    }
    static Pack importZip(Context c,String name,InputStream stream,String id)throws Exception{
        ArrayList<byte[]> items=new ArrayList<>();
        try(ZipInputStream zip=new ZipInputStream(stream)){
            ZipEntry e;int entries=0;
            while((e=zip.getNextEntry())!=null){
                if(++entries>100)throw new IOException("ZIP con demasiados archivos");
                if(!e.isDirectory()&&e.getName().toLowerCase(Locale.ROOT).endsWith(".webp")){
                    if(items.size()==30)throw new IOException("Máximo 30 stickers por pack");
                    items.add(read(zip,MAX_ANIM));
                }else if(!e.isDirectory())read(zip,1024*1024);
                zip.closeEntry();
            }
        }
        return saveItems(c,name,items,id);
    }
    static void exportPack(Context c,Pack p,Uri uri)throws IOException{
        try(OutputStream out=c.getContentResolver().openOutputStream(uri,"w")){
            if(out==null)throw new IOException("No se pudo crear el ZIP");
            try(ZipOutputStream zip=new ZipOutputStream(out)){
                for(int i=1;i<=p.count();i++){
                    String file=String.format(Locale.ROOT,"%02d.webp",i);
                    zip.putNextEntry(new ZipEntry(file));
                    try(InputStream in=new FileInputStream(imageFile(c,p,i))){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)zip.write(b,0,n);}
                    zip.closeEntry();byte[] audio=sound(c,p,i);if(audio!=null){zip.putNextEntry(new ZipEntry(soundName(i)));zip.write(audio);zip.closeEntry();}
                }
            }
        }
    }
    static boolean isZip(InputStream in,Uri u,Context c)throws IOException{byte[] b=new byte[4];int n=in.read(b);return n==4&&b[0]=='P'&&b[1]=='K'&&b[2]==3&&b[3]==4;}
}

