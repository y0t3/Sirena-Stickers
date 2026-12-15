package com.sirena.stickers;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

/** Rebuild the Ogg framing from actual Opus packet durations, not muxer timestamps. */
final class OggTimeline {
    static boolean tag(byte[] a,int at,String s){if(at<0||at+s.length()>a.length)return false;for(int i=0;i<s.length();i++)if(a[at+i]!=(byte)s.charAt(i))return false;return true;}
    static long le(byte[] a,int at,int n){long v=0;for(int i=0;i<n;i++)v|=(long)(a[at+i]&255)<<(8*i);return v;}
    static void put(byte[] a,int at,long v,int n){for(int i=0;i<n;i++)a[at+i]=(byte)(v>>>(8*i));}
    static int samples(byte[] packet)throws IOException{
        if(packet.length<1)throw new IOException("Paquete Opus vacío");
        int toc=packet[0]&255,config=toc>>>3,code=toc&3;
        int per=config>=16?120<<(config&3):config>=12?480<<(config&1):(config&3)==3?2880:480<<(config&3);
        int frames=code==0?1:code<3?2:packet.length>=2?packet[1]&63:0;
        int n=per*frames;if(n<=0||n>5760)throw new IOException("Duración de paquete Opus inválida");return n;
    }
    static byte[] repair(byte[] raw,int requestedMs)throws IOException{
        if(raw==null)return null;
        if(raw.length>256*1024)throw new IOException("Audio demasiado grande");
        ArrayList<byte[]> packets=new ArrayList<>();ByteArrayOutputStream packet=new ByteArrayOutputStream();
        int pos=0;long serial=-1,last=-1;
        while(pos<raw.length){
            if(pos+27>raw.length||!tag(raw,pos,"OggS")||raw[pos+4]!=0)throw new IOException("Página Ogg inválida");
            int n=raw[pos+26]&255,body=pos+27+n;if(body>raw.length)throw new IOException("Página Ogg incompleta");
            long id=le(raw,pos+14,4);if(serial<0)serial=id;else if(serial!=id)throw new IOException("Audio con varias pistas Ogg");
            if(((raw[pos+5]&1)!=0)!=(packet.size()>0))throw new IOException("Paquete Ogg incompleto");
            long granule=le(raw,pos+6,8);if(granule>=0)last=granule;
            for(int i=0;i<n;i++){int size=raw[pos+27+i]&255;if(body+size>raw.length)throw new IOException("Paquete Ogg truncado");packet.write(raw,body,size);body+=size;
                if(size<255){packets.add(packet.toByteArray());packet.reset();if(packets.size()>5000)throw new IOException("Demasiados paquetes Opus");}}
            pos=body;
        }
        if(packet.size()!=0||packets.size()<3)throw new IOException("Audio incompleto");
        byte[] head=packets.get(0);if(head.length!=19||!tag(head,0,"OpusHead")||!tag(packets.get(1),0,"OpusTags")||head[18]!=0||head[9]<1||head[9]>2)throw new IOException("Cabecera Opus no compatible");
        int pre=(int)le(head,10,2);long total=0;int[] lengths=new int[packets.size()];
        for(int i=2;i<packets.size();i++){lengths[i]=samples(packets.get(i));total+=lengths[i];}
        if(total<=pre)throw new IOException("Audio vacío");
        long previous=total-lengths[packets.size()-1];
        long wanted=requestedMs>0?pre+requestedMs*48L:last;
        long end=wanted>=previous&&wanted>pre&&wanted<=total?wanted:total;
        if(end-pre>480000L)throw new IOException("Audio supera 10 segundos");
        ByteArrayOutputStream out=new ByteArrayOutputStream();int sequence=0;long gp=0;
        page(out,head,2,0,serial,sequence++);
        // Replace arbitrary encoder tags with a minimal standards-compliant vendor tag.
        byte[] vendor="StickerLab".getBytes(StandardCharsets.UTF_8),tags=new byte[16+vendor.length];
        System.arraycopy("OpusTags".getBytes(StandardCharsets.US_ASCII),0,tags,0,8);put(tags,8,vendor.length,4);System.arraycopy(vendor,0,tags,12,vendor.length);
        page(out,tags,0,0,serial,sequence++);
        for(int i=2;i<packets.size();i++){gp+=lengths[i];boolean eos=i==packets.size()-1;page(out,packets.get(i),eos?4:0,eos?end:gp,serial,sequence++);}
        byte[] data=out.toByteArray();if(data.length>256*1024)throw new IOException("Audio supera 256 KB");return data;
    }
    static void page(ByteArrayOutputStream out,byte[] packet,int flags,long granule,long serial,int seq)throws IOException{
        int segments=packet.length/255+1;if(segments>255)throw new IOException("Paquete demasiado grande");
        byte[] page=new byte[27+segments+packet.length];System.arraycopy(new byte[]{79,103,103,83},0,page,0,4);page[5]=(byte)flags;
        put(page,6,granule,8);put(page,14,serial,4);put(page,18,seq,4);page[26]=(byte)segments;
        for(int i=0;i<segments-1;i++)page[27+i]=(byte)255;page[26+segments]=(byte)(packet.length%255);
        System.arraycopy(packet,0,page,27+segments,packet.length);
        int crc=0;for(byte value:page){crc^=(value&255)<<24;for(int i=0;i<8;i++)crc=(crc<<1)^((crc<0)?0x04c11db7:0);}
        put(page,22,crc&0xffffffffL,4);out.write(page);
    }
}
