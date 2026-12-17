package com.sirena.stickers;

import android.net.Uri;

/** One source-time intermediate per editor. Never mutate cached bitmaps. */
final class FrameCache implements AutoCloseable {
    record Key(Uri uri,int start,int duration,MotionCutout.Mode cut){}
    private final long limit=Math.min(48L*1024*1024,Runtime.getRuntime().maxMemory()/6);
    private Key key;
    private Workshop.Clip clip;
    private boolean closed;
    // Access from a single render worker; close can run on the UI thread.
    synchronized Workshop.Clip peek(Key wanted){return !closed&&wanted.equals(key)?clip:null;}
    synchronized Workshop.Clip get(Key wanted){
        if(closed)return null;
        if(wanted.equals(key))return clip;
        Workshop.release(clip);clip=null;key=null;
        return null;
    }
    synchronized boolean put(Key wanted,Workshop.Clip value){
        if(closed)return false;
        long bytes=0;for(Workshop.Frame f:value.frames())bytes+=f.image().getAllocationByteCount();
        if(bytes>limit)return false;
        if(clip!=value)Workshop.release(clip);
        key=wanted;clip=value;return true;
    }
    @Override public synchronized void close(){
        // An in-flight renderer may still be reading this clip. Let its references expire safely.
        closed=true;clip=null;key=null;
    }
}
