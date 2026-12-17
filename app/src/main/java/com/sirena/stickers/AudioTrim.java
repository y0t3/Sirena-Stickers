package com.sirena.stickers;

/** Source-time range math shared by the waveform gestures and unit tests. */
final class AudioTrim {
    record Range(int start,int end){int length(){return end-start;}}
    static int clamp(int v,int lo,int hi){return Math.max(lo,Math.min(hi,v));}
    static Range normalize(int lo,int hi,int min,int max,int start,int end){
        if(hi<=lo||max<=0)return new Range(lo,lo);
        int cap=Math.min(hi-lo,max),floor=Math.max(1,Math.min(min,cap));
        int length=clamp(end-start,floor,cap),a=clamp(start,lo,hi-length);
        return new Range(a,a+length);
    }
    static Range move(Range r,int target,int lo,int hi){
        int a=clamp(target,lo,hi-r.length());return new Range(a,a+r.length());
    }
    static Range resize(Range r,boolean left,int target,int lo,int hi,int min,int max){
        int floor=Math.min(min,r.length());int cap=Math.min(hi-lo,max);
        if(left)return new Range(clamp(target,Math.max(lo,r.end()-cap),r.end()-floor),r.end());
        return new Range(r.start(),clamp(target,r.start()+floor,Math.min(hi,r.start()+cap)));
    }
    static int centeredWindow(int start,int end,int lo,int hi,int width){
        return clamp((int)(((long)start+end-width)/2),lo,Math.max(lo,hi-width));
    }
}
