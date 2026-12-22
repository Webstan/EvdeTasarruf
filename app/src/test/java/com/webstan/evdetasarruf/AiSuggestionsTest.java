package com.webstan.evdetasarruf;
import org.json.JSONArray;
import org.junit.Test;
import static org.junit.Assert.*;
public class AiSuggestionsTest {
 @Test public void multipleProductsStayDistinct()throws Exception{
   JSONArray r=AiSuggestions.parse("Bingo | Sıvı Deterjan | Siyah | 4 L | Çamaşır ve temizlik\nBingo | Sıvı Deterjan | Tüm Renkler | 4 L | Çamaşır ve temizlik");
   assertEquals(2,r.length());
   assertEquals("Sıvı Deterjan Siyah",r.getJSONObject(0).getString("name"));
   assertEquals("Sıvı Deterjan Tüm Renkler",r.getJSONObject(1).getString("name"));
   assertEquals("4 L",r.getJSONObject(1).getString("size"));assertFalse(r.getJSONObject(0).has("barcode"));
 }
 @Test public void ignoresMalformedAndUnknown()throws Exception{
   JSONArray r=AiSuggestions.parse("Marka | Ürün adı | Çeşit | Ambalaj miktarı | Kategori\nThis is not product data.\n- X | ? | ? | 123 g | Diğer\n• Bingo | Deterjan | ? | bilinmiyor | Çamaşır\n• Bingo | Deterjan | ? | bilinmiyor | Çamaşır");
   assertEquals(1,r.length());assertEquals("",r.getJSONObject(0).getString("size"));
   assertEquals("Deterjan",r.getJSONObject(0).getString("name"));
   assertEquals("Çamaşır ve temizlik",r.getJSONObject(0).getString("category"));
 }
 @Test public void acceptsMarkdownAndDeduplicates()throws Exception{
   JSONArray r=AiSuggestions.parse("| Marka | Ürün adı | Çeşit | Miktar | Kategori |\n| A | Bez | 4 | 30 adet | Bebek ve çocuk |\n1. A | Bez 4 | 4 | 30 adet | Bebek ve çocuk");
   assertEquals(1,r.length());assertEquals("Bez 4",r.getJSONObject(0).getString("name"));
 }
}
