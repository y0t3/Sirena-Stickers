package com.sirena.stickers;

import java.io.IOException;
import java.util.ArrayList;

/** Pure RIFF timing reader for checking exported animation against its source schedule. */
final class WebpTiming {
    static boolean tag(byte[] b,int at,String s){
        if(at<0||at+4>b.length)return false;
        for(int i=0;i<4;i++)if(b[at+i]!=(byte)s.charAt(i))return false;
        return true;
    }
    static long little(byte[] b,int at,int n){
        long v=0;for(int i=0;i<n;i++)v|=(long)(b[at+i]&255)<<(8*i);return v;
    }
    static int[] durations(byte[] bytes)throws IOException{
        if(bytes.length<12||!tag(bytes,0,"RIFF")||!tag(bytes,8,"WEBP")||little(bytes,4,4)+8!=bytes.length)throw new IOException("WebP incompleto");
        ArrayList<Integer> out=new ArrayList<>();
        long total=0;
        for(int at=12;at<bytes.length;){
            if(at+8>bytes.length)throw new IOException("Cabecera WebP incompleta");
            long n=little(bytes,at+4,4),end=at+8L+n+(n&1);
            if(end>bytes.length)throw new IOException("Bloque WebP incompleto");
            if(tag(bytes,at,"ANMF")){
                if(n<16)throw new IOException("Fotograma incompleto");
                int duration=(int)little(bytes,at+20,3);
                if(duration<8||((total+=duration)>10000))throw new IOException("Duración WebP no válida");
                out.add(duration);
            }
            at=(int)end;
        }
        return out.stream().mapToInt(Integer::intValue).toArray();
    }
}
