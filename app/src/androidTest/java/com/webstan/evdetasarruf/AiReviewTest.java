package com.webstan.evdetasarruf;
import android.content.*;
import android.graphics.*;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.json.*;
import java.io.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static androidx.test.espresso.action.ViewActions.click;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class AiReviewTest {
 @Test public void reviewedProductsPersistAsSeparateItems()throws Exception{
   Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
   ctx.getSharedPreferences("local_watchlist",Context.MODE_PRIVATE).edit().clear().commit();
   File dir=new File(ctx.getCacheDir(),"captures");dir.mkdirs();
   File pic=File.createTempFile("ai-photo-",".jpg",dir);
   Bitmap bmp=Bitmap.createBitmap(32,32,Bitmap.Config.ARGB_8888);bmp.eraseColor(Color.GREEN);
   try(FileOutputStream out=new FileOutputStream(pic)){assertTrue(bmp.compress(Bitmap.CompressFormat.JPEG,90,out));}bmp.recycle();
   JSONArray a=AiSuggestions.parse("Bingo | Sıvı Deterjan | Siyah | 4 L | Çamaşır ve temizlik\nBingo | Sıvı Deterjan | Tüm Renkler | 4 L | Çamaşır ve temizlik");
   Intent i=new Intent(ctx,AiReviewActivity.class).putExtra(AiProductActivity.EXTRA_RESULTS,a.toString()).putExtra(AiProductActivity.EXTRA_PHOTO,pic.getName()).putExtra("gpu",true);
   try(ActivityScenario<AiReviewActivity> scenario=ActivityScenario.launch(i)){
     assertEquals(0,new Data(ctx).load().length());
     onView(withText("Seçilen ürünleri kaydet")).perform(click());
     InstrumentationRegistry.getInstrumentation().waitForIdleSync();
     JSONArray saved=new Data(ctx).load();assertEquals(2,saved.length());
     JSONObject first=saved.getJSONObject(0),second=saved.getJSONObject(1);
     assertNotEquals(first.getString("id"),second.getString("id"));
     assertTrue(first.getString("name").contains("Siyah"));
     assertTrue(second.getString("name").contains("Tüm Renkler"));
     assertEquals("",first.getString("barcode"));
     assertTrue(new File(new File(ctx.getFilesDir(),"photos"), first.getString("photo")).isFile());
     assertTrue(new File(new File(ctx.getFilesDir(),"photos"), second.getString("photo")).isFile());
   }finally{
     JSONArray all=new Data(ctx).load();
     for(int j=0;j<all.length();j++)new Data(ctx).delete(all.getJSONObject(j).optString("id"));
     pic.delete();
   }
 }
}
