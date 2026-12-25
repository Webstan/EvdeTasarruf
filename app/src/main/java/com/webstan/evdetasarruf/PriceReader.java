package com.webstan.evdetasarruf;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.json.*;
import java.net.URI;
import java.util.*;

public final class PriceReader {
    static final class Quote {
        final double price; final String title,gtin;
        Quote(double p,String t){this(p,t,"");}
        Quote(double p,String t,String g){price=p;title=t;gtin=g;}
    }
    static String validUrl(String s) {
        try {
            URI u = URI.create(s.trim());
            if (!"https".equalsIgnoreCase(u.getScheme()) || u.getHost()==null || u.getUserInfo()!=null ||
                u.getHost().equalsIgnoreCase("localhost") || !u.getHost().contains(".")) return null;
            return u.toString();
        } catch(Exception ex){return null;}
    }
    static Quote fetch(String url) throws Exception {
        if(validUrl(url)==null) throw new IllegalArgumentException("Geçersiz HTTPS adresi");
        Document doc=Jsoup.connect(url).userAgent("EvdeTasarruf/0.4 (personal price monitoring)")
            .timeout(12000).maxBodySize(3000000).followRedirects(true).get();
        if(!doc.location().startsWith("https://")) throw new Exception("Güvenli bağlantı gerekli");
        return parse(doc);
    }
    static Quote parse(Document doc) throws Exception {
        List<Quote> quotes=new ArrayList<>();
        List<JSONObject> products=new ArrayList<>();
        for(Element s:doc.select("script[type=application/ld+json]")){
            try { walk(new JSONTokener(s.data()).nextValue(),products,0); } catch(Exception ignored){}
        }
        for(JSONObject product:products)offer(product.opt("offers"),product.optString("name"),gtin(product),quotes);
        if(!quotes.isEmpty()) {
            Quote q=quotes.get(0);
            for(Quote other:quotes) if(Math.abs(q.price-other.price)>0.009 || !q.title.equalsIgnoreCase(other.title) || (!q.gtin.isEmpty() && !other.gtin.isEmpty() && !ProductMatch.sameCode(q.gtin,other.gtin)))
                throw new Exception("Birden fazla ürün/fiyat; eşleşme belirsiz");
            return q;
        }
        // Do not fall back to a possibly stale meta price if structured offers are explicitly unavailable.
        for(JSONObject product:products)if(product.has("offers"))throw new Exception("Tek, stokta ve TL cinsinden doğrulanmış ürün fiyatı bulunamadı");
        String amount=meta(doc,"product:price:amount","og:price:amount");
        String currency=meta(doc,"product:price:currency","og:price:currency");
        if(amount.isEmpty()) {
            Element p=doc.selectFirst("meta[itemprop=price]");
            Element c=doc.selectFirst("meta[itemprop=priceCurrency]");
            if(p!=null&&c!=null){amount=p.attr("content");currency=c.attr("content");}
        }
        if(!tl(currency)) throw new Exception("Doğrulanmış TL fiyatı bulunamadı");
        Double p=parseNumber(amount);
        if(p==null) throw new Exception("Fiyat okunamadı");
        String title=meta(doc,"og:title"); if(title.isEmpty()) title=doc.title();
        String code=products.size()==1?gtin(products.get(0)):"";
        return new Quote(p,title,code);
    }
    static void walk(Object node,List<JSONObject> out,int depth) {
        if(depth>14) return;
        if(node instanceof JSONArray) {
            JSONArray a=(JSONArray)node; for(int i=0;i<a.length();i++) walk(a.opt(i),out,depth+1);
        } else if(node instanceof JSONObject) {
            JSONObject o=(JSONObject)node;
            if(type(o,"Product") && !o.optString("name").trim().isEmpty()) {
                out.add(o);
            } else {
                // Search only known JSON-LD graph containers; never arbitrary recommended products.
                walk(o.opt("@graph"),out,depth+1);
                walk(o.opt("mainEntity"),out,depth+1);
            }
        }
    }
    static void offer(Object node,String title,String code,List<Quote> out) {
        if(node instanceof JSONArray){JSONArray a=(JSONArray)node;for(int i=0;i<a.length();i++)offer(a.opt(i),title,code,out);return;}
        if(!(node instanceof JSONObject))return;
        JSONObject o=(JSONObject)node;
        if(type(o,"AggregateOffer"))return; // ambiguous variant/seller low-price
        if(!type(o,"Offer"))return;
        String availability=o.optString("availability").toLowerCase(Locale.ROOT);
        if(availability.contains("outofstock")||availability.contains("soldout")||availability.contains("discontinued")||availability.contains("preorder")||availability.contains("backorder"))return;
        if(!tl(o.optString("priceCurrency")))return;
        Double price=parseNumber(o.optString("price"));
        if(price!=null)out.add(new Quote(price,title,code));
    }
    static String gtin(JSONObject product){
        String result="";
        for(String key:new String[]{"gtin13","gtin14","gtin12","gtin8","gtin"}){
            String code=product.optString(key,"").trim();
            if(!ProductMatch.validCode(code))continue;
            if(!result.isEmpty()&&!ProductMatch.sameCode(code,result))return "";
            if(result.isEmpty()||code.length()<result.length())result=code;
        }
        return result;
    }
    static boolean type(JSONObject o,String expected){
        Object t=o.opt("@type"); if(t instanceof String) return expected.equals(t)||((String)t).endsWith("/"+expected);
        if(t instanceof JSONArray){JSONArray a=(JSONArray)t;for(int i=0;i<a.length();i++)if(expected.equals(a.optString(i))||a.optString(i).endsWith("/"+expected))return true;}
        return false;
    }
    static String meta(Document d,String... keys){
        for(String key:keys)for(Element e:d.select("meta[property],meta[name]"))if(key.equalsIgnoreCase(e.attr("property"))||key.equalsIgnoreCase(e.attr("name")))return e.attr("content").trim();
        return "";
    }
    static boolean tl(String s){return "TRY".equalsIgnoreCase(s.trim())||"TL".equalsIgnoreCase(s.trim())||"₺".equals(s.trim());}
    static Double parseNumber(String raw){
        if(raw==null)return null;
        String s=raw.trim().replace("₺","").replace("TRY","").replace("TL","").replace("\u00a0","").replace(" ","");
        if(!s.matches("[0-9]+([.,][0-9]+)*"))return null;
        if(s.contains(",")&&s.contains(".")){
            if(s.matches("[0-9]{1,3}(\\.[0-9]{3})+,[0-9]{1,2}"))s=s.replace(".","").replace(',','.');
            else if(s.matches("[0-9]{1,3}(,[0-9]{3})+\\.[0-9]{1,2}"))s=s.replace(",","");
            else return null;
        }
        else if(s.contains(",")){if(s.indexOf(',')!=s.lastIndexOf(',')||s.length()-s.lastIndexOf(',')>3)return null;s=s.replace(',','.');}
        else if(s.indexOf('.')!=s.lastIndexOf('.')||(s.contains(".")&&s.length()-s.lastIndexOf('.')>3))return null;
        try {double p=Double.parseDouble(s);return Double.isFinite(p)&&p>0&&p<10000000?p:null;}catch(Exception e){return null;}
    }
}
