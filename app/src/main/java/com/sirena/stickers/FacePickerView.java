package com.sirena.stickers;

import android.app.AlertDialog;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;
import android.widget.*;
import java.util.List;
import java.util.function.IntConsumer;

/** Choose an actual face in the reference frame, including videos with multiple people. */
final class FacePickerView extends View {
    final EditorActivity a;final FaceTracking.Analysis analysis;final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    final RectF area=new RectF();int selected=0;IntConsumer changed;
    FacePickerView(EditorActivity a,FaceTracking.Analysis analysis){
        super(a);this.a=a;this.analysis=analysis;
        float largest=0;for(int i=0;i<analysis.faces().size();i++){FaceTrackMath.Face f=analysis.faces().get(i);if(f.w()*f.h()>largest){largest=f.w()*f.h();selected=i;}}
        setContentDescription("Elegí el rostro en el fotograma");setFocusable(true);
    }
    RectF rect(FaceTrackMath.Face f){return new RectF(area.left+(f.x()-f.w()/2)*area.width(),area.top+(f.y()-f.h()/2)*area.height(),area.left+(f.x()+f.w()/2)*area.width(),area.top+(f.y()+f.h()/2)*area.height());}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);Bitmap b=analysis.thumbnail();if(b==null||b.isRecycled())return;
        float q=Math.min(getWidth()/(float)b.getWidth(),getHeight()/(float)b.getHeight()),w=b.getWidth()*q,h=b.getHeight()*q;
        area.set((getWidth()-w)/2,(getHeight()-h)/2,(getWidth()+w)/2,(getHeight()+h)/2);
        paint.setStyle(Paint.Style.FILL);paint.setColor(0xff1b1724);c.drawRect(0,0,getWidth(),getHeight(),paint);c.drawBitmap(b,null,area,paint);
        for(int i=0;i<analysis.faces().size();i++){
            RectF r=rect(analysis.faces().get(i));int color=i==selected?Brand.CYAN:Brand.PINK;
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(a.dp(i==selected?3:2));paint.setColor(color);c.drawRoundRect(r,a.dp(5),a.dp(5),paint);
            paint.setStyle(Paint.Style.FILL);paint.setColor(color);float x=Math.max(area.left,Math.min(area.right-a.dp(30),r.left)),y=Math.max(area.top,r.top-a.dp(24));c.drawRoundRect(x,y,x+a.dp(30),y+a.dp(24),a.dp(5),a.dp(5),paint);
            paint.setTypeface(Typeface.DEFAULT_BOLD);paint.setTextSize(a.dp(15));paint.setTextAlign(Paint.Align.CENTER);paint.setColor(Brand.INK);c.drawText(""+(i+1),x+a.dp(15),y+a.dp(17),paint);
        }
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(e.getActionMasked()==MotionEvent.ACTION_DOWN)return true;
        if(e.getActionMasked()==MotionEvent.ACTION_UP){
            int best=-1;float dist=Float.MAX_VALUE;
            for(int i=0;i<analysis.faces().size();i++){RectF r=rect(analysis.faces().get(i));r.inset(-a.dp(8),-a.dp(8));float d=(float)Math.hypot(e.getX()-r.centerX(),e.getY()-r.centerY());if(r.contains(e.getX(),e.getY())&&d<dist){dist=d;best=i;}}
            if(best>=0){selected=best;invalidate();if(changed!=null)changed.accept(best);}performClick();return true;
        }return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
    static void show(EditorActivity a,FaceTracking.Analysis analysis,IntConsumer choice){
        LinearLayout box=new LinearLayout(a);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(a.dp(12),0,a.dp(12),a.dp(4));
        box.addView(a.label("Tocá la cara a la que querés vincular la capa.",14,Brand.WHITE));
        FacePickerView image=new FacePickerView(a,analysis);box.addView(image,new LinearLayout.LayoutParams(-1,a.dp(Math.max(170,Math.min(290,a.getResources().getConfiguration().screenHeightDp-300)))));
        String[] names=new String[analysis.faces().size()];for(int i=0;i<names.length;i++)names[i]="Rostro "+(i+1);
        Spinner picker=Brand.spinner(a,names,null,null);picker.setSelection(image.selected);box.addView(picker,new LinearLayout.LayoutParams(-1,a.dp(48)));
        image.changed=picker::setSelection;picker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> parent,View v,int i,long id){image.selected=i;image.invalidate();}public void onNothingSelected(AdapterView<?> p){}});
        box.addView(a.label("Referencia: "+a.precise(analysis.anchorMs())+" s del original",12,Brand.MUTED));
        new BrandDialog(a).setTitle("¿Qué cara seguimos?").setView(box).setNegativeButton("Cancelar",null).setPositiveButton("Vincular",(d,w)->choice.accept(image.selected)).show();
    }
}
