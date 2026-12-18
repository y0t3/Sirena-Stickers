package com.sirena.stickers;

import android.view.View;
import android.widget.*;

/** Compact advanced-time controls within Recorte; positions are relative to the original trim. */
final class TemporalControls {
    final EditorActivity a;
    final Button mode,fit;
    final TextView summary;
    final LinearLayout details;
    TemporalMap.Spec spec=TemporalMap.Spec.normal();
    TextView fromLabel,toLabel,holdLabel;
    SeekBar from,to,hold;Spinner speeds;
    boolean syncing;
    static final String[] MODES={"Normal","Reversa","Boomerang","Congelar instante","Velocidad por tramo"};
    TemporalControls(EditorActivity a,LinearLayout parent){
        this.a=a;a.space(parent,10);
        mode=a.btn("Tiempo avanzado · Normal",v->choose());Brand.action(mode,Brand.CARD,Brand.CYAN);a.button(parent,mode);
        summary=a.label("",13,Brand.MUTED);parent.addView(summary,ToolSections.spaced(a,0,6));
        details=new LinearLayout(a);details.setOrientation(LinearLayout.VERTICAL);parent.addView(details);
        fit=a.btn("Acortar tramo para entrar en 10 s",v->fit());Brand.action(fit,Brand.PINK,Brand.INK);a.button(parent,fit);fit.setVisibility(View.GONE);
        rebuild();
    }
    boolean idle(){return a.ready&&a.total>=200&&!a.working&&!a.cutting&&!a.recording;}
    int sourceLength(){return Math.max(200,a.span.getProgress()+200);}
    void choose(){
        if(!idle())return;
        new BrandDialog(a).setTitle("Tiempo avanzado").setItems(MODES,(d,i)->{
            if(!idle())return;
            TemporalMap.Mode m=TemporalMap.Mode.values()[i];
            if(m==TemporalMap.Mode.FREEZE&&spec.mode()!=m){
                int p=ClipTiming.clamp(a.visualTime-a.start.getProgress(),0,sourceLength()-1);
                int per=Math.min(999,Math.round(1000f*p/sourceLength()));
                spec=new TemporalMap.Spec(m,per,Math.max(per+1,spec.to()),spec.hold(),spec.speedIndex());
            }else if(m==TemporalMap.Mode.SPEED_RANGE&&spec.mode()!=m){spec=new TemporalMap.Spec(m,330,670,spec.hold(),spec.speedIndex());}else spec=spec.mode(m);
            rebuild();a.temporalChanged();
        }).setNegativeButton("Cancelar",null).show();
    }
    void restore(TemporalMap.Spec value){spec=value;rebuild();}
    void rebuild(){
        syncing=true;details.removeAllViews();from=null;to=null;hold=null;speeds=null;fromLabel=null;toLabel=null;holdLabel=null;
        if(spec.mode()==TemporalMap.Mode.FREEZE){
            fromLabel=a.label("",13,Brand.MUTED);details.addView(fromLabel);
            from=slider(999,spec.from());details.addView(from);
            holdLabel=a.label("",13,Brand.MUTED);details.addView(holdLabel);hold=slider(11,(spec.hold()-250)/250);details.addView(hold);
            details.addView(a.label("El video se queda quieto en ese cuadro y después continúa.",12,Brand.MUTED));
        }else if(spec.mode()==TemporalMap.Mode.SPEED_RANGE){
            fromLabel=a.label("",13,Brand.MUTED);details.addView(fromLabel);from=slider(999,spec.from());details.addView(from);
            toLabel=a.label("",13,Brand.MUTED);details.addView(toLabel);to=slider(1000,spec.to());details.addView(to);
            speeds=a.choices(details,"Velocidad de esa parte",new String[]{"0,5× · Cámara lenta","0,75×","1×","1,25×","1,5×","2×"});speeds.setSelection(spec.speedIndex());
            speeds.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
                public void onItemSelected(android.widget.AdapterView<?> p,View v,int i,long id){if(syncing||i==spec.speedIndex()||!idle())return;spec=spec.speed(i);a.temporalChanged();}
                public void onNothingSelected(android.widget.AdapterView<?> p){}
            });
            details.addView(a.label("El resto mantiene la velocidad general elegida arriba.",12,Brand.MUTED));
        }
        details.setVisibility(spec.mode()==TemporalMap.Mode.FREEZE||spec.mode()==TemporalMap.Mode.SPEED_RANGE?View.VISIBLE:View.GONE);
        syncing=false;refresh();
    }
    SeekBar slider(int max,int value){
        SeekBar s=new SeekBar(a);s.setMax(max);s.setProgress(Math.max(0,Math.min(max,value)));Brand.slider(s);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar bar){a.pauseSource();}
            public void onProgressChanged(SeekBar bar,int progress,boolean user){
                if(!user||syncing||!idle())return;
                if(bar==from){
                    int end=spec.to();if(spec.mode()==TemporalMap.Mode.SPEED_RANGE&&progress>=end)progress=end-1;
                    spec=spec.range(progress,Math.max(progress+1,end));
                    if(bar.getProgress()!=progress){syncing=true;bar.setProgress(progress);syncing=false;}
                }else if(bar==to){
                    int end=Math.max(spec.from()+1,progress);spec=spec.range(spec.from(),end);
                    if(end!=progress){syncing=true;bar.setProgress(end);syncing=false;}
                }else if(bar==hold)spec=spec.hold(250+250*progress);
                a.temporalChanged();
            }
            public void onStopTrackingTouch(SeekBar bar){
                if(!idle())return;
                if(bar==from||bar==to){int d=sourceLength();a.showSourceAt(a.start.getProgress()+TemporalMap.point(bar==from?spec.from():spec.to(),d));}
            }
        });return s;
    }
    void refresh(){
        int d=sourceLength();TemporalMap map=spec.map(d,a.speedValue());
        mode.setText("Tiempo avanzado · "+MODES[spec.mode().ordinal()]);
        String time=a.precise(map.duration)+" s finales";
        String desc=switch(spec.mode()){
            case NORMAL -> "Reproducción normal";
            case REVERSE -> "Del final al principio";
            case BOOMERANG -> "Ida y vuelta";
            case FREEZE -> "Pausa de "+a.precise(spec.hold())+" s";
            case SPEED_RANGE -> "Velocidad distinta en un intervalo";
        };
        boolean over=map.duration>ClipTiming.MAX_STICKER_MS;
        summary.setTextColor(over?Brand.PINK:Brand.MUTED);
        summary.setText(desc+" · "+time+(over?" · Supera 10 s":""));summary.setVisibility(spec.active()||over?View.VISIBLE:View.GONE);
        fit.setVisibility(over?View.VISIBLE:View.GONE);
        if(fromLabel!=null)fromLabel.setText((spec.mode()==TemporalMap.Mode.FREEZE?"Congelar en: ":"Desde: ")+a.precise(TemporalMap.point(spec.from(),d))+" s del tramo");
        if(toLabel!=null)toLabel.setText("Hasta: "+a.precise(TemporalMap.edge(spec.to(),d))+" s del tramo");
        if(holdLabel!=null)holdLabel.setText("Duración de la pausa: "+a.precise(spec.hold())+" s");
    }
    void fit(){
        if(!idle())return;int length=TemporalMap.fitSource(spec,sourceLength(),a.speedValue());
        a.span.setProgress(length-200);a.temporalChanged();a.showSourceAt(a.start.getProgress());
    }
}
