package com.sirena.stickers;

import android.graphics.*;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import java.util.List;

/** Preview the composed frames without compressing or changing their timing. */
final class FramePreview extends Drawable implements Animatable {
    private final List<Workshop.Frame> frames;
    private final int[] ends;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Runnable tick=()->invalidateSelf();
    private long began;
    private boolean running;
    FramePreview(List<Workshop.Frame> frames){
        this.frames=frames;ends=new int[frames.size()];
        int elapsed=0;for(int i=0;i<ends.length;i++){elapsed+=Math.max(8,frames.get(i).ms());ends[i]=elapsed;}
    }
    int displayDetail(){return frames.isEmpty()?Workshop.SIZE:Math.max(frames.get(0).image().getWidth(),frames.get(0).image().getHeight());}
    @Override public int getIntrinsicWidth(){return Workshop.SIZE;}
    @Override public int getIntrinsicHeight(){return Workshop.SIZE;}
    @Override public void draw(Canvas canvas){
        if(ends.length==0)return;
        int i=0;
        if(running&&ends.length>1){
            int at=(int)((SystemClock.uptimeMillis()-began)%ends[ends.length-1]);
            while(i<ends.length-1&&at>=ends[i])i++;
            unscheduleSelf(tick);
            if(isVisible())scheduleSelf(tick,SystemClock.uptimeMillis()+Math.max(8,ends[i]-at));
        }
        Bitmap b=frames.get(i).image();
        if(!b.isRecycled())canvas.drawBitmap(b,null,getBounds(),paint);
    }
    @Override public void start(){running=frames.size()>1;began=SystemClock.uptimeMillis();invalidateSelf();}
    @Override public void stop(){running=false;unscheduleSelf(tick);}
    @Override public boolean isRunning(){return running;}
    @Override public boolean setVisible(boolean visible,boolean restart){
        boolean changed=super.setVisible(visible,restart);
        if(!visible)unscheduleSelf(tick);
        else if(running){if(restart)began=SystemClock.uptimeMillis();invalidateSelf();}
        return changed;
    }
    @Override public void setAlpha(int alpha){paint.setAlpha(alpha);invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
