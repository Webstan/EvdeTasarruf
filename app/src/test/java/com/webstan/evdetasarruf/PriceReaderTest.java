package com.webstan.evdetasarruf;
import org.jsoup.Jsoup;
import org.junit.Test;
import static org.junit.Assert.*;

public class PriceReaderTest {
  @Test public void productOffer() throws Exception{
    String h="<script type='application/ld+json'>{\"@type\":\"Product\",\"name\":\"Ürün 4 kg\",\"offers\":{\"@type\":\"Offer\",\"price\":\"249.90\",\"priceCurrency\":\"TRY\",\"availability\":\"https://schema.org/InStock\"}}</script>";
    assertEquals(249.90,PriceReader.parse(Jsoup.parse(h)).price,0.001);
  }
  @Test public void currencyRequired() throws Exception {
    try{PriceReader.parse(Jsoup.parse("<meta property='product:price:amount' content='20'>"));fail("Currency missing");}catch(Exception expected){assertTrue(expected.getMessage().contains("TL"));}
  }
  @Test public void rejectAggregate() throws Exception {
    String h="<script type='application/ld+json'>{\"@type\":\"Product\",\"name\":\"Ürün\",\"offers\":{\"@type\":\"AggregateOffer\",\"lowPrice\":25,\"priceCurrency\":\"TRY\"}}</script>";
    try{PriceReader.parse(Jsoup.parse(h));fail();}catch(Exception expected){}
  }
  @Test public void formats(){
    assertEquals(1299.90,PriceReader.parseNumber("1.299,90"),0.001);
    assertEquals(1299.90,PriceReader.parseNumber("1299.90"),0.001);
    assertNull(PriceReader.parseNumber("1,299"));assertNull(PriceReader.parseNumber("1.299"));assertNull(PriceReader.parseNumber("abc"));assertNull(PriceReader.parseNumber("0"));
  }
  @Test public void urls(){assertNull(PriceReader.validUrl("http://example.com"));assertNull(PriceReader.validUrl("https://localhost"));assertNotNull(PriceReader.validUrl("https://example.com/product"));}
  @Test public void sourceInfersVerifiedBarcode() throws Exception{
    String h="<script type='application/ld+json'>{\"@type\":\"Product\",\"name\":\"Deterjan 4 kg\",\"gtin13\":\"3017620422003\",\"offers\":{\"@type\":\"Offer\",\"price\":249.90,\"priceCurrency\":\"TRY\"}}</script>";
    PriceReader.Quote q=PriceReader.parse(Jsoup.parse(h));
    assertEquals("Deterjan 4 kg",q.title);assertEquals("3017620422003",q.gtin);assertEquals(249.90,q.price,0.001);
  }
  @Test public void unavailableOfferDoesNotUseStaleMetadata() throws Exception{
    String h="<meta property='product:price:amount' content='20'><meta property='product:price:currency' content='TRY'><script type='application/ld+json'>{\"@type\":\"Product\",\"name\":\"Ürün\",\"offers\":{\"@type\":\"Offer\",\"price\":20,\"priceCurrency\":\"TRY\",\"availability\":\"https://schema.org/OutOfStock\"}}</script>";
    try{PriceReader.parse(Jsoup.parse(h));fail("Out of stock");}catch(Exception expected){assertTrue(expected.getMessage().contains("fiyatı"));}
  }
}
