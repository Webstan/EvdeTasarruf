package com.webstan.evdetasarruf;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import androidx.core.content.FileProvider;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.io.*;
import java.util.*;
import org.json.*;

public final class PhotoProductActivity extends Activity {
    private static final int GREEN=0xff087a5c,DARK=0xff153b30,GRAY=0xff63736d,BG=0xfff3f6f4,WHITE=0xffffffff;
    private static final int CAMERA=612,GALLERY=613;
    private LinearLayout page;
    private TextView status,ocr,save,lookup;
    private ImageView preview;
    private EditText name,brand,quantity,barcode,target;
    private Spinner category;
    private File front,pending;
    private boolean backScan=false,busy=false;
    private String catalogSource="";
    private final long maxBytes=25L*1024*1024;
    private int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    private LinearLayout col(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);return v;}
    private LinearLayout row(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.HORIZONTAL);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
    private GradientDrawable bg(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private TextView button(String s,boolean primary,Runnable action){TextView t=text(s,15,primary?WHITE:GREEN,true);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));t.setPadding(dp(8),dp(9),dp(8),dp(9));t.setBackground(bg(primary?GREEN:0xffe0f2e9,13));t.setOnClickListener(v->action.run());t.setFocusable(true);return t;}
    private void add(LinearLayout l,View v,int gap){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(gap);l.addView(v,p);}
    private void field(String label,View value){add(page,text(label,13,DARK,true),2);add(page,value,12);}
    private EditText edit(String hint,String val,int type){EditText e=new EditText(this);e.setTextSize(16);e.setSingleLine(true);e.setInputType(type);e.setHint(hint);e.setText(val);return e;}
    private String restored(Bundle b,String key){return b==null?"":b.getString(key,"");}
    @Override public void onCreate(Bundle b){
       super.onCreate(b);if(b!=null){String p=b.getString("front");String pendingPath=b.getString("pending");if(p!=null)front=new File(p);if(pendingPath!=null)pending=new File(pendingPath);backScan=b.getBoolean("back");catalogSource=b.getString("catalog","");}
       LinearLayout root=col();root.setBackgroundColor(BG);setContentView(root);
       LinearLayout header=row();header.setPadding(dp(14),dp(10),dp(14),dp(8));
       TextView back=button("‹",false,()->finish());back.setContentDescription("Geri");header.addView(back,new LinearLayout.LayoutParams(dp(46),dp(46)));
       TextView title=text("Fotoğrafla ürün ekle",21,DARK,true);title.setPadding(dp(12),0,0,0);header.addView(title,new LinearLayout.LayoutParams(0,-2,1));root.addView(header);
       ScrollView sc=new ScrollView(this);sc.setFillViewport(true);
       page=col();page.setPadding(dp(20),dp(8),dp(20),dp(22));sc.addView(page);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
       LinearLayout card=col();card.setBackground(bg(WHITE,18));card.setPadding(dp(14),dp(14),dp(14),dp(14));
       preview=new ImageView(this);preview.setContentDescription("Seçilen ev ürünü fotoğrafı");preview.setScaleType(ImageView.ScaleType.FIT_CENTER);preview.setBackground(bg(0xffe7efe9,12));card.addView(preview,new LinearLayout.LayoutParams(-1,dp(190)));
       LinearLayout actions=row();TextView photo=button("Fotoğraf çek",true,()->chooseCamera(false)),gallery=button("Galeriden seç",false,()->chooseGallery(false));
       LinearLayout.LayoutParams first=new LinearLayout.LayoutParams(0,-2,1);first.rightMargin=dp(8);first.topMargin=dp(10);actions.addView(photo,first);LinearLayout.LayoutParams second=new LinearLayout.LayoutParams(0,-2,1);second.topMargin=dp(10);actions.addView(gallery,second);add(card,actions,8);
       add(card,button("Barkodun ayrı fotoğrafını ekle",false,()->new AlertDialog.Builder(this).setTitle("Barkod fotoğrafı").setItems(new String[]{"Kamera","Galeri"},(d,w)->{if(w==0)chooseCamera(true);else chooseGallery(true);}).show()),8);
       status=text(restored(b,"status").isEmpty()?"Ürünün ön yüzünü net çek. Barkod arka yüzdeyse ikinci fotoğrafı ekle.":restored(b,"status"),13,GRAY,false);add(card,status,3);
       ocr=text(restored(b,"ocr"),12,GRAY,false);ocr.setMaxLines(4);add(card,ocr,0);add(page,card,16);
       add(page,text("Ürün bilgilerini doğrula",19,DARK,true),8);
       category=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,Data.CATEGORIES);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);category.setAdapter(adapter);if(b!=null)category.setSelection(Math.max(0,Math.min(Data.CATEGORIES.length-1,b.getInt("category",0))));field("Kategori",category);
       name=edit("Örn. Bebek maması",restored(b,"name"),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);field("Ürün adı",name);
       brand=edit("Örn. Aptamil",restored(b,"brand"),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);field("Marka",brand);
       quantity=edit("Örn. 800 g / 4 kg / 6 x 1 L",restored(b,"quantity"),InputType.TYPE_CLASS_TEXT);field("Ambalaj miktarı",quantity);
       barcode=edit("EAN / UPC",restored(b,"barcode"),InputType.TYPE_CLASS_NUMBER);field("Barkod (varsa)",barcode);
       lookup=button("Açık ürün kataloğunda ara",false,()->lookup(false));add(page,lookup,7);
       add(page,text("Fotoğraf cihazda kalır. Aramada yalnızca onayladığın ürün adı, marka, miktar veya barkod gönderilir. Katalog eşleşmesini doğrula.",12,GRAY,false),17);
       target=edit("Örn. 249,90",restored(b,"target"),InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);field("Hedef fiyat TL (isteğe bağlı)",target);
       save=button("Ürünü takip listesine kaydet",true,()->save());add(page,save,0);
       if(front!=null&&front.isFile())showPreview(front);
    }
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);
       if(front!=null)out.putString("front",front.getAbsolutePath());if(pending!=null)out.putString("pending",pending.getAbsolutePath());
       out.putBoolean("back",backScan);out.putString("catalog",catalogSource);out.putString("status",status.getText().toString());out.putString("ocr",ocr.getText().toString());
       out.putInt("category",category.getSelectedItemPosition());out.putString("name",value(name));out.putString("brand",value(brand));out.putString("quantity",value(quantity));out.putString("barcode",value(barcode));out.putString("target",value(target));
    }
    private String value(EditText e){return e.getText().toString().trim();}
    private File temp() throws IOException {File dir=new File(getCacheDir(),"captures");if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Fotoğraf klasörü açılamadı");return File.createTempFile("capture-",".jpg",dir);}
    private void chooseCamera(boolean back){
      if(busy)return;backScan=back;
      try{
         pending=temp();Uri uri=FileProvider.getUriForFile(this,getPackageName()+".files",pending);
         Intent i=new Intent(MediaStore.ACTION_IMAGE_CAPTURE);i.putExtra(MediaStore.EXTRA_OUTPUT,uri);
         i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);i.setClipData(ClipData.newRawUri("ürün fotoğrafı",uri));
         startActivityForResult(i,CAMERA);
      }catch(Exception e){if(pending!=null)pending.delete();pending=null;status.setText("Kamera açılamadı. Galeriden fotoğraf ekleyebilirsin.");}
    }
    private void chooseGallery(boolean back){
      if(busy)return;backScan=back;
      Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
      try{startActivityForResult(i,GALLERY);}catch(Exception e){status.setText("Fotoğraf seçici açılamadı.");}
    }
    @Override protected void onActivityResult(int request,int result,Intent intent){
      super.onActivityResult(request,result,intent);
      if(request!=CAMERA&&request!=GALLERY)return;
      if(result!=RESULT_OK){if(request==CAMERA&&pending!=null){pending.delete();pending=null;}return;}
      try{
        File photo;
        if(request==CAMERA){photo=pending;pending=null;}
        else {if(intent==null||intent.getData()==null)return;photo=temp();try(InputStream in=getContentResolver().openInputStream(intent.getData())){if(in==null)throw new IOException("Fotoğraf açılamadı");copy(in,photo,maxBytes);}}
        if(photo==null||!photo.isFile()||photo.length()==0||photo.length()>maxBytes)throw new IOException("Geçersiz veya çok büyük fotoğraf");
        boolean barcodeOnly=backScan&&front!=null;
        if(!barcodeOnly){if(front!=null&&!front.equals(photo))front.delete();front=photo;showPreview(front);}
        analyze(photo,barcodeOnly);
      }catch(Exception e){status.setText("Fotoğraf okunamadı. Daha küçük veya net bir fotoğraf dene.");}
    }
    private static void copy(InputStream in,File out,long limit)throws IOException{
       try(OutputStream stream=new FileOutputStream(out)){byte[] buf=new byte[16*1024];int read;long total=0;while((read=in.read(buf))!=-1){total+=read;if(total>limit)throw new IOException("Maksimum fotoğraf boyutu 25 MB");stream.write(buf,0,read);}}
       catch(IOException e){out.delete();throw e;}
    }
    static Bitmap bitmap(File file,int max){
      BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;BitmapFactory.decodeFile(file.getAbsolutePath(),opts);
      if(opts.outWidth<=0||opts.outHeight<=0)return null;opts.inSampleSize=1;
      while(Math.max(opts.outWidth,opts.outHeight)/opts.inSampleSize>max*2)opts.inSampleSize*=2;
      opts.inJustDecodeBounds=false;Bitmap b=BitmapFactory.decodeFile(file.getAbsolutePath(),opts);if(b==null)return null;
      try{int rot=new ExifInterface(file.getAbsolutePath()).getAttributeInt(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_NORMAL);Matrix m=new Matrix();
        if(rot==ExifInterface.ORIENTATION_ROTATE_90)m.postRotate(90);else if(rot==ExifInterface.ORIENTATION_ROTATE_180)m.postRotate(180);else if(rot==ExifInterface.ORIENTATION_ROTATE_270)m.postRotate(270);else if(rot==ExifInterface.ORIENTATION_FLIP_HORIZONTAL)m.postScale(-1,1);else if(rot==ExifInterface.ORIENTATION_FLIP_VERTICAL)m.postScale(1,-1);
        if(!m.isIdentity())b=Bitmap.createBitmap(b,0,0,b.getWidth(),b.getHeight(),m,true);
      }catch(Exception ignored){}
      return b;
    }
    private void showPreview(File f){Bitmap b=bitmap(f,700);if(b!=null)preview.setImageBitmap(b);}
    private void working(boolean b,String message){busy=b;status.setText(message);save.setEnabled(!b);lookup.setEnabled(!b);save.setAlpha(b?0.5f:1f);lookup.setAlpha(b?0.5f:1f);}
    private void analyze(File photo,boolean barcodeOnly){
       Bitmap bitmap=bitmap(photo,1800);if(bitmap==null){status.setText("Fotoğraf çözümlenemedi.");return;}
       working(true,"Ambalaj ve barkod cihazda okunuyor…");
       BarcodeScanner scanner=BarcodeScanning.getClient(new BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_EAN_13,Barcode.FORMAT_EAN_8,Barcode.FORMAT_UPC_A,Barcode.FORMAT_UPC_E,Barcode.FORMAT_ITF).build());
       TextRecognizer recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
       InputImage image=InputImage.fromBitmap(bitmap,0);
       Task<List<Barcode>> codes=scanner.process(image);
       Task<Text> words=recognizer.process(image);
       Tasks.whenAllComplete(codes,words).addOnCompleteListener(task->{
          scanner.close();recognizer.close();if(barcodeOnly)photo.delete();
          if(isFinishing()||isDestroyed())return;
          String code="";
          if(codes.isSuccessful()&&codes.getResult()!=null)for(Barcode b:codes.getResult()){String raw=b.getRawValue();if(ProductMatch.validCode(raw)){code=raw;break;}}
          if(!barcodeOnly&&words.isSuccessful()&&words.getResult()!=null){String raw=words.getResult().getText();ocr.setText(raw.isEmpty()?"Ambalaj metni okunamadı.":"Okunan: "+raw.substring(0,Math.min(300,raw.length())).replace('\n',' '));
            if(value(name).isEmpty())name.setText(ProductMatch.suggestName(raw));
            if(value(quantity).isEmpty())quantity.setText(ProductMatch.quantity(raw));
          }
          if(!code.isEmpty()){barcode.setText(code);working(false,"Barkod okundu. Katalog sorgulanıyor…");lookup(true);}
          else working(false,"Ürün bilgilerini kontrol et. Barkod görünmüyorsa arka yüzü çekebilir veya elle girebilirsin.");
       });
    }
    private void lookup(boolean automatic){
      if(busy)return;
      final String code=value(barcode);
      if(!code.isEmpty()&&!ProductMatch.validCode(code)){barcode.setError("Barkodu kontrol et");return;}
      final String query=(value(brand)+" "+value(name)+" "+value(quantity)).trim();
      if(code.isEmpty()&&query.length()<3){name.setError("Ürün adını gir");return;}
      final String cat=String.valueOf(category.getSelectedItem());
      working(true,code.isEmpty()?"Ürün kataloğunda aranıyor…":"Barkodla ürün aranıyor…");
      new Thread(()->{
        List<OpenCatalog.Candidate> matches=Collections.emptyList();String error="";
        try{matches=code.isEmpty()?OpenCatalog.search(query,cat):OpenCatalog.barcode(code);}
        catch(Exception e){error="Katalog erişilemedi. Ürün bilgilerini elle kaydedebilirsin.";}
        List<OpenCatalog.Candidate> results=matches;String failure=error;
        runOnUiThread(()->{if(isFinishing()||isDestroyed())return;
           if(!failure.isEmpty()){working(false,failure);return;}
           if(results.isEmpty()){working(false,"Katalogda eşleşme bulunamadı. Fotoğraf ve ürün bilgilerini yine kaydedebilirsin.");return;}
           working(false,"Katalog eşleşmesini kontrol et ve doğru ürünü seç.");showCandidates(results);
        });
      },"catalog-search").start();
    }
    private void showCandidates(List<OpenCatalog.Candidate> matches){
      LinearLayout options=col();options.setPadding(dp(12),dp(4),dp(12),dp(8));
      ScrollView scroll=new ScrollView(this);scroll.addView(options);
      AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Ürün eşleşmeleri").setView(scroll).setNegativeButton("Vazgeç",null).create();
      for(OpenCatalog.Candidate candidate:matches){
         LinearLayout r=row();r.setPadding(dp(5),dp(8),dp(5),dp(8));ImageView thumb=new ImageView(this);thumb.setContentDescription("Katalog ürün fotoğrafı");thumb.setScaleType(ImageView.ScaleType.FIT_CENTER);thumb.setBackground(bg(BG,8));r.addView(thumb,new LinearLayout.LayoutParams(dp(70),dp(76)));
         TextView desc=text(candidate.label(),14,DARK,true);desc.setPadding(dp(10),0,0,0);r.addView(desc,new LinearLayout.LayoutParams(0,-2,1));
         r.setOnClickListener(v->{name.setText(candidate.name);brand.setText(candidate.brand);quantity.setText(candidate.quantity);barcode.setText(candidate.barcode);catalogSource="Open Food Facts ağı";status.setText("Eşleşme seçildi. Ambalaj miktarını kontrol edip kaydet.");dialog.dismiss();});add(options,r,5);
         if(!candidate.image.isEmpty())new Thread(()->{try{byte[] bytes=OpenCatalog.thumbnail(candidate.image);if(bytes==null)return;Bitmap b=BitmapFactory.decodeByteArray(bytes,0,bytes.length);runOnUiThread(()->{if(dialog.isShowing()&&b!=null)thumb.setImageBitmap(b);});}catch(Exception ignored){}},"catalog-image").start();
      }
      add(options,text("Katalog verileri ve fotoğrafları: Open Food Facts ağı. Eşleşmeler öneridir; gerçek ambalajı doğrula.",12,GRAY,false),3);dialog.show();
    }
    private void save(){
      if(busy)return;
      if(front==null||!front.isFile()){status.setText("Ürünün fotoğrafını çek veya galeriden seç.");return;}
      String n=value(name);if(n.isEmpty()){name.setError("Ürün adı gerekli");return;}
      String code=value(barcode);if(!code.isEmpty()&&!ProductMatch.validCode(code)){barcode.setError("Geçerli EAN / UPC barkodu gir veya boş bırak");return;}
      String t=value(target);Double targetValue=t.isEmpty()?Double.valueOf(0):PriceReader.parseNumber(t);if(targetValue==null){target.setError("TL tutarını kontrol et");return;}
      try{
        String id=Data.id();File photos=new File(getFilesDir(),"photos");if(!photos.isDirectory()&&!photos.mkdirs())throw new IOException();
        File file=new File(photos,id+".img");try(InputStream in=new FileInputStream(front)){copy(in,file,maxBytes);}
        JSONObject item=Data.object("id",id,"name",n,"category",String.valueOf(category.getSelectedItem()),"brand",value(brand),"size",value(quantity),"target",targetValue,"barcode",code,"photo",file.getName(),"catalogSource",catalogSource,"sources",new JSONArray());
        new Data(this).put(item);front.delete();front=null;
        Toast.makeText(this,"Ürün ve fotoğraf kaydedildi.",Toast.LENGTH_SHORT).show();finish();
      }catch(Exception e){status.setText("Ürün fotoğrafı kaydedilemedi. Tekrar dene.");}
    }
}
