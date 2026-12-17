package com.sirena.stickers;
import java.util.*;

/** Recognition times are relative to the decoded source range; cues live on the output timeline. */
final class CaptionTiming {
    record Word(int start,int end,String text){}
    record Cue(int start,int end,String text){}
    static List<Cue> group(List<Word> source,float speed,int delay,int limit){
        if(!(speed>0)||!Float.isFinite(speed)||delay<0||limit<=delay)return Collections.emptyList();
        ArrayList<Word> words=new ArrayList<>();
        for(Word w:source){
            if(w==null||w.text()==null||w.start()<0||w.end()<=w.start())continue;
            String text=w.text().trim();if(text.isEmpty()||text.equals("[unk]")||text.length()>100)continue;
            int start=delay+Math.round(w.start()/speed),end=Math.min(limit,delay+Math.round(w.end()/speed));
            if(start<limit&&end>start)words.add(new Word(start,end,text));
        }
        words.sort(Comparator.comparingInt(Word::start));
        ArrayList<Cue> cues=new ArrayList<>();StringBuilder line=new StringBuilder();
        int start=0,end=0,count=0;
        for(Word w:words){
            if(count>0&&(w.start()-end>360||w.end()-start>1600||count>=5||line.length()+1+w.text().length()>34)&&cues.size()<19){
                cues.add(new Cue(start,Math.max(end,start+100),line.toString()));line.setLength(0);count=0;
            }
            if(count==0){start=w.start();end=w.end();}else{line.append(' ');end=Math.max(end,w.end());}
            if(line.length()+w.text().length()<=140)line.append(w.text());count++;
        }
        if(count>0)cues.add(new Cue(start,Math.max(end,start+100),line.toString()));
        ArrayList<Cue> result=new ArrayList<>();
        for(int i=0;i<cues.size();i++){
            Cue c=cues.get(i);int a=c.start(),next=i+1<cues.size()?cues.get(i+1).start():limit;
            int b=Math.min(next,Math.min(limit,c.end()+100));
            if(b-a<100){int prev=result.isEmpty()?delay:result.get(result.size()-1).end();a=Math.max(prev,b-100);}
            if(b-a<100||c.text().trim().isEmpty())continue;
            String text=c.text().trim();text=Character.toUpperCase(text.charAt(0))+text.substring(1);
            result.add(new Cue(a,b,text));
        }
        return result;
    }
    static short[] downsample48to16(short[] input){
        short[] out=new short[input.length/3];for(int i=0;i<out.length;i++){int j=i*3;out[i]=(short)((input[j]+input[j+1]+input[j+2])/3);}return out;
    }
}
