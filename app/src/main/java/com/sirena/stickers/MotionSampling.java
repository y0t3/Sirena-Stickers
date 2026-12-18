package com.sirena.stickers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Reduce temporal density without stretching time. Long deliberate holds stay separate. */
final class MotionSampling {
    record Sample(int source,int ms){}
    private record Run(int from,int to,int count){}
    private MotionSampling(){}
    static List<Sample> plan(int[] times,int maximum){
        if(times.length<2||maximum<2)throw new IllegalArgumentException("Animación inválida");
        int[] edges=new int[times.length+1];
        for(int i=0;i<times.length;i++){
            if(times[i]<FrameTiming.MIN)throw new IllegalArgumentException("Intervalo demasiado breve");
            edges[i+1]=Math.addExact(edges[i],times[i]);
        }
        int n=times.length,limit=Math.min(n,maximum);
        ArrayList<Sample> result=new ArrayList<>();
        if(limit==n){for(int i=0;i<n;i++)result.add(new Sample(i,times[i]));return result;}
        int[] sorted=times.clone();Arrays.sort(sorted);
        // Preserve pauses (e.g. the static tail of the scream) rather than spending
        // the reduced frame budget on an already stationary image.
        int hold=Math.max(250,3*sorted[n/2]);
        ArrayList<Run> runs=new ArrayList<>();int from=0;
        for(int i=0;i<n;i++)if(times[i]>=hold){
            if(i>from)runs.add(new Run(from,i,1));
            runs.add(new Run(i,i+1,1));from=i+1;
        }
        if(from<n)runs.add(new Run(from,n,1));
        if(runs.size()>limit){runs.clear();runs.add(new Run(0,n,1));}
        int remaining=limit-runs.size();
        while(remaining>0){
            int best=-1;double score=0;
            for(int i=0;i<runs.size();i++){
                Run r=runs.get(i);int size=r.to-r.from;
                if(r.count>=size)continue;
                double priority=size/(double)(r.count+1);
                if(priority>score){best=i;score=priority;}
            }
            if(best<0)break;
            Run r=runs.get(best);runs.set(best,new Run(r.from,r.to,r.count+1));remaining--;
        }
        for(Run r:runs){
            if(r.count==r.to-r.from){for(int i=r.from;i<r.to;i++)append(result,i,times[i]);continue;}
            int duration=edges[r.to]-edges[r.from],source=r.from;
            if(r.count>duration/FrameTiming.MIN)throw new IllegalArgumentException("Muestreo inválido");
            for(int part=0;part<r.count;part++){
                int a=(int)((long)duration*part/r.count),b=(int)((long)duration*(part+1)/r.count);
                // The first image keeps the run's starting pose. Subsequent samples
                // represent the midpoint of each evenly timed window.
                int at=edges[r.from]+(part==0?0:a+(b-a)/2);
                while(source+1<r.to&&edges[source+1]<=at)source++;
                append(result,source,b-a);
            }
        }
        if(result.size()==1){
            Sample s=result.remove(0);int a=s.ms/2;result.add(new Sample(s.source,a));result.add(new Sample(s.source,s.ms-a));
        }
        return result;
    }
    private static void append(ArrayList<Sample> out,int source,int ms){
        int last=out.size()-1;
        if(last>=0&&out.get(last).source==source){Sample s=out.get(last);out.set(last,new Sample(source,s.ms+ms));}
        else out.add(new Sample(source,ms));
    }
    static long bytes(List<Sample> samples,int[] frameBytes,int header){
        long total=header;for(Sample s:samples)total+=frameBytes[s.source];return total;
    }
    /** Find a fitting schedule, preferring the largest motion budget. No binary search:
        selected frames can differ in byte size, so fit is not strictly monotonic. */
    static List<Sample> fit(int[] times,int[] frameBytes,int header,int limit,int minimum){
        for(int max=times.length;max>=Math.max(2,minimum);max--){
            List<Sample> samples=plan(times,max);
            if(bytes(samples,frameBytes,header)<=limit)return samples;
        }
        return null;
    }
}
