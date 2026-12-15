package com.sirena.stickers;
import java.nio.file.*;
import java.util.Arrays;
public final class OggTimelineTest {
    public static void main(String[] args)throws Exception{
        byte[] original=Files.readAllBytes(Path.of(args[0]));
        byte[] repaired=OggTimeline.repair(original,0);
        if(!Arrays.equals(repaired,OggTimeline.repair(repaired,0)))throw new AssertionError("Ogg reconstruction not idempotent");
        Files.write(Path.of(args[1]),repaired);
        System.out.println("Ogg framing test passed");
    }
}
