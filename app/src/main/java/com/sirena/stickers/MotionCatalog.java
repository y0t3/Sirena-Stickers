package com.sirena.stickers;
import java.util.Arrays;

/** Effect identifiers are independent of dropdown order, including old draft IDs. */
final class MotionCatalog {
    static final String[] NAMES={"Sin animación","Impacto cómic","Glitch RGB","Neón eléctrico","Revelado láser","Giro 3D","Estela fantasma","Explosión pixel"};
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
    static int frames(int duration){return Math.min(60,Math.max(2,(duration+79)/80));}
    static int edge(int duration,int count,int i){return duration*i/count;}
}
