package com.sirena.stickers;
final class ClipTiming {
    static final int MAX_STICKER_MS=10000, MIN_SOURCE_MS=200;
    static int maximumSource(int total,int start,float speed){
        return Math.max(0,Math.min(total-start,(int)Math.floor(MAX_STICKER_MS*(double)speed)));
    }
    static int outputMs(int source,float speed){return Math.round(source/speed);}
    static int visiblePosition(int from,int until,int previous,int reported,long playingMs,long unchangedMs,boolean playing){
        if(!playing)return previous;
        long expected=Math.min((long)until,from+Math.max(0L,playingMs));
        boolean plausible=reported>=from&&reported<=until&&reported<=expected+750;
        long candidate=plausible&&unchangedMs<500?reported:expected;
        // Never make the playhead go backwards between seeks.
        return (int)Math.max(previous,Math.min((long)until,candidate));
    }
    static int scaledFrame(int elapsed,int duration,float speed){
        return Math.max(8,outputMs(elapsed+duration,speed)-outputMs(elapsed,speed));
    }
}
