package com.sirena.stickers;

import java.util.*;

public class TemporalMapTest {
    static void ok(boolean value){if(!value)throw new AssertionError("Advanced time");}
    static void check(TemporalMap m,int[] raw){
        var plan=m.schedule(raw);ok(plan.size()>=2);
        ok(plan.stream().mapToInt(TemporalMap.Sample::ms).sum()==m.duration);
        for(var f:plan)ok(f.source()>=0&&f.source()<raw.length&&f.ms()>=FrameTiming.MIN);
        for(int t=0;t<m.duration;t+=37)ok(m.sourceAt(t)>=0&&m.sourceAt(t)<m.sourceDuration);
    }
    public static void main(String[] args){
        int[] quarter={250,250,250,250};
        var spec=TemporalMap.Spec.normal();
        var reversed=spec.mode(TemporalMap.Mode.REVERSE).map(1000,1);
        ok(reversed.duration==1000&&reversed.sourceAt(0)==999&&reversed.sourceAt(999)==0);
        ok(reversed.outputAt(999)==0&&reversed.outputAt(0)==999);
        var r=reversed.schedule(quarter);ok(r.get(0).source()==3&&r.get(3).source()==0);
        var boom=spec.mode(TemporalMap.Mode.BOOMERANG).map(1000,1);
        ok(boom.duration==2000&&boom.sourceAt(999)==999&&boom.sourceAt(1000)==999&&boom.sourceAt(1999)==0);
        ok(boom.schedule(quarter).size()==7);check(boom,quarter);
        var frozen=new TemporalMap.Spec(TemporalMap.Mode.FREEZE,500,700,750,0).map(1000,1);
        ok(frozen.duration==1750&&frozen.sourceAt(500)==500&&frozen.sourceAt(1249)==500&&frozen.sourceAt(1250)==500&&frozen.sourceAt(1749)==999);
        var f=frozen.schedule(quarter);ok(f.stream().anyMatch(s->s.source()==2&&s.ms()==1000));check(frozen,quarter);
        var ranged=new TemporalMap.Spec(TemporalMap.Mode.SPEED_RANGE,250,750,750,0).map(1000,1);
        ok(ranged.duration==1500&&ranged.sourceAt(250)==250&&ranged.sourceAt(1249)==749&&ranged.sourceAt(1250)==750);
        ok(ranged.outputAt(500)==750);
        var rs=ranged.schedule(quarter);ok(rs.get(0).ms()==250&&rs.get(1).ms()==500&&rs.get(2).ms()==500&&rs.get(3).ms()==250);check(ranged,quarter);
        short[] input=new short[1000];for(int i=0;i<input.length;i++)input[i]=(short)i;
        var reversedAudio=reversed.audio(input,1000,9800);ok(reversedAudio.length==1000&&reversedAudio[0]==999&&reversedAudio[999]==0);
        var boomAudio=boom.audio(input,1000,9800);ok(boomAudio.length==2000&&boomAudio[1000]==999&&boomAudio[1999]==0);
        var freezeAudio=frozen.audio(input,1000,9800);ok(freezeAudio.length==1750&&freezeAudio[499]==499&&freezeAudio[500]==0&&freezeAudio[1249]==0&&freezeAudio[1250]==500);
        var rangedAudio=ranged.audio(input,1000,9800);ok(rangedAudio.length==1500&&rangedAudio[250]==250&&rangedAudio[750]==500&&rangedAudio[1250]==750);
        ok(TemporalMap.fitSource(spec.mode(TemporalMap.Mode.BOOMERANG),8730,1)==5000);
        ok(TemporalMap.fitSource(new TemporalMap.Spec(TemporalMap.Mode.FREEZE,500,700,1000,0),10000,1)==9000);
        Random random=new Random(216);
        for(int i=0;i<600;i++){
            int d=200+random.nextInt(19800),a=random.nextInt(1000),z=a+1+random.nextInt(1000-a);float speed=new float[]{.75f,1,1.25f,1.5f,2}[random.nextInt(5)];
            var mode=TemporalMap.Mode.values()[random.nextInt(5)];
            var edited=new TemporalMap.Spec(mode,a,z,250+250*random.nextInt(12),random.nextInt(6)).map(d,speed);
            check(edited,FrameTiming.balanced(d,120,42));
        }
        System.out.println("Advanced time: reverse, boomerang, freeze, speed range, audio remapping, exact duration and trim limit OK");
    }
}
