package com.sirena.stickers;

/** Local, duration-preserving effects on mono PCM. No voice cloning or external service. */
final class VoiceEffect {
    static final String[] NAMES={"Original","Gigante","Helio","Ardilla","Robot","Megáfono","Fantasma","Monstruo"};
    static final String[] DETAILS={"Sin modificación","Voz profunda y pesada","Voz aguda y ligera","Aguda y exagerada","Voz metálica y modulada","Radio con saturación","Eco y voz etérea","Grave con vibración"};
    record Settings(int kind,int strength){
        Settings{kind=Math.max(0,Math.min(NAMES.length-1,kind));strength=Math.max(0,Math.min(100,strength));}
    }
    static final Settings ORIGINAL=new Settings(0,100);
    static short clamp(double n){return (short)Math.max(-32768,Math.min(32767,Math.round(n)));}
    static double sample(short[] a,double at){
        if(at<0||at>=a.length)return 0;
        int i=(int)at;return a[i]+(a[Math.min(i+1,a.length-1)]-a[i])*(at-i);
    }
    // Overlapping centered grains, with local waveform matching at joins to reduce flutter.
    static float[] pitch(short[] input,double ratio,int rate){
        int hop=Math.max(32,rate/50),search=Math.max(1,rate/125),step=Math.max(1,rate/8000);
        float[] out=new float[input.length],weights=new float[input.length];
        for(int center=0;center<input.length+hop;center+=hop){
            int offset=0;
            if(center>=hop&&center<input.length){
                double best=-Double.MAX_VALUE;
                for(int d=-search;d<=search;d+=step*2){
                    double dot=0,aa=0,bb=0;
                    for(int j=Math.max(0,center-hop);j<Math.min(input.length,center);j+=step*4){
                        if(weights[j]<.1f)continue;
                        double a=out[j]/weights[j],b=sample(input,center+d+(j-center)*ratio);
                        dot+=a*b;aa+=a*a;bb+=b*b;
                    }
                    double score=dot/Math.sqrt(aa*bb+1)-.015*Math.abs(d)/(double)search;
                    if(score>best){best=score;offset=d;}
                }
            }
            for(int j=Math.max(0,center-hop);j<Math.min(input.length,center+hop);j++){
                double t=(j-center)/(double)hop;
                float gain=(float)(.5+.5*Math.cos(Math.PI*t));
                out[j]+=(float)sample(input,center+offset+(j-center)*ratio)*gain;weights[j]+=gain;
            }
        }
        for(int j=0;j<out.length;j++)out[j]/=Math.max(.001f,weights[j]);return out;
    }
    static short[] apply(short[] input,Settings s,int rate){
        if(s.kind()==0||s.strength()==0||input.length==0)return input;
        double amount=s.strength()/100.0;
        double shift=switch(s.kind()){case 1->-7;case 2->5;case 3->10;case 6->-2;case 7->-9;default->0;};
        float[] p=shift==0?null:pitch(input,Math.pow(2,shift*amount/12),rate);
        short[] out=new short[input.length];double lp=0,slow=0;
        double lowAlpha=1-Math.exp(-2*Math.PI*3000/rate),highAlpha=1-Math.exp(-2*Math.PI*360/rate);
        for(int i=0;i<input.length;i++){
            double t=i/(double)rate,dry=input[i],v=p==null?dry:p[i],wet=v;
            switch(s.kind()){
                case 4: wet=v*(.22+.78*Math.cos(2*Math.PI*55*t));break;
                case 5: lp+=lowAlpha*(v-lp);slow+=highAlpha*(lp-slow);wet=Math.tanh((lp-slow)/6500)*20500;break;
                case 6: wet=.72*v+.35*sample(input,i-rate*.105)+.17*sample(input,i-rate*.22);break;
                case 7: wet=v*(.8+.2*Math.sin(2*Math.PI*37*t))+.20*sample(input,i-rate*.047);break;
                default:break;
            }
            out[i]=clamp(shift==0?dry+(wet-dry)*amount:v+(wet-v)*amount);
        }
        return out;
    }
}
