package com.webstan.evdetasarruf;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.util.*;

final class Data {
    static final String[] CATEGORIES={"Bebek ve çocuk","Çamaşır ve temizlik","Kişisel bakım","Meyve ve sebze","Süt ve kahvaltılık","Et, tavuk ve balık","Bakliyat ve kuru gıda","İçecek","Atıştırmalık","Ev ve mutfak","Pil ve elektrik","Evcil hayvan","Diğer"};
    static final String[][] OPTIONS={
        {"Bebek maması","Bebek bezi","Islak mendil","Bebek şampuanı"},
        {"Çamaşır deterjanı","Yumuşatıcı","Bulaşık deterjanı","Yüzey temizleyici","Çamaşır suyu","Bulaşık tableti"},
        {"Diş macunu","Şampuan","Sabun","Tuvalet kâğıdı","Deodorant"},
        {"Domates","Salatalık","Patates","Soğan","Elma","Muz","Portakal","Yeşillik"},
        {"Süt","Yoğurt","Peynir","Yumurta","Tereyağı","Zeytin"},
        {"Tavuk","Kıyma","Balık","Kuşbaşı"},
        {"Pirinç","Bulgur","Makarna","Mercimek","Nohut","Un","Şeker","Sıvı yağ"},
        {"Su","Çay","Kahve","Maden suyu"},
        {"Bisküvi","Çikolata","Kuruyemiş"},
        {"Kâğıt havlu","Çöp poşeti","Alüminyum folyo","Streç film"},
        {"AA pil","AAA pil","Düğme pil","Ampul"},
        {"Kedi maması","Köpek maması","Kedi kumu"},
        {"Diğer ürün"}
    };
    private final SharedPreferences prefs;
    Data(Context c){prefs=c.getSharedPreferences("local_watchlist",Context.MODE_PRIVATE);}
    synchronized static JSONObject object(Object... fields){
        JSONObject o=new JSONObject();try{for(int i=0;i<fields.length;i+=2)o.put((String)fields[i],fields[i+1]);}catch(JSONException ex){throw new IllegalArgumentException(ex);}return o;
    }
    static String id(){return UUID.randomUUID().toString();}
    JSONArray load(){synchronized(Data.class){try{return new JSONArray(prefs.getString("items","[]"));}catch(Exception e){return new JSONArray();}}}
    private void save(JSONArray arr){prefs.edit().putString("items",arr.toString()).commit();}
    boolean enabled(){return prefs.getBoolean("enabled",true);}
    void enabled(boolean b){prefs.edit().putBoolean("enabled",b).apply();}
    double threshold(){return prefs.getFloat("threshold",5f);}
    void threshold(double p){prefs.edit().putFloat("threshold",(float)p).apply();}
    long lastRun(){return prefs.getLong("lastRun",0L);}
    void done(){prefs.edit().putLong("lastRun",System.currentTimeMillis()).apply();}
    void put(JSONObject item){synchronized(Data.class){JSONArray old=load(),out=new JSONArray();boolean found=false;for(int i=0;i<old.length();i++){JSONObject p=old.optJSONObject(i);if(p.optString("id").equals(item.optString("id"))){
        // Preserve any prices collected while the edit dialog was open.
        try{item.put("sources",p.optJSONArray("sources"));}catch(Exception ignored){} out.put(item);found=true;
    }else out.put(p);}if(!found)out.put(item);save(out);}}
    void delete(String id){synchronized(Data.class){JSONArray old=load(),out=new JSONArray();for(int i=0;i<old.length();i++)if(!old.optJSONObject(i).optString("id").equals(id))out.put(old.optJSONObject(i));save(out);}}
    void addSource(String itemId,String url){
      synchronized(Data.class){JSONArray list=load();for(int i=0;i<list.length();i++){JSONObject p=list.optJSONObject(i);if(!p.optString("id").equals(itemId))continue;JSONArray s=p.optJSONArray("sources");if(s==null)s=new JSONArray();
          for(int j=0;j<s.length();j++)if(url.equals(s.optJSONObject(j).optString("url")))return;
          s.put(object("id",id(),"url",url,"history",new JSONArray()));set(p,"sources",s);save(list);return;}}
    }
    void removeSource(String itemId,String sid){
      synchronized(Data.class){JSONArray list=load();for(int i=0;i<list.length();i++){JSONObject p=list.optJSONObject(i);if(!p.optString("id").equals(itemId))continue;JSONArray old=p.optJSONArray("sources"),s=new JSONArray();if(old!=null)for(int j=0;j<old.length();j++)if(!sid.equals(old.optJSONObject(j).optString("id")))s.put(old.optJSONObject(j));set(p,"sources",s);save(list);return;}}
    }
    static void set(JSONObject o,String k,Object v){try{o.put(k,v);}catch(Exception ignored){}}
    static final class Alert {
      final String name,url,text; Alert(String n,String u,String t){name=n;url=u;text=t;}
    }
    Alert result(String itemId,String sid,PriceReader.Quote quote,String error){
      synchronized(Data.class){
        JSONArray list=load();
        for(int i=0;i<list.length();i++){
          JSONObject item=list.optJSONObject(i);
          if(!itemId.equals(item.optString("id")))continue;
          JSONArray sources=item.optJSONArray("sources");if(sources==null)return null;
          for(int j=0;j<sources.length();j++){
            JSONObject s=sources.optJSONObject(j);if(!sid.equals(s.optString("id")))continue;
            long now=System.currentTimeMillis();
            set(s,"checked",now);
            if(quote==null){set(s,"error",error);save(list);return null;}
            double prev=s.optDouble("price",0),p=quote.price,target=item.optDouble("target",0);
            long prevTime=s.optLong("success",0);
            double drop=prev>0?(prev-p)/prev*100:0;
            boolean targetHit=target>0&&p<=target&&(prev<=0||prev>target);
            boolean discount=prev>0&&p<prev&&drop>=threshold();
            set(s,"previous",prev);set(s,"price",p);set(s,"title",quote.title);set(s,"success",now);set(s,"error","");
            // Preserve latest observed discount until a changed price supersedes it.
            if(prev<=0||Math.abs(p-prev)>0.009)set(s,"discount",Math.max(0,drop));
            JSONArray h=s.optJSONArray("history"),newH=new JSONArray();
            if(h!=null) for(int k=Math.max(0,h.length()-89);k<h.length();k++)newH.put(h.opt(k));
            if(prevTime==0||now-prevTime>=12*3600000L||Math.abs(prev-p)>0.009)newH.put(object("date",now,"price",p));
            set(s,"history",newH);save(list);
            if(targetHit||discount)return new Alert(item.optString("name"),s.optString("url"),money(p)+(targetHit?" · hedef fiyata ulaştı":" · %"+String.format(Locale.forLanguageTag("tr-TR"),"%.1f",drop)+" düştü"));
            return null;
          }
        }
        return null;
      }
    }
    static String money(double value){return String.format(Locale.forLanguageTag("tr-TR"),"%,.2f TL",value);}
}
