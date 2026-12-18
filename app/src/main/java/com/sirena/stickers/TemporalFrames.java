package com.sirena.stickers;

import android.graphics.Bitmap;
import java.util.*;

/** Apply the shared edit clock before compositing independent text and layers. */
final class TemporalFrames {
    static List<Workshop.Frame> apply(List<Workshop.Frame> original,TemporalMap map){
        int[] times=original.stream().mapToInt(Workshop.Frame::ms).toArray();
        List<TemporalMap.Sample> schedule=map.schedule(times);
        // A boomerang can reuse the same source bitmap twice. Bound unique composed frames
        // rather than duplicating hundreds of 512px images on a small heap.
        Runtime rt=Runtime.getRuntime();long available=rt.maxMemory()-(rt.totalMemory()-rt.freeMemory());
        int extra=(int)Math.max(1,Math.min(120,(available-24L*1024*1024)/(512L*512*4)));
        int maximum=Math.max(2,Math.min(120,original.size()+extra));
        List<TemporalMap.Sample> selected=schedule;
        for(int count=Math.min(schedule.size(),maximum);count>=2;count--){
            if(count<schedule.size()){
                int[] outputTimes=schedule.stream().mapToInt(TemporalMap.Sample::ms).toArray();
                ArrayList<TemporalMap.Sample> reduced=new ArrayList<>();
                for(MotionSampling.Sample s:MotionSampling.plan(outputTimes,count))
                    reduced.add(new TemporalMap.Sample(schedule.get(s.source()).source(),s.ms()));
                selected=reduced;
            }
            HashSet<Integer> distinct=new HashSet<>();for(TemporalMap.Sample s:selected)distinct.add(s.source());
            if(selected.size()-distinct.size()<=extra||count==2)break;
        }
        ArrayList<Workshop.Frame> out=new ArrayList<>();ArrayList<Bitmap> copies=new ArrayList<>();HashSet<Integer> used=new HashSet<>();
        try{
            for(TemporalMap.Sample s:selected){
                Bitmap b=original.get(s.source()).image();
                if(!used.add(s.source())){b=b.copy(Bitmap.Config.ARGB_8888,true);copies.add(b);}
                out.add(new Workshop.Frame(b,s.ms()));
            }
            for(int i=0;i<original.size();i++)if(!used.contains(i))original.get(i).image().recycle();
            return out;
        }catch(RuntimeException|OutOfMemoryError e){for(Bitmap b:copies)if(b!=null&&!b.isRecycled())b.recycle();throw e;}
    }
}
