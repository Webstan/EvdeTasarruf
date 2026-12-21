package com.webstan.evdetasarruf;

import org.json.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.jsoup.Jsoup;

final class OpenCatalog {
    private static final String UA="EvdeTasarruf/0.2.0 (https://github.com/Webstan/EvdeTasarruf)";
    private static final String FIELDS="code,product_name,product_name_tr,brands,quantity,image_front_small_url,image_small_url";
    static final class Candidate {
        final String name,brand,quantity,barcode,image;
        Candidate(String n,String b,String q,String c,String i){name=n;brand=b;quantity=q;barcode=c;image=i;}
        String label(){return name+(brand.isEmpty()?"":" · "+brand)+(quantity.isEmpty()?"":" · "+quantity)+"\n"+barcode;}
    }
    static String encode(String s) throws Exception{return URLEncoder.encode(s,"UTF-8");}
    static JSONObject json(String url) throws Exception {
        String body=Jsoup.connect(url).userAgent(UA).ignoreContentType(true).timeout(12000).maxBodySize(2_000_000)
          .followRedirects(true).execute().body();
        return new JSONObject(body);
    }
    static String string(JSONObject o,String key){
        if(o==null||o.isNull(key))return "";
        return o.optString(key,"").trim();
    }
    static Candidate candidate(JSONObject p) {
        String name=string(p,"product_name_tr");if(name.isEmpty())name=string(p,"product_name");
        String code=string(p,"code");
        if(name.isEmpty()||!ProductMatch.validCode(code))return null;
        String image=string(p,"image_front_small_url");if(image.isEmpty())image=string(p,"image_small_url");
        if(!image.startsWith("https://images.openfoodfacts.org/"))image="";
        return new Candidate(name,string(p,"brands"),string(p,"quantity"),code,image);
    }
    static List<Candidate> barcode(String code) throws Exception {
        if(!ProductMatch.validCode(code))throw new IllegalArgumentException("Geçersiz barkod");
        String url="https://world.openfoodfacts.org/api/v2/product/"+code+"?product_type=all&cc=tr&lc=tr&fields="+FIELDS;
        try {
          JSONObject response=json(url);
          Candidate c=candidate(response.optJSONObject("product"));
          if(c!=null&&c.barcode.equals(code))return Collections.singletonList(c);
          return Collections.emptyList();
        }catch(org.jsoup.HttpStatusException e){if(e.getStatusCode()==404)return Collections.emptyList();throw e;}
    }
    static List<Candidate> search(String query,String category) throws Exception {
        if(query.trim().length()<3)throw new IllegalArgumentException("Ürün adını daha ayrıntılı yaz");
        String host="world.openfoodfacts.org";
        if(category.equals("Kişisel bakım"))host="world.openbeautyfacts.org";
        else if(category.equals("Çamaşır ve temizlik")||category.equals("Pil ve elektrik")||category.equals("Ev ve mutfak"))host="world.openproductsfacts.org";
        else if(category.equals("Evcil hayvan"))host="world.openpetfoodfacts.org";
        String url="https://"+host+"/cgi/search.pl?search_simple=1&action=process&json=1&page_size=8&search_terms="+encode(query)+"&fields="+FIELDS;
        JSONArray products=json(url).optJSONArray("products");
        List<Candidate> list=new ArrayList<>();
        if(products!=null)for(int i=0;i<Math.min(8,products.length());i++){
            Candidate c=candidate(products.optJSONObject(i));if(c!=null)list.add(c);
        }
        return list;
    }
    static byte[] thumbnail(String url) throws Exception {
        if(!url.startsWith("https://images.openfoodfacts.org/"))return null;
        return Jsoup.connect(url).userAgent(UA).ignoreContentType(true).timeout(7000).maxBodySize(512000).execute().bodyAsBytes();
    }
}
