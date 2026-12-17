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
        float scale=0;
        for(int t=0;t<MotionCatalog.SCREAM_GROW;t+=40){
            var m=MotionCatalog.scream(t/40,t,2000);
            ok(m.scale()>scale&&m.scale()<1&&m.dx()==0&&m.dy()==0&&m.rotation()==0);scale=m.scale();
        }
        var hit=MotionCatalog.scream(6,240,2000);var next=MotionCatalog.scream(7,280,2000);
        ok(Math.abs(hit.scale()-1)<.05f&&Math.abs(hit.dx())>=18&&hit.dx()*next.dx()<0);
        ok(Math.abs(MotionCatalog.scream(15,600,2000).dx())<Math.abs(hit.dx())/2);
        for(int duration=1000;duration<=9800;duration+=100){
            int[] ticks=MotionCatalog.screamEdges(duration);ok(ticks.length==18&&ticks[0]==0&&ticks[ticks.length-1]==duration);
            for(int i=0;i<ticks.length-2;i++){
                ok(ticks[i+1]-ticks[i]==40);
                ok(MotionCatalog.scream(i,ticks[i],duration).equals(MotionCatalog.scream(i,ticks[i],9800)));
            }
            int settle=ticks[ticks.length-2];ok(settle==640);
            var hold=MotionCatalog.scream(ticks.length-2,settle,duration);ok(hold.scale()==1&&hold.dx()==0&&hold.dy()==0&&hold.rotation()==0);
            ok(hold.equals(MotionCatalog.scream(100,duration-1,duration)));
        }
        ok(MotionCatalog.index(MotionCatalog.SCREAM)==MotionCatalog.NAMES.length-1);
        System.out.println("Motion catalog, legacy drafts, duration and fixed 640ms shout OK");
    }
}
