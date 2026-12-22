package com.webstan.evdetasarruf;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.net.URI;
import java.text.SimpleDateFormat;
import java.util.*;

public final class MainActivity extends Activity {
    private static final int GREEN=0xff087a5c,DARK=0xff153b30,BG=0xfff3f6f4,WHITE=Color.WHITE,GRAY=0xff63736d,BORDER=0xffdce6e1,ORANGE=0xff9b4a10;
    private static final int AI_CAPTURE=520;
    private Data data;
    private LinearLayout root,body;
    private String selected="Tümü",query="";
    private int tab=0;
    private volatile boolean scanning=false;
    private boolean first=true;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private String schedulerStatus="Planlanıyor";
    @Override public void onCreate(Bundle b){
      super.onCreate(b);data=new Data(this);
      if(getIntent()!=null&&getIntent().getBooleanExtra("deal",false))tab=0;
      render();
      // The main screen must open even if system scheduling or notifications are unavailable.
      handler.post(()->{if(isFinishing()||isDestroyed())return;PriceJob.channel(this);updateSchedule();shareIntent(getIntent());});
    }
    private void updateSchedule(){
      boolean enabled=data.enabled();
      boolean ok=PriceJob.schedule(this,enabled);
      schedulerStatus=ok?(enabled?"Günlük kontrol planlandı":"Otomatik kontrol kapalı"):"Otomatik kontrol planlanamadı";
      if(!ok)Toast.makeText(this,"Otomatik kontrol planlanamadı. Elle kontrol edebilirsin.",Toast.LENGTH_LONG).show();
      if(tab==2)render();
    }
    @Override protected void onResume(){super.onResume();if(data!=null&&!first&&!scanning)render();first=false;}
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);if(i.getBooleanExtra("deal",false)){tab=0;render();}shareIntent(i);}
    @Override protected void onActivityResult(int request,int result,Intent info){
      super.onActivityResult(request,result,info);
      if(request==AI_CAPTURE&&result==RESULT_OK&&info!=null){
        Intent review=new Intent(this,AiReviewActivity.class);
        review.putExtra(AiProductActivity.EXTRA_RESULTS,info.getStringExtra(AiProductActivity.EXTRA_RESULTS));
        review.putExtra(AiProductActivity.EXTRA_PHOTO,info.getStringExtra(AiProductActivity.EXTRA_PHOTO));
        review.putExtra("gpu",info.getBooleanExtra("gpu",false));startActivity(review);
      }
    }
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);super.onDestroy();}
    int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    GradientDrawable bg(int color,int radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
    LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    void pad(View v,int a,int b,int c,int d){v.setPadding(dp(a),dp(b),dp(c),dp(d));}
    TextView tv(String s,int sz,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(sz);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);t.setGravity(Gravity.START);return t;}
    void add(LinearLayout l,View v,int gap){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(gap);l.addView(v,p);}
    void weighted(LinearLayout row,View v){row.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    TextView button(String s,boolean primary,Runnable r){TextView t=tv(s,14,primary?WHITE:GREEN,true);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(46));pad(t,12,10,12,10);t.setBackground(bg(primary?GREEN:0xffe0f2e9,12,0));t.setClickable(true);t.setFocusable(true);t.setOnClickListener(v->r.run());return t;}
    TextView chip(String s,boolean active,Runnable r){TextView t=tv(s,13,active?WHITE:GRAY,active);t.setGravity(Gravity.CENTER);pad(t,13,9,13,9);t.setBackground(bg(active?GREEN:WHITE,20,active?0:BORDER));t.setOnClickListener(v->r.run());return t;}
    LinearLayout card(){LinearLayout l=col();l.setBackground(bg(WHITE,18,BORDER));pad(l,16,14,16,14);return l;}
    void render(){
      if(isFinishing()||isDestroyed())return;
      root=col();root.setBackgroundColor(BG);setContentView(root);
      // targetSdk 34: standard system bars keep both gesture/three-button navigation outside content.
      LinearLayout header=row();pad(header,20,18,20,9);
      TextView logo=tv("%",26,WHITE,true);logo.setGravity(Gravity.CENTER);logo.setBackground(bg(GREEN,14,0));header.addView(logo,new LinearLayout.LayoutParams(dp(48),dp(48)));
      LinearLayout title=col();pad(title,12,0,0,0);add(title,tv("Evde Tasarruf",22,DARK,true),1);add(title,tv("Akıllı alışveriş listen",12,GRAY,false),0);weighted(header,title);
      TextView refresh=button(scanning?"Kontrol…":"↻ Kontrol et",false,()->scan());header.addView(refresh,new LinearLayout.LayoutParams(-2,-2));root.addView(header);
      ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);body=col();pad(body,20,10,20,16);scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
      if(tab==0)items();else if(tab==1)deals();else settings();
      LinearLayout nav=row();nav.setBackgroundColor(WHITE);pad(nav,10,7,10,9);
      String[] labels={"Ürünler","Fırsatlar","Ayarlar"};String[] symbols={"▤","%","⚙"};
      for(int i=0;i<labels.length;i++){final int index=i;LinearLayout target=col();target.setGravity(Gravity.CENTER);target.setBackground(bg(tab==i?0xffe0f2e9:WHITE,13,0));pad(target,9,4,9,4);TextView icon=tv(symbols[i],22,tab==i?GREEN:GRAY,true);icon.setGravity(Gravity.CENTER);target.addView(icon);TextView text=tv(labels[i],12,tab==i?GREEN:GRAY,tab==i);text.setGravity(Gravity.CENTER);target.addView(text);target.setOnClickListener(v->{tab=index;render();});nav.addView(target,new LinearLayout.LayoutParams(0,dp(55),1));}
      root.addView(nav);
    }
    void items(){
      JSONArray items=data.load();int sources=0;
      for(int i=0;i<items.length();i++){JSONArray s=items.optJSONObject(i).optJSONArray("sources");if(s!=null)sources+=s.length();}
      LinearLayout hero=card();hero.setBackground(bg(DARK,20,0));add(hero,tv("Ev ihtiyaçların",14,0xffd2eee3,false),8);
      LinearLayout numbers=row();LinearLayout a=col(),b=col();add(a,tv(""+items.length(),34,WHITE,true),0);add(a,tv("Takip edilen ürün",13,0xffd2eee3,false),0);add(b,tv(""+sources,34,WHITE,true),0);add(b,tv("Mağaza bağlantısı",13,0xffd2eee3,false),0);weighted(numbers,a);weighted(numbers,b);add(hero,numbers,12);
      add(hero,tv("Son tarama: "+date(data.lastRun()),12,0xffd2eee3,false),0);add(body,hero,14);
      add(body,button("+ Yapay zekâ ile ürün ekle",true,()->startActivityForResult(new Intent(this,AiProductActivity.class),AI_CAPTURE)),8);
      add(body,button("+ Fotoğrafla ürün ekle",false,()->startActivity(new Intent(this,PhotoProductActivity.class))),8);
      add(body,button("+ Elle ürün ekle",false,()->edit(null)),12);
      HorizontalScrollView hs=new HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);LinearLayout chips=row();String[] cats=new String[Data.CATEGORIES.length+1];cats[0]="Tümü";System.arraycopy(Data.CATEGORIES,0,cats,1,Data.CATEGORIES.length);
      for(String c:cats){TextView t=chip(c,c.equals(selected),()->{selected=c;render();});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.rightMargin=dp(7);chips.addView(t,lp);}hs.addView(chips);add(body,hs,14);
      int shown=0;
      for(int i=0;i<items.length();i++){JSONObject p=items.optJSONObject(i);if(!"Tümü".equals(selected)&&!selected.equals(p.optString("category")))continue;add(body,itemCard(p),10);shown++;}
      if(shown==0){LinearLayout c=card();add(c,tv(items.length()==0?"Alışveriş listen hazır":"Bu kategoride ürün yok",18,DARK,true),6);add(c,tv("Deterjan, bebek maması, ıslak mendil veya düzenli aldığın başka bir ürünü ekle. Fotoğrafını çek veya galeriden seç; ürün bilgilerini doğrulayıp kaydet.",14,GRAY,false),12);add(c,button("İlk ürünü ekle",false,()->startActivity(new Intent(this,PhotoProductActivity.class))),0);add(body,c,0);}
    }
    LinearLayout itemCard(JSONObject p){
      LinearLayout c=card();LinearLayout top=row();LinearLayout col=col();
      String photo=p.optString("photo");
      if(photo.matches("[0-9a-f-]{36}\\.img")){
        android.graphics.Bitmap bmp=PhotoProductActivity.bitmap(new java.io.File(new java.io.File(getFilesDir(),"photos"),photo),140);
        if(bmp!=null){ImageView thumb=new ImageView(this);thumb.setScaleType(ImageView.ScaleType.FIT_CENTER);thumb.setImageBitmap(bmp);thumb.setContentDescription("Ürün fotoğrafı");LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(72),dp(80));lp.rightMargin=dp(12);top.addView(thumb,lp);}
      }
      add(col,tv(p.optString("name"),19,DARK,true),4);
      String detail=(p.optString("brand")+" "+p.optString("size")).trim();add(col,tv(p.optString("category")+(detail.isEmpty()?"":" • "+detail),12,GRAY,false),4);if(ProductMatch.validCode(p.optString("barcode")))add(col,tv("Barkod: "+p.optString("barcode"),11,GRAY,false),0);weighted(top,col);
      TextView more=tv("⋮",24,GREEN,true);more.setGravity(Gravity.CENTER);more.setContentDescription("Ürün seçenekleri");more.setMinWidth(dp(44));more.setMinHeight(dp(44));more.setOnClickListener(v->actions(p));top.addView(more);add(c,top,10);
      JSONArray ss=p.optJSONArray("sources");int n=ss==null?0:ss.length();double best=Double.MAX_VALUE;JSONObject win=null;
      for(int i=0;i<n;i++){JSONObject s=ss.optJSONObject(i);double price=s.optDouble("price",0);if(price>0&&s.optString("error").isEmpty()&&System.currentTimeMillis()-s.optLong("success",0)<=48*3600000L&&price<best){best=price;win=s;}}
      LinearLayout price=row();LinearLayout left=col();add(left,tv(win==null?"Fiyat bekleniyor":Data.money(best),22,win==null?GRAY:GREEN,true),3);add(left,tv(win==null?(n==0?"Mağaza bul veya açık fiyatları kontrol et":"İlk başarılı kontrolü bekliyor"):"En düşük okunan fiyat · "+host(win.optString("url")),12,GRAY,false),0);if(win!=null&&!unit(p,best).isEmpty())add(left,tv(unit(p,best),12,GRAY,false),0);weighted(price,left);
      if(p.optDouble("target",0)>0){LinearLayout right=col();add(right,tv("Hedef",12,GRAY,false),2);add(right,tv(Data.money(p.optDouble("target")),14,DARK,true),0);price.addView(right);}
      add(c,price,11);
      TextView detailButton=button("Mağaza bul / takip ("+n+")  ›",false,()->sources(p));add(c,detailButton,0);
      if(ProductMatch.validCode(p.optString("barcode"))){
        JSONArray obs=p.optJSONArray("communityPrices");String note=p.optLong("communityChecked")==0?"Henüz sorgulanmadı":(!p.optString("communityError").isEmpty()?"Kaynağa erişilemedi":(obs==null?0:obs.length())+" gözlem");
        add(c,button("Açık fiyat gözlemleri · "+note,false,()->community(p)),0);
      }return c;
    }
    void actions(JSONObject p){new AlertDialog.Builder(this).setTitle(p.optString("name")).setItems(new String[]{"Düzenle","Mağaza bağlantıları","Ürünü sil"},(d,w)->{if(w==0)edit(p);else if(w==1)sources(p);else new AlertDialog.Builder(this).setMessage("Ürün ve fiyat geçmişi silinsin mi?").setNegativeButton("Vazgeç",null).setPositiveButton("Sil",(x,y)->{data.delete(p.optString("id"));render();}).show();}).show();}
    EditText input(String hint,String current,int type){EditText e=new EditText(this);e.setSingleLine(true);e.setTextSize(16);e.setHint(hint);e.setText(current);e.setInputType(type);return e;}
    void field(LinearLayout l,String label,View e){add(l,tv(label,13,DARK,true),3);add(l,e,12);}
    Spinner spinner(String[] entries){Spinner s=new Spinner(this);ArrayAdapter<String>a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,entries);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);return s;}
    ScrollView dialogScroll(LinearLayout l){ScrollView s=new ScrollView(this);pad(l,22,8,22,0);s.addView(l);return s;}
    void edit(JSONObject existing){
      boolean old=existing!=null;
      LinearLayout form=col();Spinner cat=spinner(Data.CATEGORIES);int initial=0;
      if(old){for(int i=0;i<Data.CATEGORIES.length;i++)if(Data.CATEGORIES[i].equals(existing.optString("category")))initial=i;}
      else {for(int i=0;i<Data.CATEGORIES.length;i++)if(Data.CATEGORIES[i].equals(selected))initial=i;}
      cat.setSelection(initial);field(form,"Kategori",cat);
      Spinner template=spinner(new String[]{"Bir ürün seç veya adını yaz"});field(form,"Hazır ürünler",template);
      EditText name=input("Örn. Çamaşır deterjanı",old?existing.optString("name"):"",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);field(form,"Ürün adı",name);
      EditText brand=input("Örn. Ariel",old?existing.optString("brand"):"",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);field(form,"Marka (isteğe bağlı)",brand);
      EditText size=input("Örn. 4 kg / 600 g / 12 adet",old?existing.optString("size"):"",InputType.TYPE_CLASS_TEXT);field(form,"Ambalaj / miktar",size);
      EditText barcode=input("EAN / UPC",old?existing.optString("barcode"):"",InputType.TYPE_CLASS_NUMBER);field(form,"Barkod (isteğe bağlı)",barcode);
      EditText target=input("Örn. 249,90",old&&existing.optDouble("target",0)>0?String.valueOf(existing.optDouble("target")).replace('.',','):"",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);field(form,"Hedef fiyat (TL, isteğe bağlı)",target);
      cat.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> parent,View v,int pos,long id){String[] names=new String[Data.OPTIONS[pos].length+1];names[0]="Bir ürün seç veya adını yaz";System.arraycopy(Data.OPTIONS[pos],0,names,1,Data.OPTIONS[pos].length);ArrayAdapter<String>a=new ArrayAdapter<>(MainActivity.this,android.R.layout.simple_spinner_item,names);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);template.setAdapter(a);}public void onNothingSelected(android.widget.AdapterView<?> p){}});
      template.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> parent,View v,int pos,long id){if(pos>0)name.setText(String.valueOf(parent.getItemAtPosition(pos)));}public void onNothingSelected(android.widget.AdapterView<?> p){}});
      AlertDialog dialog=new AlertDialog.Builder(this).setTitle(old?"Ürünü düzenle":"Yeni ürün").setView(dialogScroll(form)).setNegativeButton("Vazgeç",null).setPositiveButton("Kaydet",null).create();
      dialog.setOnShowListener(v->{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(x->{
        String n=name.getText().toString().trim();if(n.isEmpty()){name.setError("Ürün adı gerekli");return;}
        String t=target.getText().toString().trim();Double val=t.isEmpty()?Double.valueOf(0d):PriceReader.parseNumber(t);if(val==null){target.setError("Geçerli bir TL tutarı gir");return;}
        String code=barcode.getText().toString().trim();if(!code.isEmpty()&&!ProductMatch.validCode(code)){barcode.setError("Geçerli bir barkod gir veya boş bırak");return;}
        JSONObject newItem=Data.object("barcode",code,"id",old?existing.optString("id"):Data.id(),"name",n,"category",cat.getSelectedItem().toString(),"brand",brand.getText().toString().trim(),"size",size.getText().toString().trim(),"target",val,"sources",new JSONArray());
        data.put(newItem);dialog.dismiss();selected="Tümü";render();
      });});
      dialog.show();
    }
    JSONObject item(String id){JSONArray all=data.load();for(int i=0;i<all.length();i++)if(id.equals(all.optJSONObject(i).optString("id")))return all.optJSONObject(i);return null;}
    void sources(JSONObject original){
      JSONObject p=item(original.optString("id"));if(p==null)return;String id=p.optString("id");LinearLayout content=col();
      add(content,tv("Mağazada aynı ürünü bul. Tarayıcıda Paylaş > Evde Tasarruf ile takip listene bağla. Barkodlu ürünlerde açık fiyat gözlemleri de sorgulanır.",14,GRAY,false),12);
      add(content,button("Mağazalarda ürünü ara",true,()->search(p)),10);
      add(content,button("Bağlantıyı elle ekle",false,()->addSource(p)),12);
      JSONArray arr=p.optJSONArray("sources");if(arr==null||arr.length()==0)add(content,tv("Henüz mağaza bağlantısı yok.",14,GRAY,false),16);
      else for(int i=0;i<arr.length();i++){JSONObject s=arr.optJSONObject(i);LinearLayout c=card();add(c,tv(host(s.optString("url")),16,DARK,true),3);String title=s.optString("title");if(!title.isEmpty())add(c,tv(title,12,GRAY,false),5);
        double price=s.optDouble("price",0);String error=s.optString("error");add(c,tv(price>0?Data.money(price):"Fiyat henüz okunmadı",18,GREEN,true),4);
        add(c,tv(error.isEmpty()?"Son başarılı: "+date(s.optLong("success")):"Okunamadı: "+error,12,error.isEmpty()?GRAY:ORANGE,false),5);
        if(price>0&&!unit(p,price).isEmpty())add(c,tv(unit(p,price),12,GRAY,false),4);
        if(!error.isEmpty()&&price>0)add(c,tv("Yukarıdaki tutar son başarılı kontroldendir.",12,GRAY,false),5);
        LinearLayout actions=row();weighted(actions,button("Mağazaya git",false,()->open(s.optString("url"))));View space=new View(this);actions.addView(space,new LinearLayout.LayoutParams(dp(8),1));weighted(actions,button("Geçmiş",false,()->history(s)));add(c,actions,6);
        TextView remove=tv("Bağlantıyı kaldır",12,ORANGE,true);pad(remove,0,9,0,9);remove.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("Bu mağaza ve fiyat geçmişi kaldırılsın mı?").setNegativeButton("Vazgeç",null).setPositiveButton("Kaldır",(d,w)->{data.removeSource(id,s.optString("id"));render();Toast.makeText(this,"Bağlantı kaldırıldı. Listeyi yeniden açabilirsin.",Toast.LENGTH_LONG).show();}).show());add(c,remove,0);add(content,c,9);
      }
      new AlertDialog.Builder(this).setTitle(p.optString("name")+" · Mağazalar").setView(dialogScroll(content)).setPositiveButton("Kapat",null).show();
    }
    void addSource(JSONObject p){
      LinearLayout l=col();add(l,tv("Ürün detay sayfasının HTTPS bağlantısını yapıştır.",14,GRAY,false),9);
      EditText box=input("https://...", "",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);field(l,"Ürün bağlantısı",box);
      AlertDialog dlg=new AlertDialog.Builder(this).setTitle("Mağaza ekle").setView(dialogScroll(l)).setNegativeButton("Vazgeç",null).setPositiveButton("Ekle",null).create();
      dlg.setOnShowListener(v->dlg.getButton(-1).setOnClickListener(x->{String url=PriceReader.validUrl(box.getText().toString());if(url==null){box.setError("Geçerli bir HTTPS ürün adresi gir");return;}data.addSource(p.optString("id"),url);dlg.dismiss();render();Toast.makeText(this,"Bağlantı eklendi. Kontrol et ile fiyatı oku.",Toast.LENGTH_SHORT).show();}));dlg.show();
    }
    void search(JSONObject p){
      String q=(p.optString("brand")+" "+p.optString("name")+" "+p.optString("size")).trim();
      String[] stores={"Migros","CarrefourSA","A101","BİM","ŞOK","Amazon Türkiye","Trendyol","Hepsiburada","n11","Akakçe","Cimri"};
      String[] domains={"migros.com.tr","carrefoursa.com","a101.com.tr","bim.com.tr","sokmarket.com.tr","amazon.com.tr","trendyol.com","hepsiburada.com","n11.com","akakce.com","cimri.com"};
      new AlertDialog.Builder(this).setTitle("Mağazada ara").setItems(stores,(d,w)->open("https://www.google.com/search?q="+Uri.encode("site:"+domains[w]+" "+q))).setNegativeButton("Kapat",null).show();
    }
    String unit(JSONObject p,double price){ProductMatch.Quantity q=ProductMatch.parseQuantity(p.optString("size"));return q==null?"":Data.money(price/q.base)+"/"+q.suffix;}
    void community(JSONObject original){
      JSONObject p=item(original.optString("id"));if(p==null)return;
      LinearLayout content=col();
      add(content,tv("Barkodla eşleşen son 30 günlük Türkiye fiyat gözlemleri. Bunlar topluluk kayıtlarıdır, anlık kasa fiyatı değildir.",14,GRAY,false),12);
      if(!p.optString("communityError").isEmpty())add(content,tv("Son sorgu başarısız. Varsa eski gözlemler aşağıda.",13,ORANGE,true),8);
      add(content,tv("Son kontrol: "+date(p.optLong("communityChecked")),12,GRAY,false),10);
      JSONArray obs=p.optJSONArray("communityPrices");int count=0;
      if(obs!=null)for(int i=0;i<obs.length();i++){JSONObject o=obs.optJSONObject(i);
        if(o==null||o.optString("date").compareTo(CommunityPrices.ymd(System.currentTimeMillis()-30L*24*3600000))<0)continue;
        LinearLayout c=card();add(c,tv(o.optString("store")+" "+o.optString("city"),15,DARK,true),4);
        add(c,tv(Data.money(o.optDouble("price")),21,GREEN,true),3);
        String u=unit(p,o.optDouble("price"));if(!u.isEmpty())add(c,tv(u,12,GRAY,false),3);
        add(c,tv("Gözlem tarihi: "+o.optString("date"),12,GRAY,false),2);add(content,c,7);count++;
      }
      if(count==0)add(content,tv("Bu barkod için henüz uygun fiyat gözlemi yok. Mağaza aramasını kullanabilirsin.",14,GRAY,false),10);
      add(content,button("Open Prices kaynağı",false,()->open("https://prices.openfoodfacts.org/")),5);
      new AlertDialog.Builder(this).setTitle("Açık fiyat gözlemleri").setView(dialogScroll(content)).setNegativeButton("Kapat",null).setPositiveButton("Fiyatları kontrol et",(d,w)->scan()).show();
    }
    void shareIntent(Intent intent){
      if(intent==null||!Intent.ACTION_SEND.equals(intent.getAction()))return;
      CharSequence extra=intent.getCharSequenceExtra(Intent.EXTRA_TEXT);intent.setAction(Intent.ACTION_MAIN);intent.removeExtra(Intent.EXTRA_TEXT);
      String raw=extra==null?"":extra.toString();java.util.regex.Matcher matcher=java.util.regex.Pattern.compile("https://[^\\s<>]+").matcher(raw);
      String chosen=null;while(matcher.find()){String u=PriceReader.validUrl(matcher.group());if(u!=null){chosen=u;break;}}
      if(chosen==null){Toast.makeText(this,"Geçerli ürün sayfası bulunamadı.",Toast.LENGTH_LONG).show();return;}
      final String url=chosen;JSONArray all=data.load();if(all.length()==0){Toast.makeText(this,"Önce fotoğrafla veya elle bir ürün kaydet.",Toast.LENGTH_LONG).show();return;}
      String[] names=new String[all.length()];for(int i=0;i<names.length;i++){JSONObject p=all.optJSONObject(i);names[i]=(p.optString("brand")+" "+p.optString("name")+" "+p.optString("size")).trim();}
      new AlertDialog.Builder(this).setTitle("Paylaşılan sayfa hangi ürün?").setItems(names,(d,w)->new AlertDialog.Builder(this).setTitle("Mağazayı bağla").setMessage(names[w]+"\n"+host(url)+"\nAynı marka ve ambalaj olduğunu doğrula.").setNegativeButton("Vazgeç",null).setPositiveButton("Bağla",(x,y)->{data.addSource(all.optJSONObject(w).optString("id"),url);tab=0;render();Toast.makeText(this,"Mağaza takibe eklendi.",Toast.LENGTH_SHORT).show();}).show()).setNegativeButton("Vazgeç",null).show();
    }
    void history(JSONObject s){JSONArray h=s.optJSONArray("history");StringBuilder b=new StringBuilder();if(h==null||h.length()==0)b.append("Henüz fiyat geçmişi yok.");else for(int i=h.length()-1;i>=0;i--){JSONObject x=h.optJSONObject(i);b.append(date(x.optLong("date"))).append("   ").append(Data.money(x.optDouble("price"))).append("\n");}new AlertDialog.Builder(this).setTitle("Fiyat geçmişi").setMessage(b.toString()).setPositiveButton("Kapat",null).show();}
    void deals(){
      add(body,tv("Fırsatlar",26,DARK,true),5);add(body,tv("Son başarılı fiyat okuyuşlarına göre hedefe ulaşan veya düşen ürünler.",14,GRAY,false),18);JSONArray items=data.load();int count=0;
      for(int i=0;i<items.length();i++){JSONObject p=items.optJSONObject(i);JSONArray sources=p.optJSONArray("sources");if(sources==null)continue;for(int j=0;j<sources.length();j++){JSONObject s=sources.optJSONObject(j);double price=s.optDouble("price",0),discount=s.optDouble("discount",0),target=p.optDouble("target",0);boolean targetHit=target>0&&price<=target;
        if(price<=0||!s.optString("error").isEmpty()||System.currentTimeMillis()-s.optLong("success",0)>48*3600000L||(!targetHit&&discount<data.threshold()))continue;
        LinearLayout c=card();add(c,tv(p.optString("name"),19,DARK,true),3);add(c,tv(host(s.optString("url"))+" · "+date(s.optLong("success")),12,GRAY,false),10);
        add(c,tv(Data.money(price),26,GREEN,true),3);add(c,tv((discount>=data.threshold()?"%"+String.format(Locale.forLanguageTag("tr-TR"),"%.1f",discount)+" fiyat düşüşü":"")+(targetHit?(discount>=data.threshold()?" · ":"")+"Hedef fiyata ulaştı":""),14,GREEN,true),12);
        add(c,button("Mağazaya git",true,()->open(s.optString("url"))),0);add(body,c,10);count++;
      }}
      if(count==0){LinearLayout c=card();add(c,tv("Şu anda fırsat yok",19,DARK,true),7);add(c,tv("Ürün bağlantılarını ekledikten sonra fiyatlar günlük kontrol edilecek. Yeni bir düşüş algılandığında burada görebilirsin.",14,GRAY,false),12);add(c,button("Ürün listesine dön",false,()->{tab=0;render();}),0);add(body,c,0);}
    }
    void settings(){
      add(body,tv("Ayarlar",26,DARK,true),14);
      LinearLayout c=card();Switch sw=new Switch(this);sw.setText("Günlük otomatik kontrol");sw.setTextColor(DARK);sw.setTextSize(16);sw.setChecked(data.enabled());sw.setOnCheckedChangeListener((v,checked)->{data.enabled(checked);updateSchedule();if(checked)permission();});add(c,sw,8);
      add(c,tv(schedulerStatus,13,schedulerStatus.contains("planlanamadı")?ORANGE:GREEN,true),5);
      add(c,tv("Android, ağ bağlantısı ve pil kısıtlamalarına göre kontrolü yaklaşık 24 saat aralıkla çalıştırır. Kesin saat garanti edilmez.",13,GRAY,false),12);
      add(c,button("Bildirim iznini kontrol et",false,()->permission()),10);add(c,tv("Minimum indirim oranı: %"+String.format(Locale.forLanguageTag("tr-TR"),"%.0f",data.threshold()),16,DARK,true),4);
      SeekBar bar=new SeekBar(this);bar.setMax(49);bar.setProgress((int)data.threshold()-1);TextView desc=tv("En az %"+(int)data.threshold()+" · 1–50",13,GRAY,false);
      bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){desc.setText("En az %"+(p+1)+" · 1–50");}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){data.threshold(s.getProgress()+1);render();}});
      add(c,bar,4);add(c,desc,6);add(body,c,12);
      LinearLayout about=card();add(about,tv("Fiyat takibi hakkında",17,DARK,true),8);add(about,tv("Mağaza fiyatları bağladığın ürün sayfalarından, barkodlu ürünlerin açık fiyat gözlemleri Open Prices üzerinden alınır. Topluluk gözlemleri anlık mağaza fiyatı değildir. Dinamik, üyelikli, konuma özel veya erişimi engellenmiş sayfalar fiyat vermeyebilir. Sepet, kargo ve kupon koşulları dahil değildir; satın almadan önce mağazada doğrula. Ürünlerin ve geçmişin cihazda saklanır.",14,GRAY,false),12);add(about,tv("Evde Tasarruf • v0.3.0",13,GRAY,true),0);add(body,about,0);
    }
    void permission(){
      if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},45);
      else Toast.makeText(this,"Bildirim izni açık. Sistem ayarlarını da kontrol edebilirsin.",Toast.LENGTH_LONG).show();
    }
    void scan(){
      if(scanning)return;
      JSONArray all=data.load();boolean has=false;for(int i=0;i<all.length();i++){JSONArray s=all.optJSONObject(i).optJSONArray("sources");if((s!=null&&s.length()>0)||ProductMatch.validCode(all.optJSONObject(i).optString("barcode")))has=true;}
      if(!has){Toast.makeText(this,"Önce barkodlu ürün veya takip edilecek mağaza ekle.",Toast.LENGTH_LONG).show();return;}
      scanning=true;render();new Thread(()->{
        String message;
        try{boolean ok=PriceJob.scan(getApplicationContext(),()->false);message=ok?"Fiyat kontrolü tamamlandı. Mağaza sonuçlarını incele.":"Arka plan kontrolü zaten çalışıyor.";}
        catch(RuntimeException e){android.util.Log.e("EvdeTasarruf","Manual scan failed",e);message="Fiyat kontrolü tamamlanamadı. Daha sonra tekrar dene.";}
        final String status=message;handler.post(()->{scanning=false;if(isFinishing()||isDestroyed())return;render();Toast.makeText(this,status,Toast.LENGTH_LONG).show();});
      }).start();
    }
    void open(String url){if(PriceReader.validUrl(url)==null)return;try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){Toast.makeText(this,"Tarayıcı açılamadı.",Toast.LENGTH_SHORT).show();}}
    String host(String url){try{return URI.create(url).getHost().replaceFirst("^www\\.","");}catch(Exception e){return "Mağaza";}}
    String date(long d){return d==0?"Henüz yapılmadı":new SimpleDateFormat("dd.MM HH:mm",Locale.forLanguageTag("tr-TR")).format(new Date(d));}
}
