package com.sirena.stickers;
final class ClipTiming {
    static final int MAX_STICKER_MS=10000, MIN_SOURCE_MS=200;
    static int maximumSource(int total,int start,float speed){
        return Math.max(0,Math.min(total-start,(int)Math.floor(MAX_STICKER_MS*(double)speed)));
    }
    static int clamp(int x,int lo,int hi){return Math.max(lo,Math.min(hi,x));}
    static int translateStart(int target,int length,int min,int max){return clamp(target,min,max-length);}
    static int moveStart(int target,int end,int min,int maxLength){return clamp(target,Math.max(min,end-maxLength),end-MIN_SOURCE_MS);}
    static int moveEnd(int target,int start,int max,int maxLength){return clamp(target,start+MIN_SOURCE_MS,Math.min(max,start+maxLength));}
    static int boundedEnd(int total,int end,int min){return end>=min?Math.min(total,end):total;}
    static int trailingStart(int end,int maxLength){return Math.max(0,end-Math.max(0,maxLength));}
    static int audioEnd(int total,int requested){int end=requested>=100?(total>0?Math.min(total,requested):requested):0;return end/100*100;}
    static int audioLength(int length,int start,int end){return end>0?Math.max(0,Math.min(length,end-start)):length;}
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

