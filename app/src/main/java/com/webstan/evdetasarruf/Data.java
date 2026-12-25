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
    private final Context context;
    Data(Context c){context=c.getApplicationContext();prefs=c.getSharedPreferences("local_watchlist",Context.MODE_PRIVATE);}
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
        try{item.put("sources",p.optJSONArray("sources"));}catch(Exception ignored){}
        for(String field:new String[]{"barcode","photo","catalogSource","communityPrices","communityChecked","communityError","communityDiscounts"})if(!item.has(field)&&p.has(field))set(item,field,p.opt(field));
        if(!item.optString("barcode").equals(p.optString("barcode")))for(String field:new String[]{"communityPrices","communityChecked","communityError","communityDiscounts","catalogSource"})item.remove(field); out.put(item);found=true;
    }else out.put(p);}if(!found)out.put(item);save(out);}}
    boolean addBatch(List<JSONObject> items){
        synchronized(Data.class){
          JSONArray current=load();Set<String> ids=new HashSet<>(),codes=new HashSet<>();
          for(int i=0;i<current.length();i++){JSONObject x=current.optJSONObject(i);if(x!=null){ids.add(x.optString("id"));String b=x.optString("barcode");if(ProductMatch.validCode(b))codes.add(b);}}
          for(JSONObject item:items){String id=item.optString("id"),code=item.optString("barcode");if(id.isEmpty()||!ids.add(id)||(!code.isEmpty()&&(!ProductMatch.validCode(code)||!codes.add(code))))return false;current.put(item);}
          return prefs.edit().putString("items",current.toString()).commit();
        }
    }
    void delete(String id){synchronized(Data.class){JSONArray old=load(),out=new JSONArray();for(int i=0;i<old.length();i++)if(!old.optJSONObject(i).optString("id").equals(id))out.put(old.optJSONObject(i));else{
        String photo=old.optJSONObject(i).optString("photo");
        if(photo.matches("[0-9a-f-]{36}\\.img"))new java.io.File(new java.io.File(context.getFilesDir(),"photos"),photo).delete();
      }save(out);}}
    JSONObject find(String id){
      JSONArray items=load();for(int i=0;i<items.length();i++){JSONObject p=items.optJSONObject(i);if(p!=null&&id.equals(p.optString("id")))return p;}return null;
    }
    JSONObject sourceOwner(String url){
      JSONArray items=load();for(int i=0;i<items.length();i++){JSONObject p=items.optJSONObject(i);if(p==null)continue;JSONArray a=p.optJSONArray("sources");if(a==null)continue;
        for(int j=0;j<a.length();j++)if(url.equals(a.optJSONObject(j).optString("url")))return p;
      }return null;
    }
    String createFromLink(String url,String name){
      if(PriceReader.validUrl(url)==null)throw new IllegalArgumentException("Geçersiz adres");
      synchronized(Data.class){
        JSONObject existing=sourceOwner(url);if(existing!=null)return existing.optString("id");
        String id=id();String label=name.trim();boolean auto=label.isEmpty();
        if(auto)label=java.net.URI.create(url).getHost().replaceFirst("^www\\.","");
        JSONArray sources=new JSONArray().put(object("id",id(),"url",url,"history",new JSONArray()));
        JSONArray all=load();all.put(object("id",id,"name",label,"autoName",auto,"category","Diğer","brand","","size","","barcode","","target",0,"sources",sources));
        save(all);return id;
      }
    }
    void addSource(String itemId,String url){
      synchronized(Data.class){if(PriceReader.validUrl(url)==null||sourceOwner(url)!=null)return;JSONArray list=load();for(int i=0;i<list.length();i++){JSONObject p=list.optJSONObject(i);if(!p.optString("id").equals(itemId))continue;JSONArray s=p.optJSONArray("sources");if(s==null)s=new JSONArray();
          for(int j=0;j<s.length();j++)if(url.equals(s.optJSONObject(j).optString("url")))return;
          s.put(object("id",id(),"url",url,"history",new JSONArray()));set(p,"sources",s);save(list);return;}}
    }
    void removeSource(String itemId,String sid){
      synchronized(Data.class){JSONArray list=load();for(int i=0;i<list.length();i++){JSONObject p=list.optJSONObject(i);if(!p.optString("id").equals(itemId))continue;JSONArray old=p.optJSONArray("sources"),s=new JSONArray();if(old!=null)for(int j=0;j<old.length();j++)if(!sid.equals(old.optJSONObject(j).optString("id")))s.put(old.optJSONObject(j));set(p,"sources",s);save(list);return;}}
    }
    static void set(JSONObject o,String k,Object v){try{o.put(k,v);}catch(Exception ignored){}}
    static final class Alert {
      final String itemId,name,url,text; Alert(String i,String n,String u,String t){itemId=i;name=n;url=u;text=t;}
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
            String known=item.optString("barcode"),code=quote.gtin;
            if(ProductMatch.validCode(known)&&ProductMatch.validCode(code)&&!ProductMatch.sameCode(known,code)){
                set(s,"error","Barkod farklı: aynı ürün doğrulanamadı");save(list);return null;
            }
            if(ProductMatch.validCode(code)){
                set(s,"barcode",code);
                // Learn the identity only from the primary link, never from a name-only cross-store match.
                if(j==0&&!ProductMatch.validCode(known)){
                    set(item,"barcode",code);
                    for(String field:new String[]{"communityPrices","communityChecked","communityError","communityDiscounts"})item.remove(field);
                }
            }
            if(j==0&&item.optBoolean("autoName")&&!quote.title.trim().isEmpty()){
                set(item,"name",quote.title.trim());set(item,"autoName",false);
            }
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
            if(targetHit||discount)return new Alert(itemId,item.optString("name"),s.optString("url"),money(p)+(targetHit?" · hedef fiyata ulaştı":" · %"+String.format(Locale.forLanguageTag("tr-TR"),"%.1f",drop)+" düştü"));
            return null;
          }
        }
        return null;
      }
    }
    List<Alert> updateCommunity(String itemId,String barcode,JSONArray result,String error){
      synchronized(Data.class){
        JSONArray list=load();List<Alert> alerts=new ArrayList<>();
        for(int i=0;i<list.length();i++){
          JSONObject p=list.optJSONObject(i);
          if(!itemId.equals(p.optString("id"))||!barcode.equals(p.optString("barcode")))continue;
          set(p,"communityChecked",System.currentTimeMillis());set(p,"communityError",error);
          if(result!=null){
            JSONArray prior=p.optJSONArray("communityPrices");if(prior==null)prior=new JSONArray();
            // Compare recent exact-barcode observations with their own prior value or a fresh linked-shop price.
            double linked=Double.MAX_VALUE;
            JSONArray sources=p.optJSONArray("sources");
            if(sources!=null)for(int k=0;k<sources.length();k++){
                JSONObject src=sources.optJSONObject(k);
                if(src!=null&&src.optDouble("price",0)>0&&src.optString("error").isEmpty()&&System.currentTimeMillis()-src.optLong("success")<=48*3600000L)linked=Math.min(linked,src.optDouble("price"));
            }
            for(int j=0;j<result.length();j++){
                JSONObject current=result.optJSONObject(j);double price=current.optDouble("price",0);
                if(current.optString("date").compareTo(CommunityPrices.ymd(System.currentTimeMillis()-7L*24*3600000))<0)continue;
                JSONObject previous=null;
                for(int k=0;k<prior.length();k++){
                    JSONObject old=prior.optJSONObject(k);
                    if(old.optLong("location")==current.optLong("location")){previous=old;break;}
                }
                if(previous!=null&&current.optString("date").compareTo(previous.optString("date"))<=0)continue;
                double oldPrice=previous==null?0:previous.optDouble("price",0),target=p.optDouble("target",0);
                boolean ownDrop=oldPrice>0&&price<oldPrice&&(oldPrice-price)/oldPrice*100>=threshold();
                boolean cheaper=linked<Double.MAX_VALUE&&price<linked&&(linked-price)/linked*100>=threshold()&&(previous==null||price<oldPrice-0.009);
                boolean targetHit=target>0&&price<=target&&(previous==null||oldPrice>target);
                if(ownDrop||cheaper||targetHit)alerts.add(new Alert(itemId,p.optString("name"),"community:"+current.optLong("location"),money(price)+" · "+current.optString("store")+" · açık fiyat gözlemi ("+current.optString("date")+")"));
            }
            set(p,"communityPrices",result);
          }
          save(list);break;
        }
        return alerts;
      }
    }
    static String money(double value){return String.format(Locale.forLanguageTag("tr-TR"),"%,.2f TL",value);}
}
