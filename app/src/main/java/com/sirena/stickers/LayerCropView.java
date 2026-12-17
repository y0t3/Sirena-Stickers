package com.sirena.stickers;

import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.function.Consumer;

/** Draw a new rectangular selection on the layer, then apply it to that local copy. */
final class LayerCropView extends View {
    final EditorActivity a;final Bitmap photo;final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    final RectF area=new RectF(),selection=new RectF(0,0,1,1);float sx,sy;boolean dragging;
    LayerCropView(EditorActivity a,Bitmap photo){super(a);this.a=a;this.photo=photo;setContentDescription("Arrastrá para marcar el recorte de la capa");}
    @Override protected void onDraw(Canvas c){
        float q=Math.min(getWidth()/(float)photo.getWidth(),getHeight()/(float)photo.getHeight()),w=photo.getWidth()*q,h=photo.getHeight()*q;
        area.set((getWidth()-w)/2,(getHeight()-h)/2,(getWidth()+w)/2,(getHeight()+h)/2);
        paint.setColor(Brand.INK);paint.setStyle(Paint.Style.FILL);c.drawRect(0,0,getWidth(),getHeight(),paint);c.drawBitmap(photo,null,area,paint);
        RectF r=new RectF(area.left+selection.left*w,area.top+selection.top*h,area.left+selection.right*w,area.top+selection.bottom*h);
        paint.setColor(0x99000000);c.drawRect(area.left,area.top,area.right,r.top,paint);c.drawRect(area.left,r.bottom,area.right,area.bottom,paint);c.drawRect(area.left,r.top,r.left,r.bottom,paint);c.drawRect(r.right,r.top,area.right,r.bottom,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(a.dp(2));paint.setColor(Brand.CYAN);c.drawRect(r,paint);paint.setStyle(Paint.Style.FILL);
    }
    float nx(float x){return FaceTrackMath.clamp((x-area.left)/Math.max(1,area.width()),0,1);}
    float ny(float y){return FaceTrackMath.clamp((y-area.top)/Math.max(1,area.height()),0,1);}
    @Override public boolean onTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:if(!area.contains(e.getX(),e.getY()))return false;sx=nx(e.getX());sy=ny(e.getY());dragging=true;getParent().requestDisallowInterceptTouchEvent(true);return true;
            case MotionEvent.ACTION_MOVE:if(dragging){float x=nx(e.getX()),y=ny(e.getY());selection.set(Math.min(sx,x),Math.min(sy,y),Math.max(sx,x),Math.max(sy,y));invalidate();}return true;
            case MotionEvent.ACTION_UP:dragging=false;getParent().requestDisallowInterceptTouchEvent(false);performClick();return true;
            case MotionEvent.ACTION_CANCEL:dragging=false;getParent().requestDisallowInterceptTouchEvent(false);return true;
            default:return true;
        }
    }
    @Override public boolean performClick(){super.performClick();return true;}
    Rect pixels(){int w=photo.getWidth(),h=photo.getHeight();return new Rect(Math.round(selection.left*w),Math.round(selection.top*h),Math.round(selection.right*w),Math.round(selection.bottom*h));}
    static void show(EditorActivity a,Bitmap photo,Consumer<Rect> apply){
        LinearLayout box=new LinearLayout(a);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(a.dp(12),0,a.dp(12),a.dp(6));box.addView(a.label("Dibujá un rectángulo alrededor de la cabeza o la parte que querés conservar.",14,Brand.WHITE));
        LayerCropView view=new LayerCropView(a,photo);box.addView(view,new LinearLayout.LayoutParams(-1,a.dp(Math.max(180,Math.min(320,a.getResources().getConfiguration().screenHeightDp-300)))));
        android.app.AlertDialog dialog=new BrandDialog(a).setTitle("Recortar capa").setView(box).setNegativeButton("Cancelar",null).setPositiveButton("Aplicar",null).show();
        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener(v->{Rect r=view.pixels();if(r.width()<8||r.height()<8){Toast.makeText(a,"Marcá un área un poco más grande.",Toast.LENGTH_SHORT).show();return;}dialog.dismiss();apply.accept(r);});
    }
}
