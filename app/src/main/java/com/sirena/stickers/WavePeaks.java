package com.sirena.stickers;

/** Peak amplitude per time bin, normalized to PCM full scale. */
final class WavePeaks {
    static float[] compute(short[] samples,int bins){
        if(bins<1)throw new IllegalArgumentException("bins");
        float[] out=new float[bins];if(samples.length==0)return out;
        for(int i=0;i<samples.length;i++){
            int bin=(int)((long)i*bins/samples.length);
            float peak=Math.abs((int)samples[i])/32768f;
            if(peak>out[bin])out[bin]=peak;
        }
        return out;
    }
}
