package com.sirena.stickers;

import java.util.*;

/** Immutable output-time motion path; each key stores an independent layer pose. */
final class KeyframeMotion {
    static final int MAX_KEYS=16,MAX_DURATION=10000;
    record Pose(float x,float y,float scale,float rotation,float opacity){
        Pose{x=finite(x,.5f,-.5f,1.5f);y=finite(y,.5f,-.5f,1.5f);scale=finite(scale,.48f,.04f,2);rotation=finite(rotation,0,-180,180);opacity=finite(opacity,100,0,100);}
    }
    record Key(int ms,Pose pose){}
    record Path(int duration,List<Key> keys){
        Path{
            duration=Math.max(200,Math.min(MAX_DURATION,duration));
            TreeMap<Integer,Pose> ordered=new TreeMap<>();
            for(Key k:keys)if(k!=null&&k.pose()!=null&&k.ms()>=0&&k.ms()<duration)ordered.put(k.ms(),k.pose());
            if(ordered.isEmpty()||ordered.size()>MAX_KEYS)throw new IllegalArgumentException("Puntos inválidos");
            ArrayList<Key> out=new ArrayList<>();for(Map.Entry<Integer,Pose> e:ordered.entrySet())out.add(new Key(e.getKey(),e.getValue()));
            keys=Collections.unmodifiableList(out);
        }
        Pose at(int ms){
            Key before=keys.get(0);if(ms<=before.ms())return before.pose();
            for(int i=1;i<keys.size();i++){
                Key end=keys.get(i);if(ms<=end.ms()){float t=(ms-before.ms())/(float)(end.ms()-before.ms());return interpolate(before.pose(),end.pose(),t*t*(3-2*t));}before=end;
            }return before.pose();
        }
        int indexAt(int ms){for(int i=0;i<keys.size();i++)if(keys.get(i).ms()==ms)return i;return -1;}
        Path put(int ms,Pose p){
            ms=Math.max(0,Math.min(MAX_DURATION-1,ms));ArrayList<Key> next=new ArrayList<>(keys);
            int index=indexAt(ms);if(index>=0)next.set(index,new Key(ms,p));else{if(next.size()>=MAX_KEYS)return this;next.add(new Key(ms,p));}
            return new Path(Math.max(duration,ms+1),next);
        }
        Path remove(int ms){if(keys.size()<=1)return this;ArrayList<Key> next=new ArrayList<>(keys);next.removeIf(k->k.ms()==ms);return new Path(duration,next);}
        Path resize(int target){
            target=Math.max(200,Math.min(MAX_DURATION,target));ArrayList<Key> next=new ArrayList<>();
            for(Key k:keys)next.add(new Key(Math.round(k.ms()*(target-1f)/(duration-1)),k.pose()));return new Path(target,next);
        }
        boolean anyVisible(){for(Key k:keys)if(k.pose().opacity()>0)return true;return false;}
    }
    static Path start(int duration,Pose p){return new Path(duration,Collections.singletonList(new Key(0,p)));}
    static float finite(float n,float fallback,float lo,float hi){return Float.isFinite(n)?Math.max(lo,Math.min(hi,n)):fallback;}
    static float mix(float a,float b,float t){return a+(b-a)*t;}
    static Pose interpolate(Pose a,Pose b,float t){return new Pose(mix(a.x(),b.x(),t),mix(a.y(),b.y(),t),mix(a.scale(),b.scale(),t),mix(a.rotation(),b.rotation(),t),mix(a.opacity(),b.opacity(),t));}
}
