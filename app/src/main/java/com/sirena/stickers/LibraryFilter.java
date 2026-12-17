package com.sirena.stickers;

import java.text.Normalizer;
import java.util.Locale;

final class LibraryFilter {
    static final int ALL=0,FAVORITES=1,ANIMATED=2,STATIC=3,AUDIO=4;
    static String normalize(String s){
        return Normalizer.normalize(s==null?"":s,Normalizer.Form.NFD)
            .replaceAll("\\p{M}","").toLowerCase(Locale.ROOT).trim();
    }
    static boolean match(String name,String query,int filter,boolean favorite,boolean animated,boolean sound){
        if(!normalize(name).contains(normalize(query)))return false;
        return switch(filter){case FAVORITES->favorite;case ANIMATED->animated;case STATIC->!animated;case AUDIO->sound;default->true;};
    }
    static boolean compatible(boolean animated,Boolean selectedType,int count){
        return count<30&&(selectedType==null||animated==selectedType);
    }
}
