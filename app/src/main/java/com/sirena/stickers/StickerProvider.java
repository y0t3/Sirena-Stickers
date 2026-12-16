package com.sirena.stickers;
import android.content.*;
import android.content.res.AssetFileDescriptor;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.*;
import java.util.*;
public final class StickerProvider extends ContentProvider {
    static final String[] META={"sticker_pack_identifier","sticker_pack_name","sticker_pack_publisher","sticker_pack_icon","android_play_store_link","ios_app_download_link","sticker_pack_publisher_email","sticker_pack_publisher_website","sticker_pack_privacy_policy_website","sticker_pack_license_agreement_website","image_data_version","whatsapp_will_not_cache_stickers","animated_sticker_pack"};
    static String tracePack;static boolean queried;static final Set<String> soundReads=new HashSet<>();static final Set<String> imageReads=new HashSet<>();
    static synchronized void beginTrace(String id){tracePack=id;queried=false;soundReads.clear();imageReads.clear();}
    static synchronized void markQuery(String id){if(id.equals(tracePack))queried=true;}
    static synchronized void markRead(String id,String name){if(id.equals(tracePack)){if(name.endsWith(".opus"))soundReads.add(name);else if(name.endsWith(".webp"))imageReads.add(name);}}
    static synchronized String endTrace(String id){if(id==null||!id.equals(tracePack))return "Lecturas del proveedor no disponibles";String result="Lista solicitada: "+(queried?"sí":"no")+"\nImágenes abiertas: "+imageReads.size()+"\nArchivos de sonido abiertos: "+soundReads.size()+(soundReads.isEmpty()?"":" ("+String.join(", ",new TreeSet<>(soundReads))+")");tracePack=null;soundReads.clear();imageReads.clear();return result;}
    @Override public boolean onCreate(){return true;}
    @Override public Cursor query(Uri uri,String[] projection,String selection,String[] selectionArgs,String sortOrder){
        List<String> p=uri.getPathSegments();List<PackStore.Pack> packs=PackStore.list(getContext());
        if(p.size()==1&&p.get(0).equals("metadata")||p.size()==2&&p.get(0).equals("metadata")){
            MatrixCursor c=new MatrixCursor(META);
            for(PackStore.Pack a:packs)if(p.size()==1||a.id().equals(p.get(1)))c.addRow(new Object[]{a.id(),a.name(),"Y0sTick3r","tray.png","","","","","","",Long.toString(a.version()),0,a.animated()?1:0});
            c.setNotificationUri(getContext().getContentResolver(),uri);return c;
        }
        if(p.size()==2&&p.get(0).equals("stickers")){markQuery(p.get(1));
            MatrixCursor c=new MatrixCursor(new String[]{"sticker_file_name","sticker_emoji","sticker_accessibility_text","sticker_sound_file_name"});
            for(PackStore.Pack a:packs)if(a.id().equals(p.get(1)))for(int i=1;i<=a.count();i++)c.addRow(new Object[]{String.format(Locale.ROOT,"%02d.webp",i),"💜",a.name(),new File(PackStore.dir(getContext(),a.id()),PackStore.soundName(i)).isFile()?PackStore.soundName(i):null});
            c.setNotificationUri(getContext().getContentResolver(),uri);return c;
        }
        throw new IllegalArgumentException("URI no compatible");
    }
    @Override public AssetFileDescriptor openAssetFile(Uri uri,String mode)throws FileNotFoundException{
        if(!"r".equals(mode))throw new FileNotFoundException("Solo lectura");List<String> p=uri.getPathSegments();
        if(p.size()!=3||!p.get(0).equals("stickers_asset")||!p.get(1).matches("[a-f0-9]{32}")||!p.get(2).matches("tray\\.png|[0-9]{2}\\.(webp|opus)"))throw new FileNotFoundException("Sticker inválido");
        File f=new File(PackStore.dir(getContext(),p.get(1)),p.get(2));AssetFileDescriptor afd=new AssetFileDescriptor(ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY),0,f.length());markRead(p.get(1),p.get(2));return afd;
    }
    @Override public String getType(Uri uri){String x=uri.getLastPathSegment();if(x!=null&&x.endsWith(".webp"))return "image/webp";if(x!=null&&x.endsWith(".opus"))return "audio/ogg";if(x!=null&&x.endsWith(".png"))return "image/png";return "vnd.android.cursor.dir/vnd."+PackStore.AUTH;}
    @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    @Override public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
    @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
