package com.sirena.stickers;

import android.app.Activity;
import android.content.Context;

final class DownloadQuality {
    private static final String[] MODES={"fast","balanced","original"};
    private static final String[] LABELS={"Rápida · hasta 480p","Equilibrada · hasta 720p","Original · máxima disponible"};
    static int index(Context c){
        String m=c.getSharedPreferences("download_quality",Context.MODE_PRIVATE).getString("mode","balanced");
        for(int i=0;i<MODES.length;i++)if(MODES[i].equals(m))return i;
        return 1;
    }
    static String mode(Context c){return MODES[index(c)];}
    static String label(Context c){return LABELS[index(c)];}
    static void choose(Activity a,Runnable after){
        new BrandDialog(a).setTitle("Calidad de descarga").setSingleChoiceItems(LABELS,index(a),(d,i)->{
            a.getSharedPreferences("download_quality",Context.MODE_PRIVATE).edit().putString("mode",MODES[i]).apply();
            d.dismiss();if(after!=null)after.run();
        }).setNegativeButton("Cancelar",null).show();
    }
}
