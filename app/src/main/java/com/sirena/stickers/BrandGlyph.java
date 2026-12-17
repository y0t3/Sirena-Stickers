package com.sirena.stickers;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.text.Normalizer;
import java.util.Locale;

/** Small vector icons drawn in a common 24-unit grid, with no bundled icon font. */
final class BrandGlyph extends Drawable {
    final String kind;final int color,size;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    BrandGlyph(String name,int color,int size){this.kind=kind(name);this.color=color;this.size=size;p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.8f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
    static String kind(String value){
        String s=Normalizer.normalize(value.toLowerCase(Locale.ROOT),Normalizer.Form.NFD).replaceAll("\\p{M}","");
        if(s.equals("siguiente"))return "arrow";
        if(s.contains("capas")||s.contains("composicion"))return "layers";
        if(s.contains("crear")&&!s.contains("copia"))return "plus";
        if(s.equals("mis stickers"))return "image";
        if(s.contains("eliminar")||s.contains("borrar")||s.equals("quitar rectangulo"))return "trash";
        if(s.contains("grabar mi voz")||s.contains("microfono"))return "mic";
        if(s.equals("camara")||s.contains("tomar foto"))return "camera";
        if(s.contains("video")&&!s.contains("audio")&&!s.contains("enlace"))return "video";
        if(s.contains("enlace")||s.contains("pegar"))return "link";
        if(s.contains("internet")||s.contains("navegador"))return "globe";
        if(s.equals("recorte")||s.contains("recorte libre"))return "cut";
        if(s.contains("persona")||s.contains("objeto")||s.contains("inteligente")||s.contains("fondo"))return "spark";
        if(s.contains("rectangulo"))return "rectangle";
        if(s.contains("galeria")||s.equals("imagen")||s.contains("foto"))return "image";
        if(s.contains("texto")||s.contains("frase"))return "text";
        if(s.contains("sin sonido"))return "mute";
        if(s.contains("audio")||s.contains("sonido")||s.contains("campanita")||s.contains("aplauso")||s.contains("golpe"))return "sound";
        if(s.contains("archivo")||s.contains("coleccion")||s.contains("pack"))return "folder";
        if(s.contains("guardar")||s.contains("respaldo"))return "save";
        if(s.contains("resultado")||s.contains("ver sticker")||s.contains("animar"))return "play";
        if(s.contains("avanzadas")||s.contains("diagnostico"))return "settings";
        return "spark";
    }
    @Override public int getIntrinsicWidth(){return size;}@Override public int getIntrinsicHeight(){return size;}
    void line(Canvas c,float a,float b,float x,float y){c.drawLine(a,b,x,y,p);}
    void rect(Canvas c,float a,float b,float x,float y,float r){c.drawRoundRect(a,b,x,y,r,r,p);}
    void path(Canvas c,float... points){Path q=new Path();q.moveTo(points[0],points[1]);for(int n=2;n<points.length;n+=2)q.lineTo(points[n],points[n+1]);c.drawPath(q,p);}
    @Override public void draw(Canvas c){
        Rect b=getBounds();float u=Math.min(b.width(),b.height())/24f;if(u<=0)return;c.save();c.translate(b.exactCenterX()-12*u,b.exactCenterY()-12*u);c.scale(u,u);p.setStyle(Paint.Style.STROKE);
        switch(kind){
            case "camera":rect(c,3,7,21,20,3);path(c,8,7,9.5f,4,14.5f,4,16,7);c.drawCircle(12,13.5f,4,p);break;
            case "video":rect(c,2.5f,6,16,19,3);path(c,16,10,21,7,21,18,16,15);break;
            case "globe":c.drawCircle(12,12,9,p);c.drawOval(8,3,16,21,p);line(c,3,12,21,12);break;
            case "link":c.save();c.rotate(-43,12,12);rect(c,2,8,13,16,4);rect(c,11,8,22,16,4);line(c,8,12,16,12);c.restore();break;
            case "image":rect(c,3,3,21,21,3);c.drawCircle(8,8,1.5f,p);path(c,4,18,10,12,14,16,17,13,21,17);break;
            case "text":line(c,5,5,19,5);line(c,12,5,12,20);line(c,8,20,16,20);break;
            case "rectangle":rect(c,3,5,21,19,1);break;
            case "cut":c.drawCircle(6,6,3,p);c.drawCircle(6,18,3,p);line(c,8,8,21,21);line(c,8,16,21,3);break;
            case "mic":rect(c,9,3,15,15,3);c.drawArc(5,5,19,19,0,180,false,p);line(c,12,19,12,22);line(c,8,22,16,22);break;
            case "mute":path(c,3,9,7,9,12,5,12,19,7,15,3,15,3,9);line(c,16,9,21,15);line(c,21,9,16,15);break;
            case "sound":path(c,8,17,8,5,20,3,20,15);c.drawOval(3,15,8,20,p);c.drawOval(15,13,20,18,p);line(c,8,8,20,6);break;
            case "folder":path(c,3,20,3,5,10,5,12,8,21,8,21,20,3,20);break;
            case "layers":path(c,12,3,22,8.5f,12,14,2,8.5f,12,3);path(c,2,12.5f,12,18,22,12.5f);path(c,2,16.5f,12,22,22,16.5f);break;
            case "save":rect(c,4,3,20,21,2);rect(c,8,3,16,9,0);rect(c,8,14,16,21,1);break;
            case "play":path(c,8,4,20,12,8,20,8,4);break;
            case "trash":line(c,4,6,20,6);path(c,7,6,8,21,16,21,17,6);path(c,9,6,9,3,15,3,15,6);line(c,10,10,10,17);line(c,14,10,14,17);break;
            case "settings":c.drawCircle(12,12,7,p);c.drawCircle(12,12,2.5f,p);for(int n=0;n<8;n++){double a=n*Math.PI/4;line(c,12+7*(float)Math.cos(a),12+7*(float)Math.sin(a),12+10*(float)Math.cos(a),12+10*(float)Math.sin(a));}break;
            case "arrow":path(c,9,5,16,12,9,19);break;
            case "plus":line(c,12,4,12,20);line(c,4,12,20,12);break;
            default:path(c,12,2,14.5f,9.5f,22,12,14.5f,14.5f,12,22,9.5f,14.5f,2,12,9.5f,9.5f,12,2);break;
        }
        c.restore();
    }
    @Override public void setAlpha(int a){p.setAlpha(a);invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){p.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
