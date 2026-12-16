package com.sirena.stickers;
public class ClipTimingTest {
    static void eq(int a,int b){if(a!=b)throw new AssertionError(a+" != "+b);}
    public static void main(String[] args){
        eq(ClipTiming.maximumSource(42100,0,1),10000);
        eq(ClipTiming.maximumSource(42100,0,2),20000);
        eq(ClipTiming.maximumSource(42100,0,.75f),7500);
        eq(ClipTiming.maximumSource(42100,40000,1),2100);
        for(float speed:new float[]{.75f,1,1.25f,1.5f,2}){
            int duration=ClipTiming.maximumSource(42100,0,speed),step=(int)Math.ceil(duration/60.0),sum=0;
            for(int t=0;t<duration;t+=step)sum+=ClipTiming.scaledFrame(t,Math.min(step,duration-t),speed);
            eq(sum,10000);
        }
        System.out.println("ClipTiming: 10 seconds, speed and trim tests OK");
    }
}
