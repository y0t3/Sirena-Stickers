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
        // Actual media clock is preferred during normal playback.
        eq(ClipTiming.visiblePosition(0,10000,0,950,1000,0,true),950);
        // Reject stale end-of-segment positions, but keep the counter moving.
        eq(ClipTiming.visiblePosition(0,10000,0,9999,200,0,true),200);
        eq(ClipTiming.visiblePosition(5000,15000,5000,5000,1000,1000,true),6000);
        eq(ClipTiming.visiblePosition(5000,15000,6000,5000,1500,1500,false),6000);
        eq(ClipTiming.visiblePosition(5000,15000,6000,5900,1100,0,true),6000);
        eq(ClipTiming.visiblePosition(0,10000,9000,0,11000,11000,true),10000);
        // Up-to-here: preserve the watched prefix and choose a trailing legal clip.
        eq(ClipTiming.boundedEnd(191000,141200,200),141200);
        eq(ClipTiming.trailingStart(141200,10000),131200);
        eq(ClipTiming.boundedEnd(191000,0,200),191000);
        eq(ClipTiming.boundedEnd(191000,200000,200),191000);
        eq(ClipTiming.trailingStart(1800,10000),0);
        eq(ClipTiming.audioEnd(191000,141253),141200);
        eq(ClipTiming.audioLength(9800,140000,141200),1200);
        eq(ClipTiming.audioLength(9800,140000,0),9800);
        eq(ClipTiming.moveStart(324000,350000,324000,10000),340000);
        eq(ClipTiming.moveStart(348000,350000,324000,10000),348000);
        eq(ClipTiming.moveEnd(360000,340000,350000,10000),350000);
        eq(ClipTiming.moveEnd(340000,340000,350000,10000),340200);
        eq(ClipTiming.translateStart(340000,10000,324000,350000),340000);
        eq(ClipTiming.translateStart(330000,10000,324000,350000),330000);
        eq(ClipTiming.translateStart(360000,10000,324000,350000),340000);
        eq(ClipTiming.translateStart(300000,10000,324000,350000),324000);
        eq(ClipTiming.translateStart(330000,26000,324000,350000),324000);
        System.out.println("ClipTiming: trim, speed and live playhead tests OK");
    }
}

