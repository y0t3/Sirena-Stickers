package com.sirena.stickers;
public final class LayerTimingTest{
    static void ok(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        ok(LayerTiming.duration(100,false,2300)==2300);
        ok(LayerTiming.duration(2200,true,9000)==2200);
        ok(LayerTiming.duration(100,false,15000)==10000);
        ok(LayerTiming.duration(100,false,0)==100);
        ok(LayerTiming.loop(2300,1000)==300);
        ok(LayerTiming.loop(1,0)==0);
        for(int ms:new int[]{8,100,999,2000,10000}){
            int count=LayerTiming.parts(ms,10000,true),sum=0;for(int i=0;i<count;i++){int a=LayerTiming.edge(ms,i,count),b=LayerTiming.edge(ms,i+1,count);ok(b-a>=8);sum+=b-a;}ok(sum==ms);
        }
        ok(LayerTiming.parts(10000,10000,false)==1);
        System.out.println("Layer timing OK");
    }
}
