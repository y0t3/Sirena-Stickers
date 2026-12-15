package com.sirena.stickers;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
final class WhatsAppStatus {
    static final String[] PACKAGES={"com.whatsapp","com.whatsapp.w4b"};
    static String label(String p){return p.equals(PACKAGES[0])?"WhatsApp":"WhatsApp Business";}
    static int check(Context c,String id,String pkg){
        try{if(!c.getPackageManager().getApplicationInfo(pkg,0).enabled)return -2;}
        catch(PackageManager.NameNotFoundException e){return -2;}catch(Exception e){return -1;}
        try{
            Uri uri=new Uri.Builder().scheme("content").authority(pkg+".provider.sticker_whitelist_check")
                .appendPath("is_whitelisted").appendQueryParameter("authority",PackStore.AUTH).appendQueryParameter("identifier",id).build();
            try(Cursor cur=c.getContentResolver().query(uri,null,null,null,null)){
                if(cur!=null&&cur.moveToFirst()){int result=cur.getInt(cur.getColumnIndexOrThrow("result"));return result==1?1:result==0?0:-1;}
            }
        }catch(Exception ignored){}return -1;
    }
}
