package com.sirena.stickers;
public final class KeyframeMotionTest{
    static void ok(boolean v){if(!v)throw new AssertionError("Keyframe interpolation");}
    static boolean near(float x,float y){return Math.abs(x-y)<.001f;}
    public static void main(String[] args){
        KeyframeMotion.Pose a=new KeyframeMotion.Pose(.2f,.3f,.5f,-90,0);
        KeyframeMotion.Pose b=new KeyframeMotion.Pose(.8f,.7f,1.5f,90,100);
        KeyframeMotion.Path p=KeyframeMotion.start(3000,a).put(2000,b);
        ok(p.keys().size()==2&&p.at(0).equals(a)&&p.at(2999).equals(b));
        var m=p.at(1000);ok(near(m.x(),.5f)&&near(m.y(),.5f)&&near(m.scale(),1)&&near(m.rotation(),0)&&near(m.opacity(),50));
        ok(p.at(500).x()<.35f&&p.anyVisible());
        var replaced=p.put(2000,a);ok(replaced.keys().size()==2&&replaced.at(2000).equals(a)&&!replaced.anyVisible());
        ok(p.at(2000).equals(b)); // original immutable
        var resized=p.resize(6000);ok(Math.abs(resized.keys().get(1).ms()-4000)<=1);
        ok(resized.remove(resized.keys().get(1).ms()).keys().size()==1);
        var many=p;for(int i=1;i<=40;i++)many=many.put(i*10,a);ok(many.keys().size()==KeyframeMotion.MAX_KEYS);
        System.out.println("Keyframe interpolation, opacity, resize and snapshots OK");
    }
}
