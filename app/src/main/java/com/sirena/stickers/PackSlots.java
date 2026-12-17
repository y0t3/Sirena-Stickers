package com.sirena.stickers;
import java.util.*;
import java.io.IOException;

/** Stable asset IDs, distinct from the visual positions in a pack. */
final class PackSlots {
    static List<Integer> legacy(int count)throws IOException{
        if(count<1||count>30)throw new IOException("Cantidad de stickers inválida");
        ArrayList<Integer> slots=new ArrayList<>();for(int i=1;i<=count;i++)slots.add(i);
        return Collections.unmodifiableList(new ArrayList<>(slots));
    }
    static List<Integer> validate(List<Integer> slots,int count,int next)throws IOException{
        if(count<1||count>30||slots.size()!=count||new HashSet<>(slots).size()!=count||next<2)throw new IOException("Índice del pack inválido");
        for(int slot:slots)if(slot<1||slot>=next)throw new IOException("Archivo del pack inválido");
        return Collections.unmodifiableList(new ArrayList<>(slots));
    }
    static List<Integer> keep(List<Integer> slots,Set<Integer> remove)throws IOException{
        if(remove.isEmpty()||!slots.containsAll(remove))throw new IOException("La selección cambió");
        ArrayList<Integer> kept=new ArrayList<>();for(int slot:slots)if(!remove.contains(slot))kept.add(slot);
        if(kept.isEmpty())throw new IOException("Dejá al menos un sticker o eliminá el pack completo.");
        return Collections.unmodifiableList(new ArrayList<>(kept));
    }
    static String image(int slot){return String.format(Locale.ROOT,"%02d.webp",slot);}
    static String audio(int slot){return String.format(Locale.ROOT,"%02d.opus",slot);}
}
