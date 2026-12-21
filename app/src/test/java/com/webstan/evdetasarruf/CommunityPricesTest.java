package com.webstan.evdetasarruf;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class CommunityPricesTest {
 static JSONObject quote(long id,long shop,String day,double price,String currency,String country,String code)throws Exception{
   return new JSONObject().put("id",id).put("type","PRODUCT").put("kind","COMMUNITY").put("location_id",shop).put("product_code",code)
    .put("price_per","UNIT").put("date",day).put("price",price).put("currency",currency).put("location",new JSONObject().put("osm_address_country_code",country).put("osm_name","Market"));
 }
 @Test public void exactRecentTurkishPackPricesOnly()throws Exception{
   String code="3017620422003";JSONArray a=new JSONArray();
   a.put(quote(1,1,"2026-12-19",120,"TRY","tr",code));
   a.put(quote(2,1,"2026-12-18",110,"TRY","tr",code));
   a.put(quote(3,2,"2026-12-17",100,"TRY","tr",code));
   a.put(quote(4,3,"2026-12-17",1,"EUR","tr",code));
   a.put(quote(5,4,"2026-12-17",1,"TRY","fr",code));
   a.put(quote(6,5,"2026-10-01",1,"TRY","tr",code));
   a.put(quote(7,6,"2026-12-17",1,"TRY","tr","96385074"));
   a.put(quote(8,7,"2026-12-17",1,"TRY","tr",code).put("duplicate_of",1));
   a.put(quote(9,8,"2026-12-17",1,"TRY","tr",code).put("price_per","KILOGRAM"));
   JSONArray result=CommunityPrices.filter(new JSONObject().put("items",a),code,"2026-11-21","2026-12-21");
   assertEquals(2,result.length());assertEquals(100,result.getJSONObject(0).getDouble("price"),0.001);assertEquals(120,result.getJSONObject(1).getDouble("price"),0.001);
 }
}
