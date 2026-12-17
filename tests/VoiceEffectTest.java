package com.sirena.stickers;
import java.util.Arrays;
public final class VoiceEffectTest {
    static void check(boolean good,String label){if(!good)throw new AssertionError(label);}
    static double spectral(short[] a,int f){double x=0,y=0;for(int i=4800;i<a.length-4800;i++){double t=i*2*Math.PI*f/48000;x+=a[i]*Math.cos(t);y+=a[i]*Math.sin(t);}return Math.hypot(x,y);}
    public static void main(String[] args){
        short[] input=new short[48000];for(int i=0;i<input.length;i++)input[i]=(short)(Math.sin(i*2*Math.PI*220/48000)*14000);
        short[] clean=input.clone();
        check(VoiceEffect.apply(input,VoiceEffect.ORIGINAL,48000)==input,"Original untouched");
        for(int kind=1;kind<VoiceEffect.NAMES.length;kind++){
            short[] out=VoiceEffect.apply(input,new VoiceEffect.Settings(kind,100),48000);
            check(out.length==input.length&&!Arrays.equals(out,input),"Effect duration or identity "+kind);
            check(Arrays.equals(clean,input),"Input must not be mutated");
            check(VoiceEffect.apply(input,new VoiceEffect.Settings(kind,0),48000)==input,"Zero intensity");
            int nonzero=0;for(short s:out)if(s!=0)nonzero++;check(nonzero>out.length/2,"Not silent");
        }
        short[] high=VoiceEffect.apply(input,new VoiceEffect.Settings(2,100),48000);
        short[] deep=VoiceEffect.apply(input,new VoiceEffect.Settings(1,100),48000);
        check(spectral(high,294)>spectral(high,220),"Helium pitches upward");
        check(spectral(deep,147)>spectral(deep,220),"Giant pitches downward");
        for(int i=1;i<VoiceEffect.NAMES.length;i++)check(VoiceEffect.apply(new short[1234],new VoiceEffect.Settings(i,75),48000).length==1234,"Short duration");
        System.out.println("Voice effects passed");
    }
}
