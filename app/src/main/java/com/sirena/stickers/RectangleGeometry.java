package com.sirena.stickers;

// Coordinates are normalized to the final sticker canvas, regardless of source aspect ratio.
final class RectangleGeometry {
    static final int NONE=-1, MOVE=0, TOP_LEFT=1, TOP_RIGHT=2, BOTTOM_LEFT=3, BOTTOM_RIGHT=4;
    static final float MIN=.025f;
    record Box(float left,float top,float right,float bottom){}
    private static float clamp(float v,float lo,float hi){return Math.max(lo,Math.min(hi,v));}
    static int hit(Box b,float x,float y,float radius){
        float rx=Math.min(radius,(b.right()-b.left())/3),ry=Math.min(radius,(b.bottom()-b.top())/3);
        boolean inside=x>=b.left()&&x<=b.right()&&y>=b.top()&&y<=b.bottom();
        if(inside&&x>b.left()+rx&&x<b.right()-rx&&y>b.top()+ry&&y<b.bottom()-ry)return MOVE;
        float best=Float.MAX_VALUE;int selected=NONE;
        float[] xs={b.left(),b.right(),b.left(),b.right()},ys={b.top(),b.top(),b.bottom(),b.bottom()};
        for(int i=0;i<4;i++){
            float dx=x-xs[i],dy=y-ys[i],d=dx*dx+dy*dy;
            if(Math.abs(dx)<=(inside?rx:radius)&&Math.abs(dy)<=(inside?ry:radius)&&d<best){best=d;selected=i+1;}
        }
        return selected!=NONE?selected:inside?MOVE:NONE;
    }
    static Box drag(Box b,int handle,float dx,float dy){
        float l=b.left(),t=b.top(),r=b.right(),z=b.bottom();
        if(handle==MOVE){
            dx=clamp(dx,-l,1-r);dy=clamp(dy,-t,1-z);
            return new Box(l+dx,t+dy,r+dx,z+dy);
        }
        if(handle==TOP_LEFT||handle==BOTTOM_LEFT)l=clamp(l+dx,0,r-MIN);
        if(handle==TOP_RIGHT||handle==BOTTOM_RIGHT)r=clamp(r+dx,l+MIN,1);
        if(handle==TOP_LEFT||handle==TOP_RIGHT)t=clamp(t+dy,0,z-MIN);
        if(handle==BOTTOM_LEFT||handle==BOTTOM_RIGHT)z=clamp(z+dy,t+MIN,1);
        return new Box(l,t,r,z);
    }
}
