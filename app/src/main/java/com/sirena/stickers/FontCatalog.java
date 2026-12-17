package com.sirena.stickers;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

final class FontCatalog {
    static final String[] NAMES={"Compacta","Redonda","Gruesa","Manuscrita","Serif","Meme clásico · Anton","Cómic explosivo","Cómic clásico","Caricatura","Gordita","Grafiti","Disparatada","Terror","Arcade","Gamer","Grito gigante","A mano"};
    private static final String[] FILES={"Anton-Regular.ttf","Bangers-Regular.ttf","ComicNeue-Bold.ttf","LilitaOne-Regular.ttf","Sigmar-Regular.ttf","Knewave-Regular.ttf","FreckleFace-Regular.ttf","Creepster-Regular.ttf","Bungee-Regular.ttf","RussoOne-Regular.ttf","BowlbyOneSC-Regular.ttf","PatrickHand-Regular.ttf"};
    private static volatile Typeface[] faces;
    static synchronized void init(Context c){
        if(faces!=null)return;
        Typeface[] all=new Typeface[NAMES.length];
        String[] system={"sans-serif-condensed","sans-serif","sans-serif-black","cursive","serif"};
        for(int i=0;i<system.length;i++)all[i]=Typeface.create(system[i],i==3||i==4?Typeface.NORMAL:Typeface.BOLD);
        for(int i=0;i<FILES.length;i++){
            try{all[i+5]=Typeface.createFromAsset(c.getAssets(),"fonts/"+FILES[i]);}
            catch(RuntimeException e){android.util.Log.e("Y0sTick3r","Missing bundled typeface "+FILES[i],e);all[i+5]=all[0];}
        }
        faces=all;
    }
    static Typeface face(int index){
        Typeface[] all=faces;
        return all==null?Typeface.create("sans-serif-condensed",Typeface.BOLD):all[Math.max(0,Math.min(all.length-1,index))];
    }
    static Spinner selector(Context context,LinearLayout parent){
        init(context);
        TextView label=new TextView(context);label.setText("Tipo de letra");label.setTextColor(Brand.MUTED);label.setTextSize(14);parent.addView(label);
        Spinner spinner=Brand.spinner(context,NAMES,null,FontCatalog::face);
        LinearLayout.LayoutParams field=new LinearLayout.LayoutParams(-1,Brand.dp(context,52));field.bottomMargin=Brand.dp(context,8);parent.addView(spinner,field);
        return spinner;
    }
}
