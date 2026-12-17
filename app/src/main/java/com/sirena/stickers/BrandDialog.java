package com.sirena.stickers;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.InsetDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.*;
import java.util.Locale;

/** One visual language for choices, confirmations and progress; native dialog lifecycle remains intact. */
final class BrandDialog extends AlertDialog.Builder {
    BrandDialog(Context context){super(context,R.style.Y0Dialog);}
    @Override public AlertDialog.Builder setTitle(CharSequence title){
        if(title==null)return super.setTitle(title);
        Context c=getContext();
        LinearLayout header=new LinearLayout(c);header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(Brand.dp(c,20),Brand.dp(c,18),Brand.dp(c,20),Brand.dp(c,10));
        TextView name=new TextView(c);name.setText(title);Brand.type(name,23,true);name.setTextColor(Brand.WHITE);header.addView(name);
        View line=new View(c);line.setBackground(Brand.panel(c,Brand.CYAN,3));
        LinearLayout.LayoutParams rule=new LinearLayout.LayoutParams(Brand.dp(c,44),Brand.dp(c,3));rule.topMargin=Brand.dp(c,8);header.addView(line,rule);
        return super.setCustomTitle(header);
    }
    @Override public AlertDialog.Builder setItems(CharSequence[] items,DialogInterface.OnClickListener listener){
        return super.setAdapter(new MenuAdapter(getContext(),items),listener);
    }
    @Override public AlertDialog.Builder setView(View view){
        if(view instanceof EditText){Context c=getContext();LinearLayout inset=new LinearLayout(c);inset.setPadding(Brand.dp(c,16),Brand.dp(c,6),Brand.dp(c,16),Brand.dp(c,8));inset.addView(view,new LinearLayout.LayoutParams(-1,-2));return super.setView(inset);}
        return super.setView(view);
    }
    @Override public AlertDialog show(){AlertDialog dialog=super.show();skin(dialog);return dialog;}
    static void skin(AlertDialog dialog){
        Context c=dialog.getContext();Window w=dialog.getWindow();
        if(w!=null)w.setBackgroundDrawable(new InsetDrawable(Brand.outline(c,Brand.BG,0xff57337e,20),Brand.dp(c,5)));
        TextView message=dialog.findViewById(android.R.id.message);if(message!=null){message.setTextColor(Brand.WHITE);Brand.type(message,15,false);}
        for(int which:new int[]{DialogInterface.BUTTON_POSITIVE,DialogInterface.BUTTON_NEGATIVE,DialogInterface.BUTTON_NEUTRAL}){
            Button b=dialog.getButton(which);if(b==null||b.getVisibility()!=View.VISIBLE)continue;
            String s=b.getText().toString().toLowerCase(Locale.ROOT);
            boolean destructive=s.equals("eliminar")||s.equals("borrar");
            Brand.action(b,destructive?0xffa72d61:which==DialogInterface.BUTTON_POSITIVE?Brand.CYAN:Brand.CARD,destructive||which!=DialogInterface.BUTTON_POSITIVE?Brand.WHITE:Brand.INK);
            b.setTextSize(13);b.setMinHeight(Brand.dp(c,42));b.setMinimumHeight(Brand.dp(c,42));
        }
        ListView list=dialog.getListView();
        if(list!=null&&list.getAdapter() instanceof MenuAdapter){list.setDivider(null);list.setDividerHeight(0);list.setPadding(Brand.dp(c,8),0,Brand.dp(c,8),Brand.dp(c,4));list.setClipToPadding(false);}
    }
    static final class Progress extends ProgressDialog {
        Progress(Context context){super(context,R.style.Y0Dialog);}
        @Override public void show(){super.show();skin(this);}
    }
    static final class MenuAdapter extends BaseAdapter {
        final Context c;final CharSequence[] items;
        MenuAdapter(Context c,CharSequence[] items){this.c=c;this.items=items.clone();}
        @Override public int getCount(){return items.length;}
        @Override public CharSequence getItem(int n){return items[n];}
        @Override public long getItemId(int n){return n;}
        @Override public View getView(int n,View old,ViewGroup parent){
            String label=items[n].toString();String detail=description(label);int accent=Brand.menuColor(label,n);
            LinearLayout outer=new LinearLayout(c);outer.setPadding(Brand.dp(c,3),Brand.dp(c,4),Brand.dp(c,3),Brand.dp(c,4));
            LinearLayout row=new LinearLayout(c);row.setGravity(Gravity.CENTER_VERTICAL);row.setMinimumHeight(Brand.dp(c,60));row.setPadding(Brand.dp(c,12),Brand.dp(c,10),Brand.dp(c,12),Brand.dp(c,10));
            row.setBackground(Brand.touch(c,Brand.CARD,accent,15));outer.addView(row,new LinearLayout.LayoutParams(-1,-2));
            ImageView icon=new ImageView(c);icon.setImageDrawable(Brand.glyph(c,label,accent,24));icon.setBackground(Brand.panel(c,Brand.INK,12));icon.setPadding(Brand.dp(c,10),Brand.dp(c,10),Brand.dp(c,10),Brand.dp(c,10));icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(icon,new LinearLayout.LayoutParams(Brand.dp(c,44),Brand.dp(c,44)));
            LinearLayout words=new LinearLayout(c);words.setOrientation(LinearLayout.VERTICAL);words.setPadding(Brand.dp(c,12),0,Brand.dp(c,8),0);row.addView(words,new LinearLayout.LayoutParams(0,-2,1));
            TextView name=new TextView(c);name.setText(label);name.setTypeface(Brand.BOLD,Typeface.BOLD);name.setTextSize(16);name.setTextColor(Brand.WHITE);words.addView(name);
            if(detail!=null){TextView hint=new TextView(c);hint.setText(detail);Brand.type(hint,12,false);hint.setTextColor(Brand.MUTED);words.addView(hint);}
            ImageView arrow=new ImageView(c);arrow.setImageDrawable(Brand.glyph(c,"siguiente",Brand.MUTED,18));arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);row.addView(arrow,new LinearLayout.LayoutParams(Brand.dp(c,18),Brand.dp(c,18)));
            return outer;
        }
    }
    static String description(String label){
        String l=label.toLowerCase(Locale.ROOT);
        if(l.equals("tomar foto"))return "Capturá una imagen para tu sticker";
        if(l.equals("grabar video"))return "Creá un sticker animado";
        if(l.equals("navegador")||l.equals("abrir navegador"))return "Buscá y elegí contenido";
        if(l.startsWith("pegar enlace"))return "Importá desde una dirección";
        if(l.startsWith("persona en movimiento"))return "Recorte que sigue a la persona";
        if(l.startsWith("objeto o personaje"))return "Recorte de la figura · experimental";
        if(l.equals("archivo del celular"))return "Elegí un audio guardado";
        if(l.equals("mis audios"))return "Reutilizá tus sonidos";
        if(l.equals("grabar mi voz"))return "Grabá desde el micrófono";
        if(l.equals("efectos sonoros"))return "Sonidos listos para usar";
        if(l.equals("conservar audio del video"))return "Usá el sonido de origen";
        if(l.equals("sin sonido"))return "Sticker sin audio";
        return null;
    }
}
