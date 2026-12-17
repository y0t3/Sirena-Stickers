package com.sirena.stickers;
import android.content.Context;
import android.view.View;
import android.widget.*;

final class VoiceControls {
    final Spinner preset;final SeekBar strength;final TextView detail;
    int selected;boolean restoring;
    VoiceControls(Context c,LinearLayout parent,Runnable changed){
        TextView title=new TextView(c);title.setText("Transformar voz");Brand.type(title,16,true);title.setTextColor(Brand.WHITE);parent.addView(title,ToolSections.spaced(c,8,6));
        preset=Brand.spinner(c,VoiceEffect.NAMES,null,null);parent.addView(preset,new LinearLayout.LayoutParams(-1,-2));
        detail=new TextView(c);Brand.type(detail,12,false);detail.setTextColor(Brand.MUTED);parent.addView(detail,ToolSections.spaced(c,6,0));
        strength=new SeekBar(c);strength.setMax(100);strength.setProgress(100);parent.addView(strength);update();
        preset.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int i,long id){boolean diff=selected!=i;selected=i;update();if(diff&&!restoring)changed.run();}public void onNothingSelected(AdapterView<?> p){}});
        strength.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int n,boolean user){update();if(user&&!restoring)changed.run();}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
    }
    VoiceEffect.Settings settings(){return new VoiceEffect.Settings(preset.getSelectedItemPosition(),strength.getProgress());}
    void update(){VoiceEffect.Settings s=settings();detail.setText(VoiceEffect.DETAILS[s.kind()]+(s.kind()==0?"":" · Intensidad: "+s.strength()+"%"));strength.setVisibility(s.kind()==0?View.GONE:View.VISIBLE);}
    void restore(int kind,int value){restoring=true;VoiceEffect.Settings s=new VoiceEffect.Settings(kind,value);selected=s.kind();preset.setSelection(selected);strength.setProgress(s.strength());update();restoring=false;}
}
