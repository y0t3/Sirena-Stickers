package com.sirena.stickers;
public final class AudioTrimTest {
    static void ok(boolean v){if(!v)throw new AssertionError("Audio waveform trim");}
    public static void main(String[] args){
        AudioTrim.Range r=AudioTrim.normalize(2000,30000,100,9800,4000,15000);
        ok(r.start()==4000&&r.end()==13800);
        AudioTrim.Range moved=AudioTrim.move(r,29000,2000,30000);
        ok(moved.start()==20200&&moved.end()==30000&&moved.length()==r.length());
        AudioTrim.Range a=AudioTrim.resize(r,true,12000,2000,30000,100,9800);ok(a.start()==12000&&a.end()==r.end());
        AudioTrim.Range b=AudioTrim.resize(a,false,30000,2000,30000,100,9800);ok(b.start()==12000&&b.end()==21800);
        AudioTrim.Range c=AudioTrim.resize(b,false,12001,2000,30000,100,9800);ok(c.length()==100);
        ok(AudioTrim.centeredWindow(29000,30000,2000,30000,8000)==22000);
        ok(AudioTrim.normalize(0,75,100,9800,0,100).end()==75);
        System.out.println("Audio trim bounds, move and viewport OK");
    }
}
