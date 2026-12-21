package com.webstan.evdetasarruf;

import org.json.*;
import java.text.SimpleDateFormat;
import java.util.*;

final class CommunityPrices {
    static String ymd(long millis){return new SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(new Date(millis));}
    static JSONArray fetch(String barcode) throws Exception {
        if(!ProductMatch.validCode(barcode))return new JSONArray();
        String min=ymd(System.currentTimeMillis()-30L*24*3600000);
        String url="https://prices.openfoodfacts.org/api/v1/prices?product_code="+barcode+"&currency=TRY&location__osm_address_country_code=tr&date__gte="+min+"&duplicate_of__isnull=true&kind=COMMUNITY&order_by=-date&size=100";
        JSONObject result=OpenCatalog.json(url);
        return filter(result,barcode,min,ymd(System.currentTimeMillis()));
    }
    static JSONArray filter(JSONObject payload,String barcode,String minimum,String maximum){
        JSONArray list=payload.optJSONArray("items");
        if(list==null)list=payload.optJSONArray("results");
        JSONArray out=new JSONArray();
        if(list==null)return out;
        // Preserve distinct stores: only latest observation per location, never compare unrelated branches.
        Map<Long,JSONObject> latest=new LinkedHashMap<>();
        for(int i=0;i<list.length();i++){
            JSONObject obj=list.optJSONObject(i);if(obj==null)continue;
            if(!barcode.equals(obj.optString("product_code"))||!"TRY".equals(obj.optString("currency"))||!"PRODUCT".equals(obj.optString("type")))continue;
            if(!obj.isNull("duplicate_of"))continue;
            String date=OpenCatalog.string(obj,"date");
            if(!date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")||date.compareTo(minimum)<0||date.compareTo(maximum)>0)continue;
            JSONObject loc=obj.optJSONObject("location");if(loc==null||!"tr".equalsIgnoreCase(loc.optString("osm_address_country_code")))continue;
            double price=obj.optDouble("price",0);long id=obj.optLong("id",0),location=obj.optLong("location_id",0);
            if(price<=0||price>=10000000||Double.isNaN(price)||Double.isInfinite(price)||id<=0||location<=0)continue;
            String pricePer=OpenCatalog.string(obj,"price_per");if(!pricePer.isEmpty()&&!"UNIT".equals(pricePer))continue;
            String condition=OpenCatalog.string(obj,"discount_type");
            if(!condition.isEmpty()&&!"SALE".equals(condition)&&!"SEASONAL".equals(condition))continue;
            String name=OpenCatalog.string(loc,"osm_name");if(name.isEmpty())name=OpenCatalog.string(loc,"osm_brand");if(name.isEmpty())name="Mağaza #"+location;
            String city=OpenCatalog.string(loc,"osm_address_city");
            JSONObject prior=latest.get(location);
            if(prior!=null&&date.compareTo(prior.optString("date"))<=0)continue;
            try{
              JSONObject p=new JSONObject();p.put("id",id);p.put("location",location);p.put("price",price);p.put("date",date);p.put("store",name);p.put("city",city);p.put("discounted",obj.optBoolean("price_is_discounted",false));
              latest.put(location,p);
            }catch(JSONException ignored){}
        }
        List<JSONObject> sorted=new ArrayList<>(latest.values());sorted.sort(Comparator.comparingDouble(p->p.optDouble("price",Double.MAX_VALUE)));
        for(JSONObject p:sorted)out.put(p);
        return out;
    }
}
