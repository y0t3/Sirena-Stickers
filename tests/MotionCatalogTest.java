package com.sirena.stickers;
public class MotionCatalogTest {
    static void ok(boolean v){if(!v)throw new AssertionError("Motion IDs/timing");}
    public static void main(String[] args){
        ok(MotionCatalog.choices(0,"").length==9);
        ok(MotionCatalog.selectedId(0,0)==0);
        for(int i=1;i<MotionCatalog.NAMES.length;i++){
            int id=MotionCatalog.selectedId(i,0);ok(id>=10&&MotionCatalog.selectedIndex(id)==i);
        }
        for(int legacy=1;legacy<=6;legacy++){
            ok(MotionCatalog.choices(legacy,"Antiguo").length==10);
            ok(MotionCatalog.selectedId(MotionCatalog.selectedIndex(legacy),legacy)==legacy);
        }
        for(int duration=1000;duration<=9800;duration+=100){
            int count=MotionCatalog.frames(duration),sum=0;ok(count<=60&&count>=2);
            for(int i=0;i<count;i++){int len=MotionCatalog.edge(duration,count,i+1)-MotionCatalog.edge(duration,count,i);ok(len>=8);sum+=len;}
            ok(sum==duration);
        }
        var anticipation=MotionCatalog.scream(0,0,2000);var hit=MotionCatalog.scream(1,80,2000);var next=MotionCatalog.scream(2,160,2000);
        ok(hit.scale()>anticipation.scale()*1.6f&&Math.abs(hit.dx())>10&&hit.dx()*next.dx()<0);
        ok(MotionCatalog.index(MotionCatalog.SCREAM)==MotionCatalog.NAMES.length-1);
        System.out.println("Motion catalog, legacy drafts and duration OK");
    }
}
