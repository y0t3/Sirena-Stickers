package com.sirena.stickers;

import java.util.Arrays;
import java.util.Random;

public class FrameTimingTest {
    static void ok(boolean value){if(!value)throw new AssertionError("Frame timing");}
    static int sum(int[] times){return Arrays.stream(times).sum();}
    static void check(int[] previous,int[] actual,int total)throws Exception{
        ok(actual.length==previous.length&&sum(actual)==total);
        for(int ms:actual)ok(ms>=FrameTiming.MIN);
        if(total>=actual.length*FrameTiming.PREFERRED)for(int ms:actual)ok(ms>=FrameTiming.PREFERRED);
        ok(Arrays.equals(actual,FrameTiming.preserve(actual)));
        if(total<=10000)ok(Arrays.equals(actual,WebpTiming.durations(WebpTimingTest.riff(actual))));
    }
    public static void main(String[] args)throws Exception{
        for(int duration=200;duration<=20000;duration+=37){
            int[] original=FrameTiming.balanced(duration,60,50);
            ok(original.length<=60&&sum(original)==duration);
            ok(Arrays.stream(original).max().orElseThrow()-Arrays.stream(original).min().orElseThrow()<=1);
            for(float speed:new float[]{.5f,.75f,1f,1.25f,1.5f,2f}){
                int total=ClipTiming.outputMs(duration,speed);
                if(total<=10000)check(original,FrameTiming.scaled(original,speed),total);
            }
        }
        // Caption and mask boundaries split frames close to the start or end.
        for(int[] times:new int[][]{{1,49,50,50},{99,1,83,2,82,4,96},{8,8,8},{1,30,1,30},{100,1,399,1,9499},{40,40,40,640}}){
            check(times,FrameTiming.preserve(times),sum(times));
        }
        Random r=new Random(13);
        for(int i=0;i<1000;i++){int[] times=new int[2+r.nextInt(80)];for(int k=0;k<times.length;k++)times[k]=r.nextInt(90)+1;int total=sum(times);if(total>=times.length*FrameTiming.MIN)check(times,FrameTiming.preserve(times),total);}
        try{FrameTiming.preserve(new int[]{1,2,3});throw new AssertionError("Impossible schedule accepted");}catch(IllegalArgumentException expected){}
        ok(FrameTiming.previewSide(60,200L*1024*1024)==512);
        ok(FrameTiming.previewSide(100,30L*1024*1024)<512);
        System.out.println("Video/GIF timing: balanced sampling, exact duration at all speeds, subtitle splits, WebP timing and preview memory budget OK");
    }
}
