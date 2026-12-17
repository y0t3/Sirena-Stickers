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
    record Scream(float scale,float dx,float dy,float rotation){}
    static Scream scream(int frame,int elapsed,int duration){
        if(frame==0)return new Scream(.62f,0,0,0);
        float hit=(float)Math.exp(-Math.max(0,elapsed-80)/260f);
        float tail=Math.max(0,Math.min(1,(duration-elapsed)/180f));
        float energy=(.70f+.30f*hit)*tail;
        int h=frame*0x9e3779b9;h^=h>>>16;
        float side=(frame%2==0?-1:1),vertical=((h&31)/15.5f-1);
        float scale=1f+.29f*hit+.09f*energy*side;
        return new Scream(scale,side*(13+13*hit)*energy,vertical*15*energy,side*(2.8f+2.1f*hit)*energy);
    }
    static int frames(int duration){return Math.min(60,Math.max(2,(duration+79)/80));}
    static int edge(int duration,int count,int i){return duration*i/count;}
}
