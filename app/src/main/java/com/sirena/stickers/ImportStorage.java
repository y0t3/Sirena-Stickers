package com.sirena.stickers;
import java.io.*;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

final class ImportStorage {
    // A small reserve for Android, not a maximum file size.
    static final long RESERVE=64L*1024*1024;
    static void check(File dir,long required)throws IOException{
        long usable=dir.getUsableSpace();
        if(usable<=RESERVE||required>usable-RESERVE)
            throw new IOException("No hay suficiente espacio libre. Liberá almacenamiento e intentá nuevamente.");
    }
    static String mb(long bytes){return String.format(Locale.ROOT,"%.1f MB",bytes/1048576.0);}
    static String progress(String phase,long count,long expected){
        return phase+"\n"+mb(count)+(expected>0?" / "+mb(expected)+" · "+Math.min(100,(int)(100.0*count/expected))+"%":"");
    }
    static void transfer(InputStream in,File dest,long expected,AtomicBoolean stop,Consumer<String> status,String phase)throws IOException{
        check(dest.getParentFile(),Math.max(0,expected));
        long count=0,lastCheck=0,lastUpdate=0,began=System.nanoTime();
        status.accept(progress(phase,0,expected));
        try(OutputStream out=new FileOutputStream(dest)){
            byte[] buf=new byte[65536];int n;
            while((n=in.read(buf))!=-1){
                if(stop.get())throw new IOException("Importación cancelada");
                if(count-lastCheck>=4L*1024*1024){check(dest.getParentFile(),Math.max(0,expected-count));lastCheck=count;}
                out.write(buf,0,n);count+=n;
                long now=System.nanoTime();
                if(now-lastUpdate>=350000000L){status.accept(progress(phase,count,expected)+String.format(Locale.ROOT," · %.1f MB/s",count/1048576.0/Math.max(.1,(now-began)/1e9)));lastUpdate=now;}
            }
        }
        if(stop.get())throw new IOException("Importación cancelada");
        if(expected>=0&&count!=expected)throw new IOException("Descarga incompleta: "+mb(count)+" de "+mb(expected));
        status.accept(progress(phase,count,expected));
    }
}

