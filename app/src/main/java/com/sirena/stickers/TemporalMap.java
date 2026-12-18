package com.sirena.stickers;

import java.util.*;

/** Immutable source-to-output edit clock. Source coordinates are relative to the selected trim.
 * The same segments drive image sampling, tracking, scrubbing and remapped audio. */
final class TemporalMap {
    enum Mode { NORMAL, REVERSE, BOOMERANG, FREEZE, SPEED_RANGE }
    static final float[] SPEEDS={.5f,.75f,1f,1.25f,1.5f,2f};
    record Spec(Mode mode,int from,int to,int hold,int speedIndex){
        Spec{
            if(mode==null)mode=Mode.NORMAL;
            from=Math.max(0,Math.min(999,from));to=Math.max(from+1,Math.min(1000,to));
            hold=Math.max(250,Math.min(3000,hold));speedIndex=Math.max(0,Math.min(SPEEDS.length-1,speedIndex));
        }
        static Spec normal(){return new Spec(Mode.NORMAL,330,670,750,0);}
        Spec mode(Mode value){return new Spec(value,from,to,hold,speedIndex);}
        Spec range(int a,int b){return new Spec(mode,a,b,hold,speedIndex);}
        Spec hold(int ms){return new Spec(mode,from,to,ms,speedIndex);}
        Spec speed(int index){return new Spec(mode,from,to,hold,index);}
        boolean active(){return mode!=Mode.NORMAL;}
        TemporalMap map(int duration,float baseSpeed){return new TemporalMap(this,duration,baseSpeed);}
    }
    record Segment(int from,int to,int outputStart,int outputEnd,boolean reverse,boolean freeze){
        int duration(){return outputEnd-outputStart;}
        int length(){return to-from;}
    }
    record Sample(int source,int ms){}
    final Spec spec;final int sourceDuration,duration;final float baseSpeed;final List<Segment> segments;
    private TemporalMap(Spec spec,int sourceDuration,float speed){
        this.spec=spec;this.sourceDuration=Math.max(1,sourceDuration);this.baseSpeed=speed;
        int d=this.sourceDuration,p=point(spec.from,d),q=Math.max(p+1,edge(spec.to,d));
        q=Math.min(d,q);ArrayList<Segment> out=new ArrayList<>();
        switch(spec.mode){
            case NORMAL -> add(out,0,d,speed,false);
            case REVERSE -> add(out,0,d,speed,true);
            case BOOMERANG -> {add(out,0,d,speed,false);add(out,0,d,speed,true);}
            case FREEZE -> {
                add(out,0,p,speed,false);int begin=end(out);
                out.add(new Segment(p,p,begin,begin+spec.hold,false,true));add(out,p,d,speed,false);
            }
            case SPEED_RANGE -> {add(out,0,p,speed,false);add(out,p,q,SPEEDS[spec.speedIndex],false);add(out,q,d,speed,false);}
        }
        segments=Collections.unmodifiableList(out);duration=end(out);
    }
    static int edge(int permille,int duration){return (int)Math.round(duration*permille/1000.0);}
    static int point(int permille,int duration){return Math.max(0,Math.min(duration-1,edge(permille,duration)));}
    static int end(List<Segment> out){return out.isEmpty()?0:out.get(out.size()-1).outputEnd;}
    static void add(List<Segment> out,int from,int to,float speed,boolean reverse){
        if(to<=from)return;int start=end(out),len=Math.max(1,ClipTiming.outputMs(to-from,speed));
        out.add(new Segment(from,to,start,start+len,reverse,false));
    }
    int sourceAt(int output){
        int t=ClipTiming.clamp(output,0,duration-1);
        for(Segment s:segments)if(t<s.outputEnd){
            if(s.freeze)return s.from;
            int offset=(int)((long)(t-s.outputStart)*s.length()/s.duration());
            return s.reverse?s.to-1-offset:s.from+offset;
        }
        return sourceDuration-1;
    }
    /** Source scrubbing chooses the forward occurrence when boomerang repeats a frame. */
    int outputAt(int source){
        int t=ClipTiming.clamp(source,0,sourceDuration-1);
        for(Segment s:segments){
            if(s.freeze&&t==s.from)return s.outputStart;
            if(!s.freeze&&t>=s.from&&t<s.to){
                int delta=s.reverse?s.to-1-t:t-s.from;
                return s.outputStart+Math.min(s.duration()-1,(int)((long)delta*s.duration()/s.length()));
            }
        }
        return duration-1;
    }
    /** Source frame intervals mapped into the edited clock, with exact total duration. */
    List<Sample> schedule(int[] sourceTimes){
        if(sourceTimes.length==0)throw new IllegalArgumentException("Sin fotogramas");
        int[] edges=new int[sourceTimes.length+1];
        for(int i=0;i<sourceTimes.length;i++)edges[i+1]=Math.addExact(edges[i],sourceTimes[i]);
        if(Math.abs(edges[edges.length-1]-sourceDuration)>100)throw new IllegalArgumentException("El original y el recorte tienen duraciones distintas. Ajustá el tramo.");
        // A decoder can round the final boundary by one frame. Fill or trim that small tail.
        edges[edges.length-1]=Math.max(edges[edges.length-2],sourceDuration);
        ArrayList<Sample> out=new ArrayList<>();
        for(Segment s:segments){
            if(s.freeze){append(out,indexAt(edges,s.from),s.duration());continue;}
            int elapsed=0,prev=0,n=sourceTimes.length;
            for(int j=0;j<n;j++){
                int i=s.reverse?n-1-j:j;
                int overlap=Math.max(0,Math.min(s.to,edges[i+1])-Math.max(s.from,edges[i]));
                if(overlap==0)continue;elapsed+=overlap;
                int now=(int)((long)elapsed*s.duration()/s.length());
                append(out,i,now-prev);prev=now;
            }
            if(prev<s.duration())append(out,indexAt(edges,s.reverse?s.from:s.to-1),s.duration()-prev);
        }
        if(out.size()==1){Sample v=out.remove(0);out.add(new Sample(v.source,v.ms/2));out.add(new Sample(v.source,v.ms-v.ms/2));}
        if(out.isEmpty())throw new IllegalArgumentException("No hay cuadros en el movimiento");
        int[] times=out.stream().mapToInt(Sample::ms).toArray();
        // A split exactly on a frame boundary can make a tiny interval. The
        // existing timing balancer shifts boundaries, never the total clock.
        int[] adjusted=FrameTiming.preserve(times);
        for(int i=0;i<out.size();i++)out.set(i,new Sample(out.get(i).source,adjusted[i]));
        return out;
    }
    static int indexAt(int[] edges,int t){
        int i=Arrays.binarySearch(edges,t);if(i<0)i=-i-2;
        return Math.max(0,Math.min(edges.length-2,i));
    }
    static void append(ArrayList<Sample> out,int source,int ms){
        if(ms<=0)return;int last=out.size()-1;
        if(last>=0&&out.get(last).source==source){Sample p=out.get(last);out.set(last,new Sample(source,p.ms+ms));}
        else out.add(new Sample(source,ms));
    }
    /** Remap mono PCM to the edited video. Frozen sections are silent; reverse
        legs reverse audio; speed changes resample with interpolation. */
    short[] audio(short[] pcm,int rate,int outputLimit){
        int count=(int)((long)Math.min(duration,outputLimit)*rate/1000);
        short[] out=new short[Math.max(0,count)];
        for(Segment s:segments){
            if(s.freeze)continue;
            int a=Math.min(out.length,(int)((long)s.outputStart*rate/1000)),b=Math.min(out.length,(int)((long)s.outputEnd*rate/1000));
            double first=s.from*rate/1000.0,last=s.to*rate/1000.0;
            for(int i=a;i<b;i++){
                double pos=(i-a)*(last-first)/Math.max(1,(long)s.duration()*rate/1000);
                double at=s.reverse?last-1-pos:first+pos;
                if(at<0||at>=pcm.length)continue;
                int lo=(int)at,hi=Math.min(pcm.length-1,lo+1);
                out[i]=(short)Math.round(pcm[lo]+(pcm[hi]-pcm[lo])*(at-lo));
            }
        }
        return out;
    }
    static int fitSource(Spec spec,int source,float speed){
        int lo=200,hi=Math.max(lo,source),best=lo;
        while(lo<=hi){int mid=(lo+hi)>>>1;if(spec.map(mid,speed).duration<=ClipTiming.MAX_STICKER_MS){best=mid;lo=mid+1;}else hi=mid-1;}
        return best;
    }
}
