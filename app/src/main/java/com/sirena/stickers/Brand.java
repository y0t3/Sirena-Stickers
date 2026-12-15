package com.sirena.stickers;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.View;
import android.widget.*;
final class Brand {
    static final int BG=0xff171122,CARD=0xff281b3d,PINK=0xffff2d97,VIOLET=0xff6526ac,CYAN=0xff22e4ed,YELLOW=0xffffdf43,WHITE=0xfffff8fb,MUTED=0xffcfbfdc,INK=0xff201031;
    static final Typeface DISPLAY=Typeface.create("sans-serif-black",Typeface.BOLD_ITALIC),BODY=Typeface.create("sans-serif",Typeface.NORMAL),BOLD=Typeface.create("sans-serif-medium",Typeface.NORMAL);
    static int dp(Context c,int x){return Math.round(x*c.getResources().getDisplayMetrics().density);}
    static GradientDrawable panel(Context c,int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,radius));return d;}
    static GradientDrawable outline(Context c,int color,int edge,int radius){GradientDrawable d=panel(c,color,radius);d.setStroke(dp(c,1),edge);return d;}
    static void action(Button b,int color,int ink){b.setAllCaps(false);b.setTextColor(ink);b.setTypeface(BOLD);b.setTextSize(15);b.setMinHeight(0);b.setMinimumHeight(0);b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(b.getContext(),8),dp(b.getContext(),4),dp(b.getContext(),8),dp(b.getContext(),4));b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),panel(b.getContext(),color,13),null));}
    static void type(TextView v,int sp,boolean title){v.setTypeface(title?DISPLAY:BODY);v.setTextSize(sp);}
    // Fixed illustrated wallpaper behind the scrollable UI.
    static android.widget.FrameLayout fixed(Context c,View foreground){
        android.widget.FrameLayout frame=new android.widget.FrameLayout(c);frame.setBackgroundColor(BG);
        ImageView wallpaper=new ImageView(c);wallpaper.setImageResource(R.drawable.y0_wallpaper);
        wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);wallpaper.setContentDescription(null);wallpaper.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        frame.addView(wallpaper,new android.widget.FrameLayout.LayoutParams(-1,-1));
        View scrim=new View(c);scrim.setBackgroundColor(0x26000000);scrim.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        frame.addView(scrim,new android.widget.FrameLayout.LayoutParams(-1,-1));
        frame.addView(foreground,new android.widget.FrameLayout.LayoutParams(-1,-1));return frame;
    }
    static final class Artwork extends ImageView {
        Artwork(Context c,boolean splash){
            super(c);setImageResource(splash?R.drawable.y0_splash:R.drawable.y0_banner);
            setScaleType(ScaleType.FIT_CENTER);setAdjustViewBounds(!splash);
            setContentDescription("Y0Sticker. Si hay foto, hay sticker..");
            if(!splash){setBackground(panel(c,0xff201031,14));setClipToOutline(true);}
        }
    }
}
