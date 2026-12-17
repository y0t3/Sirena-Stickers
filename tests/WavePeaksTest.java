package com.sirena.stickers;
final class WavePeaksTest{
    static void eq(float a,float b){if(Math.abs(a-b)>.0001f)throw new AssertionError(a+" != "+b);}
    public static void main(String[] args){
        float[] p=WavePeaks.compute(new short[]{0,-32768,0,16384,0,0},3);
        eq(p[0],1);eq(p[1],.5f);eq(p[2],0);
        eq(WavePeaks.compute(new short[0],4)[3],0);
        eq(WavePeaks.compute(new short[]{8192},4)[0],.25f);
        System.out.println("WavePeaks OK");
    }
}
