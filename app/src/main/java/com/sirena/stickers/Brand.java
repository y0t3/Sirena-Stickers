package com.sirena.stickers;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.View;
import android.view.ViewGroup;
import android.view.Gravity;
import android.text.TextUtils;
import java.util.Locale;
import android.widget.*;
final class Brand {
    static final int BG=0xff171122,CARD=0xff281b3d,PINK=0xffff2d97,VIOLET=0xff6526ac,CYAN=0xff22e4ed,YELLOW=0xffffdf43,WHITE=0xfffff8fb,MUTED=0xffcfbfdc,INK=0xff201031;
    static final Typeface DISPLAY=Typeface.create("sans-serif-black",Typeface.BOLD_ITALIC),BODY=Typeface.create("sans-serif",Typeface.NORMAL),BOLD=Typeface.create("sans-serif-medium",Typeface.NORMAL);
    static int dp(Context c,int x){return Math.round(x*c.getResources().getDisplayMetrics().density);}
    static GradientDrawable panel(Context c,int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,radius));return d;}
    static GradientDrawable outline(Context c,int color,int edge,int radius){GradientDrawable d=panel(c,color,radius);d.setStroke(dp(c,1),edge);return d;}
    static android.graphics.drawable.Drawable touch(Context c,int fill,int border,int radius){
        return new RippleDrawable(ColorStateList.valueOf(0x44ffffff),outline(c,fill,border,radius),panel(c,Color.WHITE,radius));
    }
    static Drawable glyph(Context c,String name,int ink,int size){return new BrandGlyph(name,ink,dp(c,size));}
    static int menuColor(String label,int index){
        String s=label.toLowerCase(Locale.ROOT);
        if(s.contains("eliminar")||s.contains("borrar"))return PINK;
        if(s.equals("grabar video")||s.contains("experimental"))return 0xffb789ff;
        return new int[]{CYAN,0xffb789ff,PINK,YELLOW}[Math.floorMod(index,4)];
    }
    static void action(Button b,int color,int ink){
        Context c=b.getContext();b.setAllCaps(false);b.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[0]},new int[]{0xff9b8aa8,ink}));
        b.setTypeface(BOLD);b.setTextSize(15);b.setMinHeight(0);b.setMinimumHeight(0);b.setMinWidth(0);b.setMinimumWidth(0);
        b.setPadding(dp(c,8),dp(c,4),dp(c,8),dp(c,4));
        StateListDrawable state=new StateListDrawable();state.addState(new int[]{-android.R.attr.state_enabled},outline(c,0xff2b2235,0xff44354f,13));state.addState(new int[0],panel(c,color,13));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),state,panel(c,Color.WHITE,13)));
    }
    static void chip(Button b,boolean selected){action(b,selected?CYAN:CARD,selected?INK:WHITE);if(!selected)b.setBackground(touch(b.getContext(),CARD,0xff513768,12));b.setSelected(selected);}
    static void type(TextView v,int sp,boolean title){v.setTypeface(title?DISPLAY:BODY);v.setTextSize(sp);}
    static void field(EditText e){
        Context c=e.getContext();StateListDrawable s=new StateListDrawable();s.addState(new int[]{android.R.attr.state_focused},outline(c,INK,CYAN,12));s.addState(new int[0],outline(c,INK,0xff593a74,12));e.setBackground(s);
        e.setTextColor(WHITE);e.setHintTextColor(MUTED);e.setTypeface(BODY);e.setTextSize(15);e.setPadding(dp(c,12),dp(c,10),dp(c,12),dp(c,10));e.setMinHeight(dp(c,48));
    }
    static void styleSliders(View v){if(v instanceof SeekBar s)slider(s);else if(v instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++)styleSliders(group.getChildAt(i));}
    static void slider(SeekBar s){s.setProgressTintList(ColorStateList.valueOf(CYAN));s.setThumbTintList(ColorStateList.valueOf(CYAN));s.setProgressBackgroundTintList(ColorStateList.valueOf(0xff624a7c));}
    static void toggle(CheckBox b){b.setTypeface(BODY);b.setTextColor(WHITE);b.setButtonTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[0]},new int[]{CYAN,MUTED}));}
    static Spinner spinner(Context c,String[] names,int[][] swatches,java.util.function.IntFunction<Typeface> fonts){
        Spinner s=new Spinner(c,Spinner.MODE_DROPDOWN);
        s.setBackground(outline(c,INK,0xff593a74,12));s.setPadding(0,0,0,0);s.setPopupBackgroundDrawable(panel(c,CARD,14));
        s.setAdapter(new BaseAdapter(){
            @Override public int getCount(){return names.length;}
            @Override public String getItem(int i){return names[i];}
            @Override public long getItemId(int i){return i;}
            @Override public View getView(int i,View v,ViewGroup p){return row(i,false);}
            @Override public View getDropDownView(int i,View v,ViewGroup p){return row(i,true);}
            View row(int i,boolean dropdown){
                LinearLayout l=new LinearLayout(c);l.setGravity(Gravity.CENTER_VERTICAL);l.setPadding(dp(c,12),dp(c,7),dp(c,10),dp(c,7));l.setMinimumHeight(dp(c,46));
                if(dropdown)l.setBackgroundColor(CARD);
                if(swatches!=null&&i<swatches.length&&swatches[i]!=null){
                    int[] colors=swatches[i];int[] fill=colors.length>=3?new int[]{colors[0],colors[1],colors[2]}:colors;
                    View sample=new View(c);GradientDrawable d=fill.length>1?new GradientDrawable(GradientDrawable.Orientation.TL_BR,fill):panel(c,fill[0],6);d.setCornerRadius(dp(c,6));d.setStroke(dp(c,2),colors.length>=4?colors[3]:MUTED);sample.setBackground(d);
                    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(c,29),dp(c,29));lp.setMarginEnd(dp(c,10));l.addView(sample,lp);
                }
                TextView t=new TextView(c);t.setText(names[i]);t.setTextColor(WHITE);t.setTextSize(15);t.setTypeface(fonts==null?BOLD:fonts.apply(i));t.setSingleLine(true);t.setEllipsize(TextUtils.TruncateAt.END);l.addView(t,new LinearLayout.LayoutParams(0,-2,1));
                if(!dropdown){TextView arrow=new TextView(c);arrow.setText("⌄");arrow.setTextColor(CYAN);arrow.setTextSize(21);arrow.setGravity(Gravity.CENTER);l.addView(arrow,new LinearLayout.LayoutParams(dp(c,26),-2));}
                return l;
            }
        });return s;
    }
    static int[][] textSwatches(String[] values){return values==StickerText.STYLES?StickerText.COLORS:null;}
    // Fixed illustrated wallpaper behind the scrollable UI.
    static android.widget.FrameLayout fixed(Context c,View foreground){
        if(c instanceof android.app.Activity activity){
            androidx.core.view.WindowCompat.setDecorFitsSystemWindows(activity.getWindow(),false);
            activity.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        android.widget.FrameLayout frame=new android.widget.FrameLayout(c);frame.setBackgroundColor(BG);
        ImageView wallpaper=new ImageView(c);wallpaper.setImageResource(R.drawable.y0_wallpaper);
        wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);wallpaper.setContentDescription(null);wallpaper.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        frame.addView(wallpaper,new android.widget.FrameLayout.LayoutParams(-1,-1));
        View scrim=new View(c);scrim.setBackgroundColor(0x26000000);scrim.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        frame.addView(scrim,new android.widget.FrameLayout.LayoutParams(-1,-1));
        frame.addView(foreground,new android.widget.FrameLayout.LayoutParams(-1,-1));
        // Keep the whole scroll viewport, artwork and navigation inside the safe area.
        // Apply once at the outer container; never on a scrollable child.
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(frame,(v,insets)->{
            androidx.core.graphics.Insets safe=insets.getInsets(
                androidx.core.view.WindowInsetsCompat.Type.systemBars()
                | androidx.core.view.WindowInsetsCompat.Type.displayCutout()
                | androidx.core.view.WindowInsetsCompat.Type.ime());
            v.setPadding(safe.left,safe.top,safe.right,safe.bottom);
            return androidx.core.view.WindowInsetsCompat.CONSUMED;
        });
        frame.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            @Override public void onViewAttachedToWindow(View v){androidx.core.view.ViewCompat.requestApplyInsets(v);}
            @Override public void onViewDetachedFromWindow(View v){}
        });
        return frame;
    }
    static ImageView artwork(Context c,boolean splash){
        ImageView image=new ImageView(c);
        image.setImageResource(splash?R.drawable.y0t3_splash:R.drawable.y0t3_banner);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setAdjustViewBounds(!splash);
        image.setContentDescription("Y0sTick3r. Si hay foto, hay sticker..");
        if(!splash){image.setBackground(panel(c,0xff201031,14));image.setClipToOutline(true);}
        return image;
    }
}
