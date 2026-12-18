package com.sirena.stickers;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;

/** A searchable picker. Only visible rows request thumbnails. */
final class MontagePicker {
    record Option(String title,String detail,SingleStore.Item sticker,DraftStore.Draft draft){}
    static void show(Activity a,boolean drafts,Consumer<SingleStore.Item> use,int request){
        ArrayList<Option> all=new ArrayList<>();
        if(drafts)for(DraftStore.Draft d:DraftStore.list(a))all.add(new Option(d.title(),d.text()?"Solo texto":d.state().optBoolean("montage")?"Montaje":"Proyecto multimedia",null,d));
        else for(SingleStore.Item item:SingleStore.list(a))all.add(new Option(item.name(),StickerGallery.type(a,item),item,null));
        if(all.isEmpty()){Toast.makeText(a,drafts?"Todavía no hay borradores.":"Todavía no hay stickers guardados.",Toast.LENGTH_SHORT).show();return;}
        LinearLayout body=new LinearLayout(a);body.setOrientation(LinearLayout.VERTICAL);int gap=Brand.dp(a,10);body.setPadding(gap,gap,gap,gap);
        EditText search=new EditText(a);Brand.field(search);search.setHint("Buscar por nombre");search.setHintTextColor(Brand.MUTED);search.setSingleLine();body.addView(search);
        ListView list=new ListView(a);list.setDivider(null);body.addView(list,new LinearLayout.LayoutParams(-1,Brand.dp(a,330)));
        ArrayList<Option> visible=new ArrayList<>(all);
        BaseAdapter adapter=new BaseAdapter(){
            public int getCount(){return visible.size();}
            public Option getItem(int i){return visible.get(i);}
            public long getItemId(int i){return i;}
            public View getView(int i,View old,ViewGroup parent){
                Option o=getItem(i);LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(gap,gap,gap,gap);
                if(o.sticker()!=null)row.addView(StickerGallery.thumbnail(a,SingleStore.file(a,o.sticker().id())),new LinearLayout.LayoutParams(Brand.dp(a,58),Brand.dp(a,58)));
                LinearLayout text=new LinearLayout(a);text.setPadding(gap,0,0,0);text.setOrientation(LinearLayout.VERTICAL);
                TextView name=new TextView(a);name.setText(o.title());name.setMaxLines(2);name.setEllipsize(TextUtils.TruncateAt.END);name.setTypeface(Brand.BOLD);name.setTextSize(16);name.setTextColor(Brand.WHITE);text.addView(name);
                TextView detail=new TextView(a);detail.setText(o.detail());detail.setTextSize(13);detail.setTextColor(Brand.CYAN);text.addView(detail);
                row.addView(text,new LinearLayout.LayoutParams(0,-2,1));return row;
            }
        };
        list.setAdapter(adapter);
        search.addTextChangedListener(new TextWatcher(){
            public void onTextChanged(CharSequence s,int start,int before,int count){
                String q=s.toString().trim().toLowerCase(Locale.ROOT);visible.clear();
                for(Option o:all)if(o.title().toLowerCase(Locale.ROOT).contains(q))visible.add(o);
                adapter.notifyDataSetChanged();
            }
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void afterTextChanged(Editable e){}
        });
        AlertDialog dialog=new BrandDialog(a).setTitle(drafts?"Borradores":"Mis stickers").setView(body).setNegativeButton("Cancelar",null).show();
        list.setOnItemClickListener((l,v,i,id)->{
            Option o=visible.get(i);dialog.dismiss();
            if(drafts){
                Intent intent=new Intent(a,o.draft().text()?TextEditorActivity.class:EditorActivity.class).putExtra("draft_id",o.draft().id()).putExtra(MontageAssets.PICK,true);
                a.startActivityForResult(intent,request);
            }else new BrandDialog(a).setTitle(o.title()).setItems(new String[]{"Agregar al montaje","Editar una copia"},(d,which)->{
                if(which==0)use.accept(o.sticker());
                else a.startActivityForResult(new Intent(a,EditorActivity.class).putExtra("single_id",o.sticker().id()).putExtra("name",o.title()).putExtra(MontageAssets.PICK,true),request);
            }).setNegativeButton("Cancelar",null).show();
        });
    }
}
