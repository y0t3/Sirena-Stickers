package com.sirena.stickers;
public class RectangleGeometryTest {
    static void eq(float a,float b){if(Math.abs(a-b)>.00001f)throw new AssertionError(a+" != "+b);}
    static void box(RectangleGeometry.Box b,float l,float t,float r,float z){eq(b.left(),l);eq(b.top(),t);eq(b.right(),r);eq(b.bottom(),z);}
    public static void main(String[] args){
        var b=new RectangleGeometry.Box(.2f,.6f,.8f,.8f);
        eq(RectangleGeometry.hit(b,.5f,.7f,.08f),RectangleGeometry.MOVE);
        eq(RectangleGeometry.hit(b,.2f,.6f,.08f),RectangleGeometry.TOP_LEFT);
        eq(RectangleGeometry.hit(b,.8f,.8f,.08f),RectangleGeometry.BOTTOM_RIGHT);
        eq(RectangleGeometry.hit(b,.1f,.1f,.08f),RectangleGeometry.NONE);
        box(RectangleGeometry.drag(b,RectangleGeometry.MOVE,.4f,-1),.4f,0,1,.2f);
        box(RectangleGeometry.drag(b,RectangleGeometry.MOVE,-1,1),0,.8f,.6f,1);
        box(RectangleGeometry.drag(b,RectangleGeometry.TOP_LEFT,-1,-1),0,0,.8f,.8f);
        box(RectangleGeometry.drag(b,RectangleGeometry.BOTTOM_RIGHT,1,1),.2f,.6f,1,1);
        box(RectangleGeometry.drag(b,RectangleGeometry.TOP_LEFT,1,1),.775f,.775f,.8f,.8f);
        box(RectangleGeometry.drag(b,RectangleGeometry.TOP_RIGHT,-1,-1),.2f,0,.225f,.8f);
        box(RectangleGeometry.drag(b,RectangleGeometry.BOTTOM_LEFT,-1,1),0,.6f,.8f,1);
        var tiny=new RectangleGeometry.Box(.2f,.6f,.225f,.625f);
        eq(RectangleGeometry.hit(tiny,.2125f,.6125f,.08f),RectangleGeometry.MOVE);
        System.out.println("RectangleGeometry: move, resize and bounds tests OK");
    }
}
