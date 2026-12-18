package com.sirena.stickers;

/** Sample the frame actually displayed at each requested instant, in presentation order. */
final class VideoSamplePlan {
    private final int[] intervals;
    private int index;
    private long targetUs;
    VideoSamplePlan(int startMs,int duration,int maximum,int step){
        intervals=FrameTiming.balanced(duration,maximum,step);
        targetUs=startMs*1000L;
    }
    boolean done(){return index==intervals.length;}
    /** Assign all sampling instants strictly before the next decoded frame to the current one. */
    int before(long nextPtsUs){
        int duration=0;
        while(!done()&&targetUs<nextPtsUs){
            int ms=intervals[index++];duration+=ms;targetUs+=ms*1000L;
        }
        return duration;
    }
    int finish(){return before(Long.MAX_VALUE);}
    static int capacity(long available,int width,int height){
        long sourceBytes=4L*Math.max(1,width)*Math.max(1,height);
        long budget=Math.max(0,available-48L*1024*1024);
        // Reserve space for decoded frames AND the composed 512px timeline.
        return (int)Math.max(30,Math.min(120,budget/(sourceBytes+512L*512*4)));
    }
}
