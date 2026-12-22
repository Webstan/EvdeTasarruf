package com.webstan.evdetasarruf;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import androidx.core.content.FileProvider;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;
import java.io.*;
import java.util.*;
import org.json.*;

/** The main application process owns all watchlist mutations. */
public final class AiReviewActivity extends Activity {
    private static final int GREEN=0xff087a5c,DARK=0xff153b30,GRAY=0xff63736d,BG=0xfff3f6f4,WHITE=0xffffffff,ORANGE=0xff9b4a10;
    private static final int BAR_CAMERA=914,BAR_GALLERY=915;
    private final List<Entry> entries=new ArrayList<>();
    private File photo,pending;
    private int pendingIndex=-1;private boolean busy=false,saved=false;
    private TextView status,saveButton;
    private LinearLayout page;
    private static final class Entry {
        CheckBox chosen;EditText brand,name,size,barcode,target;Spinner category;TextView info;
        String catalogCode="";
    }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private GradientDrawable bg(int color,int corner){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(corner));return d;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private void add(LinearLayout l,View v,int gap){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(gap);l.addView(v,p);}
    private TextView button(String s,boolean primary,Runnable action){TextView t=text(s,14,primary?WHITE:GREEN,true);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(46));t.setPadding(dp(10),dp(8),dp(10),dp(8));t.setBackground(bg(primary?GREEN:0xffe0f2e9,12));t.setOnClickListener(v->action.run());t.setFocusable(true);return t;}
    private EditText edit(String hint,String value,int type){EditText t=new EditText(this);t.setTextSize(16);t.setSingleLine(true);t.setHint(hint);t.setInputType(type);t.setText(value);return t;}
    private void field(LinearLayout l,String name,View input){add(l,text(name,13,DARK,true),2);add(l,input,9);}
    private String val(EditText e){return e.getText().toString().trim();}
    private boolean alive(){return !isFinishing()&&!isDestroyed();}
    private void setBusy(boolean b,String s){busy=b;status.setText(s);saveButton.setEnabled(!b);saveButton.setAlpha(b?0.5f:1f);}
    private File captureDir(){return new File(getCacheDir(),"captures");}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        String name=getIntent().getStringExtra(AiProductActivity.EXTRA_PHOTO);
        if(name!=null&&name.matches("ai-photo-[A-Za-z0-9-]+\\.jpg"))photo=new File(captureDir(),name);
        JSONArray suggestions;try{suggestions=new JSONArray(b==null?getIntent().getStringExtra(AiProductActivity.EXTRA_RESULTS):b.getString("entries","[]"));}catch(Exception ex){suggestions=new JSONArray();}
        if(b!=null){pendingIndex=b.getInt("pendingIndex",-1);String p=b.getString("pending");if(p!=null&&p.matches("capture-[A-Za-z0-9-]+\\.jpg"))pending=new File(captureDir(),p);}
        LinearLayout root=col();root.setBackgroundColor(BG);setContentView(root);
        LinearLayout header=row();header.setPadding(dp(14),dp(10),dp(14),dp(8));
        TextView back=button("‹",false,()->onBackPressed());back.setContentDescription("Geri");header.addView(back,new LinearLayout.LayoutParams(dp(46),dp(46)));
        TextView title=text("Ürünleri doğrula",21,DARK,true);title.setPadding(dp(12),0,0,0);header.addView(title,new LinearLayout.LayoutParams(0,-2,1));root.addView(header);
        ScrollView sc=new ScrollView(this);sc.setFillViewport(true);page=col();page.setPadding(dp(20),dp(8),dp(20),dp(20));sc.addView(page);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        if(photo!=null&&photo.isFile()){ImageView image=new ImageView(this);image.setBackground(bg(WHITE,12));image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setContentDescription("Analiz edilen grup fotoğrafı");
            Bitmap bmp=PhotoProductActivity.bitmap(photo,720);if(bmp!=null)image.setImageBitmap(bmp);page.addView(image,new LinearLayout.LayoutParams(-1,dp(160)));}
        add(page,text(suggestions.length()+" ürün önerisi • "+(getIntent().getBooleanExtra("gpu",false)?"GPU":"CPU"),20,DARK,true),6);
        add(page,text("Ürün adı, çeşit ve ambalaj miktarlarını kontrol et. Her barkodu kendi ürünü için okut. Seçilen ürünler ayrı ayrı kaydedilir; aynı grup fotoğrafı her üründe kullanılabilir.",13,GRAY,false),12);
        for(int i=0;i<Math.min(AiSuggestions.LIMIT,suggestions.length());i++){JSONObject p=suggestions.optJSONObject(i);if(p!=null)addEntry(p);}
        add(page,button("+ Ürün ekle",false,()->{if(!busy&&entries.size()<AiSuggestions.LIMIT)addEntry(new JSONObject());else Toast.makeText(this,"Bir fotoğrafta en fazla 10 ürün.",Toast.LENGTH_SHORT).show();}),8);
        status=text("",13,ORANGE,false);saveButton=button("Seçilen ürünleri kaydet",true,()->save());
        LinearLayout footer=col();footer.setPadding(dp(20),dp(6),dp(20),dp(12));footer.setBackgroundColor(BG);add(footer,status,4);add(footer,saveButton,0);root.addView(footer);
        if(photo==null||!photo.isFile())status.setText("Fotoğraf dosyası artık yok. Önerileri doğrulayıp fotoğrafsız kaydedebilirsin.");
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);JSONArray list=new JSONArray();for(Entry e:entries)list.put(Data.object("selected",e.chosen.isChecked(),"brand",val(e.brand),"name",val(e.name),"size",val(e.size),"barcode",val(e.barcode),"targetText",val(e.target),"category",String.valueOf(e.category.getSelectedItem()),"catalogCode",e.catalogCode));b.putString("entries",list.toString());b.putInt("pendingIndex",pendingIndex);if(pending!=null)b.putString("pending",pending.getName());}
    @Override protected void onDestroy(){if(isFinishing()&&photo!=null)photo.delete();super.onDestroy();}
    @Override public void onBackPressed(){if(busy){Toast.makeText(this,"Barkod işleminin tamamlanmasını bekle.",Toast.LENGTH_SHORT).show();return;}
        if(saved){super.onBackPressed();return;}new AlertDialog.Builder(this).setMessage("Ürün önerilerinden vazgeçilsin mi? Henüz takip listesine eklenmedi.").setNegativeButton("Devam et",null).setPositiveButton("Vazgeç",(d,w)->finish()).show();}
    private void addEntry(JSONObject p){
        Entry e=new Entry();int index=entries.size();entries.add(e);
        LinearLayout card=col();card.setPadding(dp(14),dp(13),dp(14),dp(13));card.setBackground(bg(WHITE,18));
        e.chosen=new CheckBox(this);e.chosen.setText("Ürün "+(index+1)+" • Takibe ekle");e.chosen.setTextColor(DARK);e.chosen.setTextSize(16);e.chosen.setChecked(p.optBoolean("selected",true));add(card,e.chosen,7);
        e.brand=edit("Marka",p.optString("brand"),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);field(card,"Marka",e.brand);
        e.name=edit("Tam ürün adı ve çeşidi",p.optString("name"),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);field(card,"Ürün adı ve çeşidi",e.name);
        e.size=edit("4 L / 800 g / 12 adet",p.optString("size"),InputType.TYPE_CLASS_TEXT);field(card,"Ambalaj miktarı",e.size);
        e.category=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,Data.CATEGORIES);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);e.category.setAdapter(adapter);
        int cat=Data.CATEGORIES.length-1;for(int i=0;i<Data.CATEGORIES.length;i++)if(Data.CATEGORIES[i].equals(p.optString("category"))){cat=i;break;}e.category.setSelection(cat);field(card,"Kategori",e.category);
        e.barcode=edit("EAN/UPC (tahmin edilmez)",p.optString("barcode"),InputType.TYPE_CLASS_NUMBER);field(card,"Barkod (isteğe bağlı)",e.barcode);e.catalogCode=p.optString("catalogCode");
        LinearLayout actions=row();LinearLayout.LayoutParams left=new LinearLayout.LayoutParams(0,-2,1);left.rightMargin=dp(6);actions.addView(button("Barkod çek",false,()->scan(index)),left);actions.addView(button("Katalogda doğrula",false,()->lookup(e)),new LinearLayout.LayoutParams(0,-2,1));add(card,actions,5);
        e.info=text(e.catalogCode.isEmpty()?"Barkod eklemen fiyat eşleşmesini güçlendirir.":"Katalog eşleşmesi onaylandı.",12,GRAY,false);add(card,e.info,8);
        e.target=edit("Örn. 249,90",p.optString("targetText"),InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);field(card,"Hedef fiyat TL (isteğe bağlı)",e.target);
        // Initially add before bottom action when adding a new row.
        if(page.getChildCount()>0&&page.getChildAt(page.getChildCount()-1) instanceof TextView&&((TextView)page.getChildAt(page.getChildCount()-1)).getText().toString().equals("+ Ürün ekle")){
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(10);page.addView(card,page.getChildCount()-1,lp);
        }else add(page,card,10);
    }
    private void scan(int i){
        if(busy)return;pendingIndex=i;
        new AlertDialog.Builder(this).setTitle("Bu ürünün barkodunu oku").setItems(new String[]{"Kamera","Galeri"},(d,w)->{
            try{
                if(w==1){startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),BAR_GALLERY);return;}
                File dir=captureDir();if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException();
                pending=File.createTempFile("capture-",".jpg",dir);Uri u=FileProvider.getUriForFile(this,getPackageName()+".files",pending);
                Intent in=new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT,u).addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION);
                in.setClipData(ClipData.newRawUri("barkod",u));startActivityForResult(in,BAR_CAMERA);
            }catch(Exception ex){if(pending!=null)pending.delete();pending=null;status.setText("Kamera veya galeri açılamadı.");}
        }).setNegativeButton("Vazgeç",null).show();
    }
    @Override protected void onActivityResult(int req,int result,Intent intent){
        super.onActivityResult(req,result,intent);
        if(req!=BAR_CAMERA&&req!=BAR_GALLERY)return;
        File temp=pending;pending=null;int index=pendingIndex;pendingIndex=-1;
        if(result!=RESULT_OK||index<0||index>=entries.size()){if(temp!=null)temp.delete();return;}
        final Entry e=entries.get(index);setBusy(true,"Barkod okunuyor…");
        try{
            InputImage image;
            if(req==BAR_CAMERA&&temp!=null){Bitmap b=PhotoProductActivity.bitmap(temp,1800);if(b==null)throw new IOException();image=InputImage.fromBitmap(b,0);}
            else if(intent!=null&&intent.getData()!=null)image=InputImage.fromFilePath(this,intent.getData());
            else throw new IOException();
            BarcodeScanner scanner=BarcodeScanning.getClient(new BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_EAN_13,Barcode.FORMAT_EAN_8,Barcode.FORMAT_UPC_A,Barcode.FORMAT_ITF).build());
            scanner.process(image).addOnCompleteListener(task->{
                scanner.close();if(temp!=null)temp.delete();if(!alive())return;
                Set<String> codes=new LinkedHashSet<>();if(task.isSuccessful()&&task.getResult()!=null)for(Barcode b:task.getResult())if(ProductMatch.validCode(b.getRawValue()))codes.add(b.getRawValue());
                if(codes.size()!=1){setBusy(false,codes.isEmpty()?"Barkod okunamadı. Yakından tekrar çek.":"Birden fazla barkod görüldü. Sadece seçtiğin ürünü çek.");return;}
                String code=codes.iterator().next();e.barcode.setText(code);e.catalogCode="";e.info.setText("Barkod okundu: "+code);setBusy(false,"Barkod bu ürüne eklendi. Katalogda doğrulayabilirsin.");
            });
        }catch(Exception|OutOfMemoryError ex){if(temp!=null)temp.delete();setBusy(false,"Barkod fotoğrafı okunamadı.");}
    }
    private void lookup(Entry e){
        if(busy)return;String code=val(e.barcode);
        if(!ProductMatch.validCode(code)){e.barcode.setError("Önce geçerli barkod oku veya gir");return;}
        setBusy(true,"Barkod açık katalogla sorgulanıyor…");
        new Thread(()->{List<OpenCatalog.Candidate> matches=Collections.emptyList();String error="";
            try{matches=OpenCatalog.barcode(code);}catch(Exception ex){error="Kataloğa erişilemedi.";}
            List<OpenCatalog.Candidate> list=matches;String failure=error;runOnUiThread(()->{
                if(!alive())return;
                if(!failure.isEmpty()){setBusy(false,failure);return;}if(list.isEmpty()){setBusy(false,"Bu barkod katalogda bulunamadı; ürünü elle doğrula.");return;}
                if(!val(e.barcode).equals(code)){setBusy(false,"Barkod değiştirildi. Yeniden sorgula.");return;}
                OpenCatalog.Candidate c=list.get(0);setBusy(false,"Katalog eşleşmesi bulundu; karşılaştır.");
                new AlertDialog.Builder(this).setTitle("Aynı ürün mü?").setMessage("Katalog: "+c.label()+"\n\nFotoğraftaki ürünün marka, çeşit ve miktarını karşılaştır.")
                  .setNegativeButton("Farklı / vazgeç",null).setPositiveButton("Eşleşiyor",(d,w)->{if(!val(e.barcode).equals(code))return;if(!c.brand.isEmpty())e.brand.setText(c.brand);if(!c.name.isEmpty())e.name.setText(c.name);if(!c.quantity.isEmpty())e.size.setText(c.quantity);e.catalogCode=code;e.info.setText("Katalog eşleşmesi onaylandı.");}).show();
            });
        },"ai-barcode-lookup").start();
    }
    private void save(){
        if(busy||saved)return;
        List<JSONObject> pendingProducts=new ArrayList<>();Set<String> codes=new HashSet<>(),names=new HashSet<>();
        JSONArray existing=new Data(this).load();for(int i=0;i<existing.length();i++){JSONObject o=existing.optJSONObject(i);if(o!=null){String b=o.optString("barcode");if(ProductMatch.validCode(b))codes.add(b);names.add(key(o.optString("brand"),o.optString("name"),o.optString("size")));}}
        for(Entry e:entries){
            if(!e.chosen.isChecked())continue;
            String name=val(e.name),brand=val(e.brand),size=val(e.size),code=val(e.barcode);
            if(name.isEmpty()){e.name.setError("Ürün adı gerekli");e.name.requestFocus();status.setText("Seçtiğin ürünün adını gir.");return;}
            if(!code.isEmpty()&&!ProductMatch.validCode(code)){e.barcode.setError("Geçersiz barkod");e.barcode.requestFocus();status.setText("Barkodu doğrula veya boş bırak.");return;}
            if(!code.isEmpty()&&!codes.add(code)){e.barcode.setError("Bu barkod zaten takipte veya başka seçili üründe var");status.setText("Aynı barkodu iki kez kaydetme.");return;}
            if(code.isEmpty()&&!names.add(key(brand,name,size))){e.name.setError("Bu ürün zaten listede veya başka seçili kartta var");status.setText("Tekrar eden ürünü seçme.");return;}
            String t=val(e.target);Double price=t.isEmpty()?Double.valueOf(0d):PriceReader.parseNumber(t);
            if(price==null){e.target.setError("Geçerli TL tutarı gir");status.setText("Hedef fiyatı düzelt.");return;}
            String id=Data.id();pendingProducts.add(Data.object("id",id,"name",name,"brand",brand,"size",size,"barcode",code,"category",String.valueOf(e.category.getSelectedItem()),"target",price,"sources",new JSONArray(),"catalogSource",!code.isEmpty()&&code.equals(e.catalogCode)?"Open Food Facts ağı":"","photo",photo!=null&&photo.isFile()?id+".img":""));
        }
        if(pendingProducts.isEmpty()){status.setText("En az bir ürün seç.");return;}
        List<File> created=new ArrayList<>();
        try{
            File dir=new File(getFilesDir(),"photos");if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException();
            for(JSONObject p:pendingProducts)if(!p.optString("photo").isEmpty()){
                File dst=new File(dir,p.optString("photo"));created.add(dst);
                try(InputStream in=new FileInputStream(photo);FileOutputStream out=new FileOutputStream(dst)){byte[] buf=new byte[64*1024];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);}
            }
            if(!new Data(this).addBatch(pendingProducts))throw new IOException("Kayıt tamamlanamadı");
            saved=true;Toast.makeText(this,pendingProducts.size()+" ürün takibe eklendi.",Toast.LENGTH_LONG).show();finish();
        }catch(Exception ex){for(File f:created)f.delete();status.setText("Ürünler kaydedilemedi. Boş alanı kontrol edip tekrar dene.");}
    }
    private static String key(String b,String n,String s){return (b+"|"+n+"|"+s).toLowerCase(Locale.forLanguageTag("tr")).replaceAll("\\s+"," ").trim();}
}
