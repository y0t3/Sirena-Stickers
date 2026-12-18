package com.sirena.stickers;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class MotionSamplingTest {
    static void ok(boolean value){if(!value)throw new AssertionError("Motion budget");}
    static int sum(int[] a){return Arrays.stream(a).sum();}
    static void check(int[] source,List<MotionSampling.Sample> schedule,int maximum)throws Exception{
        ok(schedule.size()>=2&&schedule.size()<=maximum);
        int[] intervals=schedule.stream().mapToInt(MotionSampling.Sample::ms).toArray();
        ok(sum(intervals)==sum(source));int previous=-1;
        for(MotionSampling.Sample s:schedule){
            ok(s.source()>=previous&&s.source()<source.length&&s.ms()>=FrameTiming.MIN);
            previous=s.source();
        }
        if(sum(source)<=10000)ok(Arrays.equals(intervals,WebpTiming.durations(WebpTimingTest.riff(intervals))));
    }
    public static void main(String[] args)throws Exception{
        int[] times=FrameTiming.balanced(8730,120,42);ok(times.length==120);
        int[] costs=new int[120];Arrays.fill(costs,6000);
        // 120 images do not fit, 85 do: exact 8.73 seconds, not a shorter/slower sticker.
        var fit=MotionSampling.fit(times,costs,44,500*1024,2);
        ok(fit!=null&&fit.size()==85);
        check(times,fit,85);ok(MotionSampling.bytes(fit,costs,44)<=500*1024);
        fit=MotionSampling.fit(times,costs,44,1000000,2);
        ok(fit.size()==120);check(times,fit,120);
        // Preserve the brief 640 ms scream followed by a long hold.
        int[] scream=new int[17];Arrays.fill(scream,40);scream[16]=8360;
        var reduced=MotionSampling.plan(scream,9);check(scream,reduced,9);
        ok(reduced.get(reduced.size()-1).source()==16&&reduced.get(reduced.size()-1).ms()==8360);
        ok(reduced.subList(0,reduced.size()-1).stream().mapToInt(MotionSampling.Sample::ms).sum()==640);
        // Cost varies with content, and the actual selected bytes must fit.
        Random r=new Random(215);
        for(int pass=0;pass<350;pass++){
            int n=2+r.nextInt(120);int[] t=new int[n],b=new int[n];
            for(int i=0;i<n;i++){t[i]=8+r.nextInt(64);b[i]=500+r.nextInt(9000);}
            int max=2+r.nextInt(n-1);check(t,MotionSampling.plan(t,max),max);
            var f=MotionSampling.fit(t,b,44,500*1024,2);
            if(f!=null){check(t,f,n);ok(MotionSampling.bytes(f,b,44)<=500*1024);}
        }
        ok(MotionSampling.fit(new int[]{40,40},new int[]{600000,600000},44,500*1024,2)==null);
        System.out.println("Adaptive WebP budget: 120 to 85 frames, exact 8.73 s, short motion and hold, actual byte sizes OK");
    }
}
