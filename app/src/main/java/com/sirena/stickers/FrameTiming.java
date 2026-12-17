package com.sirena.stickers;

/** Keep a rendered timeline's exact total time, avoiding tiny or uneven frame intervals. */
final class FrameTiming {
    static final int MIN=8,PREFERRED=20;
    private FrameTiming(){}
    static int[] balanced(int duration,int maximum,int targetStep){
        if(duration<=0||maximum<1||targetStep<1)throw new IllegalArgumentException("Duración inválida");
        int count=Math.min(maximum,Math.max(1,(int)(((long)duration+targetStep-1)/targetStep)));
        int[] result=new int[count];
        for(int i=0;i<count;i++)result[i]=(int)((long)duration*(i+1)/count-(long)duration*i/count);
        return result;
    }
    static int[] preserve(int[] requested){
        if(requested.length==0)return new int[0];
        long total=0;for(int ms:requested){if(ms<0)throw new IllegalArgumentException("Tiempo negativo");total+=ms;}
        if(total>Integer.MAX_VALUE||total<(long)requested.length*MIN)throw new IllegalArgumentException("Demasiados fotogramas para la duración elegida");
        // Prefer at least 20 ms when the total permits it; never add time or remove a frame.
        long minimum=Math.min(PREFERRED,total/requested.length);
        int[] out=new int[requested.length];long desired=0,previous=0;
        for(int i=0;i<out.length;i++){
            desired+=requested[i];
            long earliest=previous+minimum,latest=total-(out.length-i-1L)*minimum;
            long edge=i==out.length-1?total:Math.max(earliest,Math.min(latest,desired));
            out[i]=(int)(edge-previous);previous=edge;
        }
        return out;
    }
    static int[] scaled(int[] source,float speed){
        if(!Float.isFinite(speed)||speed<=0)throw new IllegalArgumentException("Velocidad inválida");
        int[] desired=new int[source.length];int elapsed=0,previous=0;
        for(int i=0;i<source.length;i++){
            if(source[i]<0)throw new IllegalArgumentException("Tiempo negativo");
            elapsed=Math.addExact(elapsed,source[i]);int edge=ClipTiming.outputMs(elapsed,speed);
            desired[i]=edge-previous;previous=edge;
        }
        return preserve(desired);
    }
    static int previewSide(int count,long available){
        long budget=Math.max(8L*1024*1024,Math.min(96L*1024*1024,available-20L*1024*1024));
        for(int side:new int[]{512,384,256,192,128})if((long)Math.max(1,count)*side*side*4<=budget)return side;
        return 128;
    }
}
