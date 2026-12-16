package com.sirena.stickers;
import java.io.*;
import java.util.concurrent.atomic.AtomicBoolean;
public class ImportStorageTest {
    public static void main(String[] args)throws Exception {
        File dir=new File(args[0]);dir.mkdirs();File dest=new File(dir,"test.bin");
        final long size=52L*1024*1024;
        InputStream in=new InputStream(){long left=size;public int read(){if(left<=0)return -1;left--;return 0;}public int read(byte[] b,int off,int len){if(left<=0)return -1;int n=(int)Math.min(left,len);left-=n;return n;}};
        try{ImportStorage.transfer(in,dest,size,new AtomicBoolean(false),s->{},"Prueba");if(dest.length()!=size)throw new AssertionError("size");
            try{ImportStorage.transfer(new ByteArrayInputStream(new byte[1]),dest,2,new AtomicBoolean(false),s->{},"Prueba");throw new AssertionError("incomplete accepted");}catch(IOException expected){}
            try{ImportStorage.transfer(new ByteArrayInputStream(new byte[1]),dest,1,new AtomicBoolean(true),s->{},"Prueba");throw new AssertionError("cancel accepted");}catch(IOException expected){}
        }finally{dest.delete();}
        System.out.println("ImportStorage: >50 MB, incomplete and cancel tests OK");
    }
}
