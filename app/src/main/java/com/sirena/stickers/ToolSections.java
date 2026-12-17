package com.sirena.stickers;
import android.content.Context;
import android.view.*;
import android.widget.*;
import java.util.LinkedHashMap;
final class ToolSections {
    final Context c;final LinearLayout strip,body;final HorizontalScrollView tabScroll;final LinkedHashMap<String,LinearLayout> panels=new LinkedHashMap<>();final LinkedHashMap<String,Tab> buttons=new LinkedHashMap<>();
    String current="";Runnable onChange=()->{};java.util.function.Consumer<String> onSelected=name->{};
    ToolSections(Context c,LinearLayout root){
        this.c=c;HorizontalScrollView h=new HorizontalScrollView(c);tabScroll=h;h.setHorizontalScrollBarEnabled(false);
        strip=new LinearLayout(c);strip.setOrientation(LinearLayout.HORIZONTAL);strip.setGravity(Gravity.CENTER_VERTICAL);
        // No compound drawables, native button insets or fixed-height text calculations.
        h.setClipChildren(false);h.setClipToPadding(false);strip.setClipChildren(false);strip.setClipToPadding(false);
        strip.setPadding(Brand.dp(c,2),Brand.dp(c,5),Brand.dp(c,2),Brand.dp(c,5));
        h.addView(strip,new HorizontalScrollView.LayoutParams(-2,-2));root.addView(h,spaced(c,0,8));
        body=new LinearLayout(c);body.setOrientation(LinearLayout.VERTICAL);root.addView(body,new LinearLayout.LayoutParams(-1,-2));
    }
    static LinearLayout.LayoutParams spaced(Context c,int top,int bottom){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=Brand.dp(c,top);p.bottomMargin=Brand.dp(c,bottom);return p;
    }
    static void detach(View v){if(v.getParent() instanceof ViewGroup p)p.removeView(v);}
    void add(String name,View... views){
        LinearLayout group=new LinearLayout(c);group.setOrientation(LinearLayout.VERTICAL);
        for(View v:views){detach(v);group.addView(v,spaced(c,0,12));}
        group.setVisibility(View.GONE);body.addView(group);panels.put(name,group);
        Tab tab=new Tab(c,name);tab.setOnClickListener(v->show(name));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.setMargins(Brand.dp(c,3),0,Brand.dp(c,3),0);strip.addView(tab,lp);buttons.put(name,tab);
    }
    static final class Tab extends LinearLayout {
        final String name;final ImageView icon;final TextView label;
        Tab(Context c,String name){
            super(c);this.name=name;setOrientation(VERTICAL);setGravity(Gravity.CENTER);setMinimumWidth(Brand.dp(c,61));
            setPadding(Brand.dp(c,12),Brand.dp(c,10),Brand.dp(c,12),Brand.dp(c,10));setFocusable(true);setClickable(true);setContentDescription(name);
            icon=new ImageView(c);icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);addView(icon,new LinearLayout.LayoutParams(Brand.dp(c,22),Brand.dp(c,22)));
            label=new TextView(c);label.setText(name);label.setTextSize(12);label.setTypeface(Brand.BOLD);label.setGravity(Gravity.CENTER);label.setSingleLine(true);label.setIncludeFontPadding(true);label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.topMargin=Brand.dp(c,6);addView(label,lp);style(false);
        }
        void style(boolean selected){setSelected(selected);setBackground(Brand.touch(getContext(),selected?Brand.CYAN:Brand.CARD,selected?Brand.CYAN:0xff513768,13));setPadding(Brand.dp(getContext(),12),Brand.dp(getContext(),10),Brand.dp(getContext(),12),Brand.dp(getContext(),10));label.setTextColor(selected?Brand.INK:Brand.WHITE);icon.setImageDrawable(Brand.glyph(getContext(),name,selected?Brand.INK:Brand.CYAN,20));}
        @Override public void setEnabled(boolean value){super.setEnabled(value);setAlpha(value?1f:.48f);}
        @Override public CharSequence getAccessibilityClassName(){return Button.class.getName();}
    }
    void show(String name){
        if(!panels.containsKey(name)||buttons.get(name).getVisibility()!=View.VISIBLE)return;
        boolean change=!name.equals(current);if(change)onChange.run();
        current=name;
        for(String key:panels.keySet()){boolean selected=key.equals(name);panels.get(key).setVisibility(selected?View.VISIBLE:View.GONE);buttons.get(key).style(selected);}
        Tab active=buttons.get(name);strip.post(()->tabScroll.smoothScrollTo(Math.max(0,active.getLeft()-(tabScroll.getWidth()-active.getWidth())/2),0));
        if(change)onSelected.accept(name);
    }
    void visible(String name,boolean visible){
        Tab b=buttons.get(name);if(b==null)return;b.setVisibility(visible?View.VISIBLE:View.GONE);
        if(!visible&&name.equals(current))for(String key:buttons.keySet())if(buttons.get(key).getVisibility()==View.VISIBLE){show(key);break;}
    }
    void reveal(String name){
        show(name);
        body.post(()->{android.view.ViewParent p=body.getParent();while(p!=null&&!(p instanceof ScrollView))p=p.getParent();if(p instanceof ScrollView scroll)scroll.smoothScrollTo(0,Math.max(0,body.getTop()-Brand.dp(c,54)));});
    }
    void enableAll(boolean enabled){for(Tab b:buttons.values())b.setEnabled(enabled||b.name.equals("Recorte"));}
    static void footer(Context c,LinearLayout shell,Button preview,Button save){
        LinearLayout row=new LinearLayout(c);row.setPadding(Brand.dp(c,8),Brand.dp(c,9),Brand.dp(c,8),Brand.dp(c,9));row.setBackgroundColor(Brand.BG);
        for(Button b:new Button[]{preview,save}){detach(b);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(Brand.dp(c,3),0,Brand.dp(c,3),0);row.addView(b,lp);}
        Brand.action(preview,Brand.VIOLET,Brand.WHITE);Brand.action(save,Brand.CYAN,Brand.INK);preview.setTextSize(13);save.setTextSize(13);
        preview.setMinHeight(Brand.dp(c,48));save.setMinHeight(Brand.dp(c,48));
        View border=new View(c);border.setBackgroundColor(0xff62467e);shell.addView(border,new LinearLayout.LayoutParams(-1,Brand.dp(c,1)));
        shell.addView(row,new LinearLayout.LayoutParams(-1,-2));
    }
    static void header(Context c,LinearLayout root,String title,Runnable back){header(c,root,title,back,null);}
    static void header(Context c,LinearLayout root,String title,Runnable back,Runnable draft){
        LinearLayout row=new LinearLayout(c);row.setGravity(Gravity.CENTER_VERTICAL);
        Button b=new Button(c);b.setText("‹");b.setContentDescription("Volver");Brand.action(b,Brand.CARD,Brand.WHITE);b.setOnClickListener(v->back.run());row.addView(b,new LinearLayout.LayoutParams(Brand.dp(c,48),Brand.dp(c,44)));
        TextView t=new TextView(c);t.setText(title);Brand.type(t,22,true);t.setTextColor(Brand.WHITE);t.setPadding(Brand.dp(c,10),0,0,0);row.addView(t,new LinearLayout.LayoutParams(0,-2,1));
        if(draft!=null){Button bSave=new Button(c);bSave.setText("Borrador");bSave.setContentDescription("Guardar borrador editable");Brand.action(bSave,Brand.CARD,Brand.CYAN);bSave.setTextSize(12);bSave.setOnClickListener(v->draft.run());LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,Brand.dp(c,44));lp.setMarginStart(Brand.dp(c,6));row.addView(bSave,lp);}
        root.addView(row,spaced(c,0,12));
    }
}
