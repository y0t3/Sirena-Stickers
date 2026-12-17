package com.sirena.stickers;
public class TextPlacementTest{
    static void ok(boolean b){if(!b)throw new AssertionError("Text canvas placement");}
    static void near(float x,float y){ok(Math.abs(x-y)<.01f);}
    public static void main(String[] args){
        var middle=TextPlacement.place(250,90,1,0,Float.NaN,Float.NaN,1);
        near(middle.x(),256);near(middle.y(),256);near(middle.width(),250);
        near(TextPlacement.place(250,90,0,0,Float.NaN,Float.NaN,1).top(),12);
        near(TextPlacement.place(250,90,2,0,Float.NaN,Float.NaN,1).bottom(),500);
        var drag=TextPlacement.place(90,40,1,0,.23f,.77f,1.5f);
        near(drag.x(),512*.23f);near(drag.y(),512*.77f);near(drag.width(),135);
        var bigger=TextPlacement.place(70,40,1,0,.5f,.5f,2);near(bigger.width(),140);
        near(TextPlacement.maximumZoom(400,100,0),488f/400);
        for(int effect:new int[]{0,1,2,4,5,10,17})
            for(int w:new int[]{1,70,250,512})
                for(int h:new int[]{1,40,330,512})
                    for(float z:new float[]{.25f,1,2,4,Float.NaN})
                        for(float x:new float[]{-1,0,.5f,1,2,Float.NaN}){
                            var b=TextPlacement.place(w,h,0,effect,x,x,z);
                            float m=TextPlacement.margin(effect);
                            ok(b.left()>=m-.001f&&b.top()>=m-.001f&&b.right()<=512-m+.001f&&b.bottom()<=512-m+.001f);
                            ok(b.width()>0&&b.height()>0);
                            ok(Math.abs(b.width()/w-b.height()/h)<.0001f);
                        }
        System.out.println("Text canvas: drag, pinch, presets, bounds and animation margins OK");
    }
}
