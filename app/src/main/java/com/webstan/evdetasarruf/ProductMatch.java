package com.webstan.evdetasarruf;

import java.util.Locale;
import java.util.regex.*;

final class ProductMatch {
    private static final Pattern AMOUNT=Pattern.compile("(?i)(?<![0-9])([0-9]{1,4}(?:[.,][0-9]{1,2})?)\\s*(kg|gr|g|ml|lt|l|adet)\\b");
    private static final Pattern MULTI=Pattern.compile("(?i)^\\s*([1-9][0-9]{0,2})\\s*[x×*]\\s*(.+?)\\s*$");
    static boolean validCode(String s) {
        if(s==null||!s.matches("[0-9]{8}|[0-9]{12}|[0-9]{13}|[0-9]{14}"))return false;
        int sum=0,weight=3;
        for(int i=s.length()-2;i>=0;i--){sum+=(s.charAt(i)-'0')*weight;weight=4-weight;}
        return (10-sum%10)%10==s.charAt(s.length()-1)-'0';
    }
    static boolean sameCode(String a,String b){
        return validCode(a)&&validCode(b)&&a.replaceFirst("^0+","").equals(b.replaceFirst("^0+",""));
    }
    static String quantity(String raw) {
        if(raw==null)return "";
        Matcher m=AMOUNT.matcher(raw);
        // Only offer a quantity suggestion; the user can correct package and multiplier.
        return m.find()?m.group(1)+" "+m.group(2).toLowerCase(Locale.ROOT):"";
    }
    static String suggestName(String ocr){
        if(ocr==null)return "";
        for(String line:ocr.split("\\R")){
          String s=line.trim().replaceAll("\\s+"," ");
          if(s.length()>=3&&s.length()<=70&&s.replaceAll("[^\\p{L}]","").length()>=3&&!s.matches("(?i).*https?://.*")&&!s.contains("@"))return s;
        }
        return "";
    }
    static final class Quantity {
        final double base; final String suffix;
        Quantity(double base,String suffix){this.base=base;this.suffix=suffix;}
    }
    static Quantity parseQuantity(String raw){
        if(raw==null)return null;
        String s=raw.trim();double multiplier=1;
        Matcher multi=MULTI.matcher(s);
        if(multi.matches()){multiplier=Double.parseDouble(multi.group(1));s=multi.group(2);}
        Matcher m=AMOUNT.matcher(s);if(!m.matches())return null;
        double v=Double.parseDouble(m.group(1).replace(',','.'))*multiplier;
        if(!(v>0)||v>10000000)return null;
        String unit=m.group(2).toLowerCase(Locale.ROOT);
        if(unit.equals("kg"))return new Quantity(v,"kg");
        if(unit.equals("g")||unit.equals("gr"))return new Quantity(v/1000,"kg");
        if(unit.equals("l")||unit.equals("lt"))return new Quantity(v,"L");
        if(unit.equals("ml"))return new Quantity(v/1000,"L");
        if(unit.equals("adet"))return new Quantity(v,"adet");
        return null;
    }
}
