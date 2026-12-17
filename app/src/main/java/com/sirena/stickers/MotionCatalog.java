package com.sirena.stickers;
import java.util.Arrays;

/** Effect identifiers are independent of dropdown order, including old draft IDs. */
final class MotionCatalog {
    static final String[] NAMES={"Sin animación","Impacto cómic","Glitch RGB","Neón eléctrico","Revelado láser","Giro 3D","Estela fantasma","Explosión pixel","¡Grito!"};
    static final int FIRST=10;
    static int index(int id){return id>=FIRST&&id<FIRST+NAMES.length-1?id-FIRST+1:0;}
    static boolean legacy(int id){return id>0&&id<FIRST;}
    static String[] choices(int legacyId,String oldName){
        if(!legacy(legacyId))return NAMES.clone();
        String[] a=Arrays.copyOf(NAMES,NAMES.length+1);a[a.length-1]="Anterior · "+oldName;return a;
    }
    static int selectedId(int index,int legacyId){
        if(index==NAMES.length&&legacy(legacyId))return legacyId;
        return index>0&&index<NAMES.length?FIRST+index-1:0;
    }
    static int selectedIndex(int id){return legacy(id)?NAMES.length:index(id);}
    static final int SCREAM=17;
    // One short shout, not a normalized animation stretched to the audio length.
    static final int SCREAM_GROW=240,SCREAM_SETTLE=640,SCREAM_STEP=40;
    record Scream(float scale,float dx,float dy,float rotation){}
    static Scream scream(int frame,int elapsed,int duration){
        int t=Math.max(0,elapsed);
        if(t<SCREAM_GROW){
            float u=t/(float)SCREAM_GROW;
            // Accelerate out of the center, then arrive exactly at the chosen text size.
            float growth=u*u*(3-2*u);
            return new Scream(.12f+.88f*growth,0,0,0);
        }
        if(t>=SCREAM_SETTLE)return new Scream(1,0,0,0);
        int beat=(t-SCREAM_GROW)/SCREAM_STEP;
        float energy=1-Math.max(0,t-(SCREAM_GROW+160))/(float)(SCREAM_SETTLE-SCREAM_GROW-160);
        float side=(beat&1)==0?1:-1;
        float vertical=switch(beat%4){case 0->-.60f;case 1->.72f;case 2->.33f;default->-.77f;};
        return new Scream(1+.045f*energy*side,side*20*energy,vertical*15*energy,side*2.5f*energy);
    }
    /** Tick edges in milliseconds: fast movement, one efficient final hold. */
    static int[] screamEdges(int duration){
        int total=Math.max(1000,Math.min(9800,duration));
        int[] edges=new int[SCREAM_SETTLE/SCREAM_STEP+2];
        for(int i=0;i<edges.length-1;i++)edges[i]=i*SCREAM_STEP;
        edges[edges.length-1]=total;
        return edges;
    }
    static int frames(int duration){return Math.min(60,Math.max(2,(duration+79)/80));}
    static int edge(int duration,int count,int i){return duration*i/count;}
}
