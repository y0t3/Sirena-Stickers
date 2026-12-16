package com.sirena.stickers;
final class CutoutAlphaTest {
    static void check(boolean value){if(!value)throw new AssertionError("alpha incorrecto");}
    public static void main(String[] args){
        int pixel=0xff123456;
        check(CutoutAlpha.apply(pixel,0)==0);
        check(CutoutAlpha.apply(pixel,.25f)==0);
        check(CutoutAlpha.apply(pixel,.75f)==pixel);
        check(CutoutAlpha.apply(pixel,1)==pixel);
        check(CutoutAlpha.apply(0x00123456,1)==0);
        check(CutoutAlpha.apply(0x80123456,.5f)==0x40123456);
        check(CutoutAlpha.apply(pixel,Float.NaN)==0);
        int[] first={pixel,pixel,pixel},next={pixel,pixel,pixel};
        CutoutAlpha.apply(first,new float[]{1,0,0});
        CutoutAlpha.apply(next,new float[]{0,0,1});
        check(first[0]==pixel&&first[1]==0&&first[2]==0);
        check(next[0]==0&&next[1]==0&&next[2]==pixel);
        System.out.println("CutoutAlpha OK");
    }
}
