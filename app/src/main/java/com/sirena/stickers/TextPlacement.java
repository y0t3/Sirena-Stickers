package com.sirena.stickers;

/** Normalized center and scale for both the live canvas and the exported frames. */
final class TextPlacement {
    static final float SIZE=512,MIN_ZOOM=.25f,MAX_ZOOM=4f;
    record Box(float left,float top,float right,float bottom){
        float width(){return right-left;} float height(){return bottom-top;}
        float x(){return (left+right)/2;} float y(){return (top+bottom)/2;}
    }
    static float clamp(float v,float a,float b){return Math.max(a,Math.min(b,v));}
    static float zoom(float v){return Float.isFinite(v)?clamp(v,MIN_ZOOM,MAX_ZOOM):1;}
    static float margin(int effect){return effect>=10?48:effect==2||effect==4||effect==5?38:12;}
    static float fit(float w,float h,int effect){float limit=SIZE-2*margin(effect);return Math.min(limit/w,limit/h);}
    static Box place(float w,float h,int position,int effect,float cx,float cy,float magnification){
        w=Math.max(1,w);h=Math.max(1,h);
        float m=margin(effect),scale=Math.min(fit(w,h,effect),Math.min(1,fit(w,h,effect))*zoom(magnification));
        float hw=w*scale/2,hh=h*scale/2;
        float x=Float.isFinite(cx)?cx*SIZE:SIZE/2;
        float y=Float.isFinite(cy)?cy*SIZE:position==0?m+hh:position==2?SIZE-m-hh:SIZE/2;
        x=clamp(x,m+hw,SIZE-m-hw);y=clamp(y,m+hh,SIZE-m-hh);
        return new Box(x-hw,y-hh,x+hw,y+hh);
    }
    /** Clamp zoom to the actual maximum size; reversing a pinch responds immediately. */
    static float maximumZoom(float w,float h,int effect){
        float f=fit(Math.max(1,w),Math.max(1,h),effect);return Math.min(MAX_ZOOM,Math.max(1,f));
    }
}
