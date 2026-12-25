package com.webstan.evdetasarruf;
import org.junit.Test;
import static org.junit.Assert.*;
public class ProductMatchTest {
 @Test public void validatesCheckDigit(){
   assertTrue(ProductMatch.validCode("3017620422003"));
   assertTrue(ProductMatch.validCode("96385074"));
   assertFalse(ProductMatch.validCode("3017620422004"));
   assertFalse(ProductMatch.validCode("https://example.com/"));
 }
 @Test public void normalizesPackages(){
   assertEquals(0.8,ProductMatch.parseQuantity("800 g").base,0.0001);
   assertEquals("kg",ProductMatch.parseQuantity("800 g").suffix);
   assertEquals(6.0,ProductMatch.parseQuantity("6 x 1 L").base,0.0001);
   assertEquals(0.75,ProductMatch.parseQuantity("750 ml").base,0.0001);
   assertEquals(12,ProductMatch.parseQuantity("12 adet").base,0.0001);
   assertNull(ProductMatch.parseQuantity("1 büyük paket"));
 }
 @Test public void detectsText(){
   assertEquals("800 g",ProductMatch.quantity("MARKA\n800 g"));
   assertEquals("MARKA",ProductMatch.suggestName("123456\nMARKA\n800 g"));
 }
 @Test public void gtinRepresentation(){
   assertTrue(ProductMatch.sameCode("3017620422003","03017620422003"));
   assertFalse(ProductMatch.sameCode("3017620422003","96385074"));
   assertFalse(ProductMatch.sameCode("3017620422004","3017620422004"));
 }
}
