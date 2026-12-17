package com.sirena.stickers;
public class MotionCatalogTest {
    static void ok(boolean v){if(!v)throw new AssertionError("Motion IDs/timing");}
    public static void main(String[] args){
        ok(MotionCatalog.choices(0,"").length==8);
        ok(MotionCatalog.selectedId(0,0)==0);
        for(int i=1;i<MotionCatalog.NAMES.length;i++){
            int id=MotionCatalog.selectedId(i,0);ok(id>=10&&MotionCatalog.selectedIndex(id)==i);
        }
        for(int legacy=1;legacy<=6;legacy++){
            ok(MotionCatalog.choices(legacy,"Antiguo").length==9);
            ok(MotionCatalog.selectedId(MotionCatalog.selectedIndex(legacy),legacy)==legacy);
        }
        for(int duration=1000;duration<=9800;duration+=100){
            int count=MotionCatalog.frames(duration),sum=0;ok(count<=60&&count>=2);
            for(int i=0;i<count;i++){int len=MotionCatalog.edge(duration,count,i+1)-MotionCatalog.edge(duration,count,i);ok(len>=8);sum+=len;}
            ok(sum==duration);
        }
        System.out.println("Motion catalog, legacy drafts and duration OK");
    }
}
