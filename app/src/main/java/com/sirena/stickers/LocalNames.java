package com.sirena.stickers;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

final class LocalNames {
    static String validate(String name)throws IOException{
        String n=name==null?"":name.trim();
        if(n.isEmpty())throw new IOException("Escribí un nombre.");
        if(n.length()>128)throw new IOException("El nombre admite hasta 128 caracteres.");
        return n;
    }
    static void replace(File target,String value)throws IOException{
        File tmp=new File(target.getParentFile(),".name-"+UUID.randomUUID());
        try{
            try(FileOutputStream out=new FileOutputStream(tmp)){out.write(value.getBytes(StandardCharsets.UTF_8));out.getFD().sync();}
            Files.move(tmp.toPath(),target.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        }finally{tmp.delete();}
    }
}
