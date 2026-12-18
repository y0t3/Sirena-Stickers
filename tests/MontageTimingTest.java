package com.sirena.stickers;
import java.util.Arrays;
public final class MontageTimingTest{
    static void check(boolean v){if(!v)throw new AssertionError();}
    public static void main(String[] args){
        int[] splits={250,2750,7000};int[] budget=MontageTiming.budgets(splits,120);
        check(MontageTiming.total(splits)==10000);check(Arrays.stream(budget).sum()<=120);check(budget[0]>=2&&budget[1]>budget[0]&&budget[2]>budget[1]);
        check(Arrays.stream(MontageTiming.budgets(new int[]{200,200},120)).sum()<=10);
        check(Arrays.stream(MontageTiming.budgets(new int[]{2000,2000,2000,2000,2000},30)).sum()==30);
        try{MontageTiming.budgets(new int[]{5000,5001},120);throw new AssertionError();}catch(IllegalArgumentException expected){}
        try{MontageTiming.budgets(new int[]{1000},120);throw new AssertionError();}catch(IllegalArgumentException expected){}
        short[] pcm=new short[1000],a=new short[600],c=new short[150];Arrays.fill(a,(short)7);Arrays.fill(c,(short)9);
        MontageTiming.place(pcm,0,300,a,1000);MontageTiming.place(pcm,300,400,null,1000);MontageTiming.place(pcm,700,300,c,1000);
        check(pcm[299]==7&&pcm[300]==0&&pcm[699]==0&&pcm[700]==9&&pcm[849]==9&&pcm[850]==0&&pcm[999]==0);
        System.out.println("Montaje: duración, asignación de cuadros y audio por intervalo OK.");
    }
}
