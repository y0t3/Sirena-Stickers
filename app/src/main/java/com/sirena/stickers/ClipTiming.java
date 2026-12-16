package com.sirena.stickers;
final class ClipTiming {
    static final int MAX_STICKER_MS=10000, MIN_SOURCE_MS=200;
    static int maximumSource(int total,int start,float speed){
        return Math.max(0,Math.min(total-start,(int)Math.floor(MAX_STICKER_MS*(double)speed)));
    }
    static int outputMs(int source,float speed){return Math.round(source/speed);}
    static int scaledFrame(int elapsed,int duration,float speed){
        return Math.max(8,outputMs(elapsed+duration,speed)-outputMs(elapsed,speed));
    }
}
