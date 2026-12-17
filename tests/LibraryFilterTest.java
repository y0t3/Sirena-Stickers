package com.sirena.stickers;
public final class LibraryFilterTest {
    static void ok(boolean pass){if(!pass)throw new AssertionError();}
    public static void main(String[] args){
        ok(LibraryFilter.match("¡Qué emoción!","  emocion ",LibraryFilter.ALL,false,false,false));
        ok(!LibraryFilter.match("Gato","perro",LibraryFilter.ALL,true,true,true));
        ok(LibraryFilter.match("Gato","",LibraryFilter.FAVORITES,true,false,false));
        ok(!LibraryFilter.match("Gato","",LibraryFilter.FAVORITES,false,true,true));
        ok(LibraryFilter.match("Gato","",LibraryFilter.ANIMATED,false,true,false));
        ok(LibraryFilter.match("Gato","",LibraryFilter.STATIC,false,false,false));
        ok(!LibraryFilter.match("Gato","",LibraryFilter.STATIC,true,true,true));
        ok(LibraryFilter.match("Gato","",LibraryFilter.AUDIO,false,false,true));
        ok(LibraryFilter.compatible(true,null,0));ok(LibraryFilter.compatible(true,true,29));
        ok(!LibraryFilter.compatible(false,true,1));ok(!LibraryFilter.compatible(true,true,30));
        System.out.println("Library filters and pack limits OK");
    }
}
