package com.sirena.stickers;
import java.io.*;
import java.nio.file.*;
import java.util.Arrays;
public class PackAppendFilesTest {
    static void ok(boolean b){if(!b)throw new AssertionError("Pack append invariant");}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory(Path.of(args[0]),"pack-");
        byte[] original={1,2,3},audio={7,8},oldMeta={1},newMeta={2};
        Files.write(dir.resolve("01.webp"),original);Files.write(dir.resolve("01.opus"),audio);Files.write(dir.resolve("pack.json"),oldMeta);
        Path blocked=Files.createDirectory(dir.resolve(".pack-next"));Files.write(blocked.resolve("block"),new byte[]{1});
        try{PackAppendFiles.commit(dir.toFile(),2,new byte[]{4},audio,newMeta);throw new AssertionError("Expected failure");}catch(IOException expected){}
        ok(Arrays.equals(Files.readAllBytes(dir.resolve("pack.json")),oldMeta));ok(!Files.exists(dir.resolve("02.webp")));ok(!Files.exists(dir.resolve("02.opus")));
        Files.delete(blocked.resolve("block"));Files.delete(blocked);
        PackAppendFiles.commit(dir.toFile(),2,new byte[]{4},audio,newMeta);
        ok(Arrays.equals(Files.readAllBytes(dir.resolve("01.webp")),original));ok(Arrays.equals(Files.readAllBytes(dir.resolve("01.opus")),audio));
        ok(Arrays.equals(Files.readAllBytes(dir.resolve("02.webp")),new byte[]{4}));ok(Arrays.equals(Files.readAllBytes(dir.resolve("02.opus")),audio));ok(Arrays.equals(Files.readAllBytes(dir.resolve("pack.json")),newMeta));
        Files.write(dir.resolve("03.opus"),audio);
        PackAppendFiles.commit(dir.toFile(),3,new byte[]{5},null,new byte[]{3});
        ok(!Files.exists(dir.resolve("03.opus")));ok(Arrays.equals(Files.readAllBytes(dir.resolve("02.opus")),audio));
        System.out.println("Pack append and failure recovery OK");
    }
}
