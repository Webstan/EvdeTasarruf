package com.webstan.evdetasarruf;

import android.content.*;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.*;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;

@RunWith(AndroidJUnit4.class)
public class LinkTrackingTest {
    Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
    void clear(){ctx.getSharedPreferences("local_watchlist",Context.MODE_PRIVATE).edit().clear().commit();}
    @Test public void linkFirstAndDropNotifications() throws Exception {
        clear();Data data=new Data(ctx);
        try {
            String id=data.createFromLink("https://example.com/product","");assertEquals(id,data.createFromLink("https://example.com/product",""));
            JSONObject p=data.find(id);assertEquals(1,data.load().length());assertTrue(p.optBoolean("autoName"));
            String sid=p.getJSONArray("sources").getJSONObject(0).getString("id");
            assertNull(data.result(id,sid,new PriceReader.Quote(100,"Deterjan 4 kg","3017620422003"),""));
            p=data.find(id);assertEquals("Deterjan 4 kg",p.getString("name"));assertEquals("3017620422003",p.getString("barcode"));
            assertNotNull(data.result(id,sid,new PriceReader.Quote(94,"Deterjan 4 kg","3017620422003"),""));
            assertNull(data.result(id,sid,new PriceReader.Quote(94,"Deterjan 4 kg","3017620422003"),""));
            // Wrong product must never cause a false price drop.
            assertNull(data.result(id,sid,new PriceReader.Quote(20,"Farklı ürün","96385074"),""));
            JSONObject source=data.find(id).getJSONArray("sources").getJSONObject(0);
            assertEquals(94,source.getDouble("price"),0.001);assertTrue(source.getString("error").contains("Barkod"));
            data.result(id,sid,new PriceReader.Quote(94,"Deterjan 4 kg","3017620422003"),"");
            JSONArray observation=new JSONArray().put(Data.object("id",1,"location",10,"price",80d,"date",CommunityPrices.ymd(System.currentTimeMillis()),"store","Market"));
            assertEquals(1,data.updateCommunity(id,"3017620422003",observation,"").size());
            assertEquals(0,data.updateCommunity(id,"3017620422003",observation,"").size());
            // Editing product information must not discard existing URLs or history.
            p=data.find(id);Data.set(p,"name","Deterjan");data.put(p);
            assertEquals(1,data.find(id).getJSONArray("sources").length());
            try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
                onView(withText("+ Ürün bağlantısı ekle")).check(matches(isDisplayed())).perform(click());
                onView(withId(android.R.id.button1)).check(matches(isDisplayed()));
            }
        } finally {clear();}
    }
    @Test public void legacyRecordKeepsIdentityAndUrl() throws Exception {
        clear();Data data=new Data(ctx);
        try{
            String id=Data.id();JSONArray sources=new JSONArray().put(Data.object("id",Data.id(),"url","https://example.com/old","price",99.0,"history",new JSONArray()));
            data.put(Data.object("id",id,"name","Eski ürün","photo","legacy.img","category","Bebek ve çocuk","sources",sources));
            JSONObject legacy=data.find(id);assertEquals("Eski ürün",legacy.getString("name"));
            assertEquals(99.0,legacy.getJSONArray("sources").getJSONObject(0).getDouble("price"),0.001);
            try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
                onView(withText("Eski ürün")).check(matches(isDisplayed()));
            }
        }finally{clear();}
    }
}
