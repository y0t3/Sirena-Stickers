package com.sirena.stickers;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.*;
import java.util.*;
import java.util.function.Consumer;
import java.util.zip.*;

/** Streaming backup format. Never unpack an incoming archive directly into the live library. */
final class BackupArchive {
    static final String SETTINGS="preferences.json", INDEX="Y0sTick3r-v1.index", ID="[0-9a-f]{32}";
    static final int MAX_FILES=50000;
    static final long MIB=1024L*1024,MAX_BYTES=32L*1024*MIB;
    static final String[] GROUPS={"singles","packs","audio-library","drafts"};
    private static final byte[] HEADER="Y0sTick3r/1\n".getBytes(StandardCharsets.US_ASCII);
    record Key(String group,String id){
        Key{
            if(!Arrays.asList(GROUPS).contains(group)||!id.matches(ID))throw new IllegalArgumentException("Identificador inválido");
        }
        String prefix(){return group+"/"+id;}
        boolean folder(){return group.equals("packs")||group.equals("drafts");}
        boolean exists(File root){
            if(folder())return new File(root,prefix()).exists();
            for(String ext:new String[]{".webp",".opus",".txt"})if(new File(root,prefix()+ext).exists())return true;
            return false;
        }
    }
    static long limit(String path)throws IOException{
        if(path.length()>130)throw invalid();
        if(path.equals(SETTINGS))return 4*MIB;
        if(path.matches("(singles|audio-library)/"+ID+"\\.txt"))return 2048;
        if(path.matches("singles/"+ID+"\\.webp"))return 500*1024;
        if(path.matches("(singles|audio-library)/"+ID+"\\.opus"))return 256*1024;
        if(path.matches("packs/"+ID+"/pack\\.json"))return 65536;
        if(path.matches("packs/"+ID+"/tray\\.png"))return MIB;
        if(path.matches("packs/"+ID+"/[0-9]{2,10}\\.webp"))return 500*1024;
        if(path.matches("packs/"+ID+"/[0-9]{2,10}\\.opus"))return 256*1024;
        if(path.matches("drafts/"+ID+"/state\\.json"))return 4*MIB;
        if(path.matches("drafts/"+ID+"/(source|original|audio|cut|layer)-"+ID+"\\.[a-z0-9]{1,8}"))return 512*MIB;
        throw invalid();
    }
    static IOException invalid(){return new IOException("La copia está incompleta, dañada o no es de Y0sTick3r.");}
    static Key key(String path)throws IOException{
        limit(path);if(SETTINGS.equals(path))throw invalid();
        int slash=path.indexOf('/');
        return new Key(path.substring(0,slash),path.substring(slash+1,slash+33));
    }
    static void directory(File dir)throws IOException{
        if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("No se pudo preparar el almacenamiento.");
    }
    private static MessageDigest digest(){
        try{return MessageDigest.getInstance("SHA-256");}catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    private static class Copy {
        final MessageDigest index=digest();final byte[] buffer=new byte[65536];long total=0;
        final Consumer<Long> progress;long last=-1;
        Copy(Consumer<Long> progress){this.progress=progress;index.update(HEADER);}
        void copy(String name,InputStream in,OutputStream out,long maxTotal)throws IOException{
            long size=0,limit=limit(name);int n;MessageDigest sha=digest();
            while((n=in.read(buffer))!=-1){
                if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Proceso cancelado");
                size+=n;total+=n;
                if(size>limit||total>MAX_BYTES)throw new IOException("El tamaño de la copia supera el límite admitido.");
                if(total>maxTotal)throw new IOException("Falta espacio en el celular para verificar la copia.");
                sha.update(buffer,0,n);out.write(buffer,0,n);
                if(total/MIB!=last){last=total/MIB;progress.accept(total);}
            }
            if(size==0&&!name.endsWith(".txt"))throw invalid();
            index.update(name.getBytes(StandardCharsets.US_ASCII));index.update((byte)0);index.update(sha.digest());
        }
        byte[] finish(){
            byte[] sum=index.digest(),bytes=Arrays.copyOf(HEADER,HEADER.length+sum.length);
            System.arraycopy(sum,0,bytes,HEADER.length,sum.length);return bytes;
        }
    }
    static void write(OutputStream output,File root,Set<String> files,byte[] prefs,Consumer<Long> progress)throws IOException{
        if(files.size()>=MAX_FILES||files.contains(SETTINGS))throw invalid();
        Copy copy=new Copy(progress);
        try(ZipOutputStream zip=new ZipOutputStream(new BufferedOutputStream(output,65536))){
            zip.setLevel(1);
            ArrayList<String> paths=new ArrayList<>(files);Collections.sort(paths);paths.add(SETTINGS);
            for(String p:paths){
                limit(p);boolean settings=p.equals(SETTINGS);
                File f=new File(root,p);
                if(!settings&&(!f.isFile()||f.length()>limit(p)))throw new IOException("Falta un archivo o supera el límite permitido.");
                ZipEntry e=new ZipEntry(p);if(!settings)e.setTime(f.lastModified());zip.putNextEntry(e);
                try(InputStream in=settings?new ByteArrayInputStream(prefs):new FileInputStream(f)){copy.copy(p,in,zip,MAX_BYTES);}
                zip.closeEntry();
            }
            zip.putNextEntry(new ZipEntry(INDEX));zip.write(copy.finish());zip.closeEntry();zip.finish();
        }
    }
    static Set<String> read(InputStream input,File stage,Consumer<Long> progress)throws IOException{
        directory(stage);Set<String> paths=new LinkedHashSet<>();Copy copy=new Copy(progress);
        long available=Math.max(0,stage.getUsableSpace()-32*MIB);
        try(ZipInputStream zip=new ZipInputStream(new BufferedInputStream(input,65536))){
            ZipEntry entry;
            while((entry=zip.getNextEntry())!=null){
                String path=entry.getName();
                if(INDEX.equals(path)){
                    byte[] expected=copy.finish();
                    for(byte b:expected)if(zip.read()!=(b&255))throw invalid();
                    if(zip.read()!=-1||zip.getNextEntry()!=null||!paths.remove(SETTINGS))throw invalid();
                    return paths;
                }
                if(entry.isDirectory()||entry.getSize()>limit(path)||!paths.add(path)||paths.size()>MAX_FILES)throw invalid();
                File f=new File(stage,path);
                if(!f.getCanonicalPath().startsWith(stage.getCanonicalPath()+File.separator))throw invalid();
                directory(f.getParentFile());
                if(!f.createNewFile())throw invalid();
                try(FileOutputStream out=new FileOutputStream(f)){copy.copy(path,zip,out,available);out.getFD().sync();}
                long time=entry.getTime();if(time>0&&time<=System.currentTimeMillis())f.setLastModified(time);
                zip.closeEntry();
            }
        }
        throw invalid();
    }
    interface Finish{void commit()throws Exception;}
    /** Publish metadata before each loose primary asset. Entire directories move in one operation.
     * Never replace an existing identifier, including a partly present record. */
    static synchronized void install(File stage,File dest,List<Key> selected,Finish finish)throws Exception{
        ArrayList<String> moved=new ArrayList<>();
        try{
            for(Key k:selected){
                if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Proceso cancelado");
                if(k.exists(dest))throw new IOException("La biblioteca cambió. Volvé a abrir la copia.");
                directory(new File(dest,k.group));
                if(k.folder())move(stage,dest,k.prefix(),moved);
                else{
                    String primary=k.group.equals("singles")?".webp":".opus";
                    for(String suffix:new String[]{".txt",".opus"})if(!suffix.equals(primary)&&new File(stage,k.prefix()+suffix).isFile())move(stage,dest,k.prefix()+suffix,moved);
                    move(stage,dest,k.prefix()+primary,moved);
                }
            }
            finish.commit();
        }catch(Exception|Error e){
            Collections.reverse(moved);
            for(String path:moved)try{Files.move(new File(dest,path).toPath(),new File(stage,path).toPath());}catch(IOException rollback){e.addSuppressed(rollback);}
            throw e;
        }
    }
    private static void move(File src,File dest,String name,List<String> moved)throws IOException{
        Files.move(new File(src,name).toPath(),new File(dest,name).toPath());moved.add(name);
    }
}
