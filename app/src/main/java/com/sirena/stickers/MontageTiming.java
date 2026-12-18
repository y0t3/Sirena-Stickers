package com.sirena.stickers;

/** All clip boundaries are measured in milliseconds on one uninterrupted clock. */
final class MontageTiming {
    static final int MIN=200,MAX=ClipTiming.MAX_STICKER_MS,CLIPS=5;
    static int total(int[] lengths){
        int n=0;
        for(int length:lengths){
            if(length<MIN||length>MAX)throw new IllegalArgumentException("Tramo inválido");
            n=Math.addExact(n,length);
        }
        return n;
    }
    static int[] budgets(int[] lengths,int cap){
        int total=total(lengths);
        if(lengths.length<2||lengths.length>CLIPS||total>MAX||cap<lengths.length*2)throw new IllegalArgumentException("Montaje inválido");
        int[] out=new int[lengths.length];
        int remaining=cap;
        for(int i=0;i<out.length;i++){out[i]=2;remaining-=2;}
        while(remaining>0){
            int best=-1;double priority=0;
            for(int i=0;i<out.length;i++){
                // Target approximately 24fps, with at least two sample slots per clip.
                if(out[i]>=Math.max(2,(lengths[i]+41)/42))continue;
                double p=lengths[i]/(double)out[i];if(p>priority){priority=p;best=i;}
            }
            if(best<0)break;
            out[best]++;remaining--;
        }
        return out;
    }
    static void place(short[] target,int offsetMs,int lengthMs,short[] pcm,int rate){
        int from=(int)((long)offsetMs*rate/1000),end=(int)((long)(offsetMs+lengthMs)*rate/1000);
        if(from<0||end>target.length||end<from)throw new IllegalArgumentException("Audio fuera del montaje");
        if(pcm!=null)System.arraycopy(pcm,0,target,from,Math.min(pcm.length,end-from));
    }
}
