package com.sirena.stickers;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

public final class BackupArchiveTest {
    static final String ID="1234567890abcdef1234567890abcdef";
    static final BackupArchive.Key sticker=new BackupArchive.Key("singles",ID);
    static final BackupArchive.Key pack=new BackupArchive.Key("packs",ID);
    static final BackupArchive.Key draft=new BackupArchive.Key("drafts",ID);
    static final BackupArchive.Key sound=new BackupArchive.Key("audio-library",ID);
    static void check(boolean value){if(!value)throw new AssertionError();}
    static void put(File dir,String path,String value)throws Exception{
        Path dst=dir.toPath().resolve(path);Files.createDirectories(dst.getParent());Files.writeString(dst,value);
    }
    static String get(File dir,String path)throws Exception{return Files.readString(dir.toPath().resolve(path));}
    static byte[] zip(String name,int size)throws Exception{
        ByteArrayOutputStream buf=new ByteArrayOutputStream();
        try(ZipOutputStream out=new ZipOutputStream(buf)){out.putNextEntry(new ZipEntry(name));out.write(new byte[size]);out.closeEntry();}
        return buf.toByteArray();
    }
    static void reject(byte[] data,File work)throws Exception{
        try{BackupArchive.read(new ByteArrayInputStream(data),new File(work,UUID.randomUUID().toString()),a->{});throw new AssertionError("Invalid archive accepted");}catch(IOException expected){}
    }
    public static void main(String[] args)throws Exception{
        File work=Files.createTempDirectory("backup-test").toFile(),src=new File(work,"source"),temp=new File(work,"stage"),dest=new File(work,"target");
        Set<String> paths=new LinkedHashSet<>(Arrays.asList("singles/"+ID+".webp","singles/"+ID+".opus","singles/"+ID+".txt","packs/"+ID+"/pack.json","packs/"+ID+"/tray.png","packs/"+ID+"/05.webp","packs/"+ID+"/05.opus","drafts/"+ID+"/state.json","drafts/"+ID+"/source-"+ID+".mp4","drafts/"+ID+"/layer-"+ID+".webp","drafts/"+ID+"/original-"+ID+".wav","audio-library/"+ID+".opus","audio-library/"+ID+".txt"));
        for(String s:paths)put(src,s,"áéí🙂"+s);
        ByteArrayOutputStream out=new ByteArrayOutputStream();BackupArchive.write(out,src,paths,"{}".getBytes(),v->{});
        byte[] bytes=out.toByteArray();Set<String> got=BackupArchive.read(new ByteArrayInputStream(bytes),temp,v->{});
        check(paths.equals(got));for(String s:paths)check(get(src,s).equals(get(temp,s)));
        check(get(temp,BackupArchive.SETTINGS).equals("{}"));
        List<BackupArchive.Key> items=Arrays.asList(sticker,pack,draft,sound);
        try{BackupArchive.install(temp,dest,items,()->{throw new IOException("falla simulada");});throw new AssertionError();}catch(IOException expected){}
        for(BackupArchive.Key k:items){check(k.exists(temp));check(!k.exists(dest));}
        put(dest,"singles/"+ID+".txt","Nombre local");
        try{BackupArchive.install(temp,dest,Arrays.asList(pack,sticker),()->{});throw new AssertionError();}catch(IOException expected){}
        check(get(dest,"singles/"+ID+".txt").equals("Nombre local"));check(pack.exists(temp)&&!pack.exists(dest));
        Files.delete(new File(dest,"singles/"+ID+".txt").toPath());
        BackupArchive.install(temp,dest,items,()->{});
        for(String s:paths)check(get(src,s).equals(get(dest,s)));
        for(BackupArchive.Key k:items)check(k.exists(dest));
        reject(Arrays.copyOf(bytes,bytes.length/2),work);
        reject(zip("../fuera",3),work);reject(zip("drafts/"+ID+"/../state.json",4),work);
        reject(zip("singles/"+ID+".txt",100000),work);
        reject(zip("singles/"+ID+".webp",5),work);reject(zip("/foo",3),work);
        check(!new File(work,"fuera").exists());
        ByteArrayOutputStream bad=new ByteArrayOutputStream();
        try(ZipInputStream in=new ZipInputStream(new ByteArrayInputStream(bytes));ZipOutputStream z=new ZipOutputStream(bad)){
            ZipEntry e;while((e=in.getNextEntry())!=null){z.putNextEntry(new ZipEntry(e.getName()));byte[] content=in.readAllBytes();
                if(e.getName().endsWith("pack.json"))content[0]^=1;z.write(content);z.closeEntry();}
        }
        reject(bad.toByteArray(),work);
        System.out.println("Backup OK: four stores, names, audio, layers, noncontiguous pack slots, integrity, traversal, limits, conflicts, rollback.");
    }
}
