package com.sirena.stickers;
import java.io.*;
import java.nio.file.*;
import java.util.*;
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
        List<Integer> old=PackSlots.legacy(3);
        List<Integer> kept=PackSlots.keep(old,Set.of(2));
        ok(kept.equals(List.of(1,3)));ok(PackSlots.validate(kept,2,4).equals(kept));
        try{PackSlots.keep(old,Set.of(1,2,3));throw new AssertionError("Empty pack accepted");}catch(IOException expected){}
        try{PackSlots.keep(old,Set.of(4));throw new AssertionError("Unknown ID accepted");}catch(IOException expected){}
        try{PackSlots.validate(List.of(1,1),2,3);throw new AssertionError("Duplicate ID accepted");}catch(IOException expected){}
        blocked=Files.createDirectory(dir.resolve(".pack-next"));Files.write(blocked.resolve("block"),new byte[]{1});
        try{PackAppendFiles.remove(dir.toFile(),Set.of(2),new byte[]{4});throw new AssertionError("Expected failure");}catch(IOException expected){}
        ok(Files.exists(dir.resolve("02.webp")));ok(Files.exists(dir.resolve("02.opus")));ok(Arrays.equals(Files.readAllBytes(dir.resolve("pack.json")),new byte[]{3}));
        Files.delete(blocked.resolve("block"));Files.delete(blocked);
        PackAppendFiles.remove(dir.toFile(),Set.of(2),new byte[]{4});
        ok(!Files.exists(dir.resolve("02.webp"))&&!Files.exists(dir.resolve("02.opus")));
        ok(Arrays.equals(Files.readAllBytes(dir.resolve("01.webp")),original));ok(Arrays.equals(Files.readAllBytes(dir.resolve("01.opus")),audio));ok(Arrays.equals(Files.readAllBytes(dir.resolve("03.webp")),new byte[]{5}));
        PackAppendFiles.commit(dir.toFile(),31,new byte[]{9},new byte[]{8},new byte[]{5});
        ok(Files.exists(dir.resolve("31.webp"))&&Files.exists(dir.resolve("31.opus")));ok(!Files.exists(dir.resolve("02.webp")));
        System.out.println("Pack append and failure recovery OK");
    }
}

