package com.webstan.evdetasarruf;

import java.util.*;
import org.json.*;

/** A model output is an untrusted suggestion, never an authoritative product or GTIN. */
final class AiSuggestions {
    static final int LIMIT=10;
    static final String PROMPT="Fotoğraftaki her farklı ambalajlı ürünü ayrı satırda belirt. Sadece şu beş alanı | ile ayır: Marka | Ürün adı | Çeşit | Ambalaj miktarı | Kategori. "+
      "Ambalaj bilgilerini fotoğraftan oku. Belirsiz alan için ? yaz, tahmin etme. Barkod üretme, fiyat yazma. En fazla 10 farklı ürün. Başlık, kod bloğu veya açıklama yazma. "+
      "Kategoriyi şu listeden seç: Bebek ve çocuk; Çamaşır ve temizlik; Kişisel bakım; Meyve ve sebze; Süt ve kahvaltılık; Et, tavuk ve balık; Bakliyat ve kuru gıda; İçecek; Atıştırmalık; Ev ve mutfak; Pil ve elektrik; Evcil hayvan; Diğer.";
    static String clean(String s){
        if(s==null)return "";
        s=s.trim().replace("**","").replace("`","").replaceAll("^[\\-•*\\s]+","").trim();
        String lower=s.toLowerCase(Locale.ROOT);
        if(lower.equals("?")||lower.equals("null")||lower.equals("bilinmiyor")||lower.equals("belirsiz")||lower.equals("n/a")||lower.equals("okunamadı")||lower.equals("unknown")||lower.equals("-"))return "";
        return s.length()<=130?s:s.substring(0,130).trim();
    }
    static String category(String s){
        s=clean(s);
        for(String c:Data.CATEGORIES)if(c.equalsIgnoreCase(s))return c;
        String lower=s.toLowerCase(Locale.forLanguageTag("tr"));
        if(lower.contains("deterjan")||lower.contains("temizlik")||lower.contains("çamaşır"))return "Çamaşır ve temizlik";
        return "Diğer";
    }
    static JSONArray parse(String raw){
        JSONArray out=new JSONArray();
        if(raw==null)return out;
        String[] lines=raw.substring(0,Math.min(raw.length(),12000)).split("\\r?\\n");
        Set<String> seen=new HashSet<>();
        for(String line:lines){
            if(out.length()>=LIMIT)break;
            String[] a=line.replaceFirst("^\\s*(?:[-*•]|\\d+[.)])\\s*","").split("\\|",-1);
            if(a.length==7&&a[0].trim().isEmpty()&&a[6].trim().isEmpty())a=Arrays.copyOfRange(a,1,6);
            else if(a.length==6&&a[5].trim().isEmpty())a=Arrays.copyOf(a,5);
            if(a.length!=5)continue;
            String brand=clean(a[0]),name=clean(a[1]),variant=clean(a[2]),size=clean(a[3]),cat=clean(a[4]);
            if(name.isEmpty()||name.equalsIgnoreCase("ürün adı")||brand.equalsIgnoreCase("marka")||name.matches("[-: ]+"))continue;
            if(!variant.isEmpty()&&!name.toLowerCase(Locale.ROOT).contains(variant.toLowerCase(Locale.ROOT)))name=name+" "+variant;
            String key=(brand+"|"+name+"|"+size).toLowerCase(Locale.forLanguageTag("tr"));
            if(!seen.add(key))continue;
            JSONObject product=new JSONObject();
            try{
                product.put("brand",brand).put("name",name).put("size",size).put("category",category(cat));
                out.put(product);
            }catch(JSONException ignored){}
        }
        return out;
    }
}
