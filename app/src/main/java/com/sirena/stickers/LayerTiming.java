package com.sirena.stickers;
final class LayerTiming {
    static final int MAX=10000;
    static int duration(int base,boolean moving,int longestOverlay){
        return Math.min(MAX,Math.max(100,moving?base:Math.max(base,longestOverlay)));
    }
    static int loop(int time,int duration){return duration<=0?0:Math.floorMod(time,duration);}
    // Keep the original base frame boundaries and subdivide long frames only.
    static int parts(int ms,int total,boolean animated){
        if(!animated)return 1;int step=Math.max(100,(total+54)/55);
        return Math.max(1,(ms+step/2)/step);
    }
    static int edge(int ms,int part,int count){return (int)((long)ms*part/count);}
}
