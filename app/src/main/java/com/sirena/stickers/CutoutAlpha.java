package com.sirena.stickers;

/** Convert foreground confidence to soft alpha without reviving existing transparent pixels. */
final class CutoutAlpha {
    private CutoutAlpha() {}

    static int apply(int argb,float confidence) {
        if(!Float.isFinite(confidence)||confidence<=.25f)return 0;
        if(confidence>=.75f)return (argb>>>24)==0?0:argb;
        float t=(confidence-.25f)/.50f;
        float edge=t*t*(3f-2f*t);
        int alpha=Math.round((argb>>>24)*edge);
        return alpha==0?0:(alpha<<24)|(argb&0x00ffffff);
    }

    static void apply(int[] pixels,float[] mask) {
        if(pixels.length!=mask.length)throw new IllegalArgumentException("Máscara fuera de tamaño");
        for(int i=0;i<pixels.length;i++)pixels[i]=apply(pixels[i],mask[i]);
    }
}
