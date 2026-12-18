package com.sirena.stickers;

import java.util.Random;

public class VideoSamplePlanTest {
    static void ok(boolean value){if(!value)throw new AssertionError("PTS sampling");}
    public static void main(String[] args){
        // User's clip: 0.83 to 9.55 s; timestamps irregular, start between frames.
        int duration=8730;
        VideoSamplePlan p=new VideoSamplePlan(830,duration,120,42);
        ok(p.before(829000)==0);ok(p.before(830000)==0);
        int sum=0,count=0;long pts=821000;Random r=new Random(214);
        while(pts<9570000&&!p.done()){
            pts+=16000+r.nextInt(42000);int ms=p.before(pts);
            if(ms>0){sum+=ms;count++;}
        }
        sum+=p.finish();ok(sum==duration&&count>90&&count<=120&&p.done());
        // A VFR hold spanning several scheduled samples is one image, not a chain of stale seeks.
        p=new VideoSamplePlan(100,1000,100,50);
        ok(p.before(100000)==0);
        ok(p.before(350000)==250);
        ok(p.before(351000)==50);
        ok(p.before(800000)==400);
        ok(p.finish()==300);
        ok(p.finish()==0);
        for(int d=200;d<=20000;d+=79){
            p=new VideoSamplePlan(500,d,96,42);
            sum=0;
            for(long t=500000;t<500000+d*1000L;t+=33000)sum+=p.before(t);
            sum+=p.finish();ok(sum==d);
        }
        ok(VideoSamplePlan.capacity(256L*1024*1024,512,512)>=96);
        ok(VideoSamplePlan.capacity(64L*1024*1024,512,512)==30);
        ok(VideoSamplePlan.capacity(512L*1024*1024,288,512)==120);
        System.out.println("Sequential PTS sampling, variable-rate holds, exact trim, memory budget OK");
    }
}
