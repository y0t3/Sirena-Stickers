package com.sirena.stickers;
import java.io.*;
import java.nio.file.*;
public final class LocalNamesTest{
    static void ok(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        File dir=Files.createTempDirectory(new File(args[0]).toPath(),"names-").toFile();
        File metadata=new File(dir,"pack.json"),art=new File(dir,"01.webp");Files.writeString(metadata.toPath(),"original");Files.writeString(art.toPath(),"image");
        LocalNames.replace(metadata,"Nuevo nombre 💜");ok(Files.readString(metadata.toPath()).equals("Nuevo nombre 💜"));ok(Files.readString(art.toPath()).equals("image"));
        ok(LocalNames.validate("  nuevo  ").equals("nuevo"));
        for(String bad:new String[]{"   ","x".repeat(129)}){try{LocalNames.validate(bad);throw new AssertionError();}catch(IOException expected){}}
        ok(dir.list().length==2);
        metadata.delete();art.delete();dir.delete();System.out.println("Atomic local names OK");
    }
}
