package com.sirena.stickers;
import java.util.*;
public final class CaptionTimingTest {
    static void check(boolean good,String label){if(!good)throw new AssertionError(label);}
    public static void main(String[] args){
        List<CaptionTiming.Word> words=Arrays.asList(new CaptionTiming.Word(100,400,"hola"),new CaptionTiming.Word(420,900,"amigo"),new CaptionTiming.Word(1800,2100,"qué"),new CaptionTiming.Word(2120,2500,"tal"));
        List<CaptionTiming.Cue> a=CaptionTiming.group(words,1f,0,3000);
        check(a.size()==2&&a.get(0).text().equals("Hola amigo")&&a.get(1).start()==1800,"Groups respect pauses");
        var b=CaptionTiming.group(words,2f,300,1550);
        check(b.get(0).start()==350&&b.get(b.size()-1).end()<=1550,"Speed and delay applied");
        for(int i=1;i<b.size();i++)check(b.get(i).start()>=b.get(i-1).end(),"No overlaps");
        check(CaptionTiming.group(words,1f,0,60).isEmpty(),"Outside time window");
        check(CaptionTiming.group(List.of(new CaptionTiming.Word(0,100,"[unk]")),1,0,500).isEmpty(),"Unknown token ignored");
        short[] down=CaptionTiming.downsample48to16(new short[]{3,6,9,12,15,18,1});check(Arrays.equals(down,new short[]{6,15}),"Correct resample");
        System.out.println("Caption timing passed");
    }
}
