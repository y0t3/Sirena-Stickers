package com.sirena.stickers;
import java.io.*;
import java.nio.file.*;
import java.util.Set;
// Only the unpublished slot is written. The metadata is the commit point.
final class PackAppendFiles {
    static void commit(File folder,int next,byte[] image,byte[] audio,byte[] metadata)throws IOException{
        if(next<2)throw new IOException("Posición inválida");
        File img=new File(folder,PackSlots.image(next));
        File snd=new File(folder,PackSlots.audio(next));
        File meta=new File(folder,"pack.json"),tmp=new File(folder,".pack-next");
        if(!meta.isFile())throw new IOException("Falta el pack original");
        boolean committed=false;
        try{
            write(img,image);if(audio!=null)write(snd,audio);else if(snd.exists()&&!snd.delete())throw new IOException("No se pudo limpiar el audio anterior");
            write(tmp,metadata);
            Files.move(tmp.toPath(),meta.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            committed=true;
        }finally{tmp.delete();if(!committed){img.delete();snd.delete();}}
    }
    // Publish the reduced index first; a failed commit leaves every active file untouched.
    static void remove(File folder,Set<Integer> slots,byte[] metadata)throws IOException{
        File meta=new File(folder,"pack.json"),tmp=new File(folder,".pack-next");
        if(!meta.isFile())throw new IOException("Falta el pack original");
        try{write(tmp,metadata);Files.move(tmp.toPath(),meta.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
        finally{tmp.delete();}
        for(int slot:slots){
            // If cleanup is interrupted, an unlisted file is harmless and its ID is never reused.
            new File(folder,PackSlots.image(slot)).delete();
            new File(folder,PackSlots.audio(slot)).delete();
        }
    }
    static void write(File f,byte[] bytes)throws IOException{try(FileOutputStream out=new FileOutputStream(f)){out.write(bytes);out.getFD().sync();}}
}

