package com.sirena.stickers;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
public class WebpTimingTest{
    static void ok(boolean value){if(!value)throw new AssertionError("WebP timing");}
    static void write(ByteArrayOutputStream out,int v,int n){for(int i=0;i<n;i++)out.write((v>>>(i*8))&255);}
    static void ascii(ByteArrayOutputStream out,String s){out.writeBytes(s.getBytes(StandardCharsets.US_ASCII));}
    static void chunk(ByteArrayOutputStream out,String tag,byte[] payload){ascii(out,tag);write(out,payload.length,4);out.writeBytes(payload);if((payload.length&1)==1)out.write(0);}
    static byte[] riff(int[] times){
        ByteArrayOutputStream body=new ByteArrayOutputStream();ascii(body,"WEBP");
        chunk(body,"VP8X",new byte[10]);chunk(body,"ANIM",new byte[6]);
        // Include odd-sized metadata to exercise RIFF alignment independently of pixel encoding.
        chunk(body,"XMP ",new byte[]{1,2,3});
        for(int ms:times){ByteArrayOutputStream frame=new ByteArrayOutputStream();frame.writeBytes(new byte[12]);write(frame,ms,3);frame.write(2);chunk(body,"ANMF",frame.toByteArray());}
        ByteArrayOutputStream file=new ByteArrayOutputStream();ascii(file,"RIFF");write(file,body.size(),4);file.writeBytes(body.toByteArray());return file.toByteArray();
    }
    static void fails(byte[] file){try{WebpTiming.durations(file);throw new AssertionError("Invalid WebP timing accepted");}catch(IOException expected){}}
    public static void main(String[] args)throws Exception{
        for(int d=1000;d<=9800;d+=100){
            int[] edges=MotionCatalog.screamEdges(d);int[] times=new int[edges.length-1];for(int i=0;i<times.length;i++)times[i]=edges[i+1]-edges[i];
            int[] actual=WebpTiming.durations(riff(times));ok(Arrays.equals(times,actual));ok(Arrays.stream(actual).sum()==d);
            ok(actual[actual.length-1]==d-640);
        }
        int[] normal={80,83,40,8,180,1200};ok(Arrays.equals(normal,WebpTiming.durations(riff(normal))));
        ok(WebpTiming.durations(riff(new int[0])).length==0);
        fails(riff(new int[]{40,7,400}));fails(riff(new int[]{40,9970}));fails(Arrays.copyOf(riff(normal),17));
        System.out.println("WebP timing: exact frame durations, long hold, alignment and invalid files OK");
    }
}
