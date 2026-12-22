package com.webstan.evdetasarruf;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import androidx.core.content.FileProvider;
import java.io.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONArray;

/** Local-only multimodal capture, model setup, and inference. Runs in :vision. */
public final class AiProductActivity extends Activity {
    static final String EXTRA_RESULTS="suggestions",EXTRA_PHOTO="photo";
    private static final int CAPTURE=901,GALLERY=902,MODEL=903;
    private static final int GREEN=0xff087a5c,DARK=0xff153b30,GRAY=0xff63736d,BG=0xfff3f6f4,WHITE=0xffffffff;
    private static final AtomicBoolean RUNNING=new AtomicBoolean();
    private static final long MAX_PHOTO=25L*1024*1024;
    private File photo,pending;
    private boolean gpu=true,busy=false,submitted=false;
    private volatile boolean cancel=false;
    private String status="";
    private TextView message,modelInfo,analyze,importButton,downloadButton;
    private ProgressBar progress;
    private ImageView preview;
    private LinearLayout page;
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private GradientDrawable bg(int color,int corner){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(corner));return d;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private void add(LinearLayout l,View v,int gap){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(gap);l.addView(v,p);}
    private TextView button(String s,boolean primary,Runnable action){TextView t=text(s,15,primary?WHITE:GREEN,true);t.setGravity(Gravity.CENTER);t.setPadding(dp(12),dp(10),dp(12),dp(10));t.setMinHeight(dp(48));t.setBackground(bg(primary?GREEN:0xffe0f2e9,13));t.setOnClickListener(v->action.run());t.setFocusable(true);return t;}
    private boolean alive(){return !isFinishing()&&!isDestroyed();}
    private File captureDir(){return new File(getCacheDir(),"captures");}
    private File restore(String name){if(name==null||!name.matches("(?:ai-photo|capture)-[A-Za-z0-9-]+\\.jpg"))return null;File f=new File(captureDir(),name);return f.isFile()?f:null;}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        if(b!=null){gpu=b.getBoolean("gpu",true);photo=restore(b.getString("photo"));pending=restore(b.getString("pending"));status=b.getString("status","");}
        build();
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putBoolean("gpu",gpu);b.putString("status",status);if(photo!=null)b.putString("photo",photo.getName());if(pending!=null)b.putString("pending",pending.getName());}
    @Override protected void onDestroy(){cancel=true;if(isFinishing()&&!submitted&&!busy&&photo!=null)photo.delete();super.onDestroy();}
    @Override public void onBackPressed(){
        if(busy){new AlertDialog.Builder(this).setTitle("İşlem sürüyor").setMessage("İşlemi bırakıp ürün listesine dönmek ister misin? İçe aktarma iptal edilir; analiz tamamlanana kadar kaynaklar serbest kalmayabilir.").setNegativeButton("Bekle",null).setPositiveButton("Dön",(d,w)->{cancel=true;finish();}).show();}
        else super.onBackPressed();
    }
    private void build(){
        LinearLayout root=col();root.setBackgroundColor(BG);setContentView(root);
        LinearLayout header=row();header.setPadding(dp(14),dp(10),dp(14),dp(8));
        TextView back=button("‹",false,()->onBackPressed());back.setContentDescription("Geri");header.addView(back,new LinearLayout.LayoutParams(dp(46),dp(46)));
        TextView title=text("Yapay zekâ ile ürün ekle",21,DARK,true);title.setPadding(dp(12),0,0,0);header.addView(title,new LinearLayout.LayoutParams(0,-2,1));root.addView(header);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);page=col();page.setPadding(dp(20),dp(8),dp(20),dp(20));scroll.addView(page);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout modelCard=col();modelCard.setBackground(bg(WHITE,18));modelCard.setPadding(dp(14),dp(14),dp(14),dp(14));
        add(modelCard,text("Gemma 3n E2B",18,DARK,true),4);
        modelInfo=text("",13,GRAY,false);add(modelCard,modelInfo,10);
        downloadButton=button("Resmî model sayfasını aç",false,()->{if(!busy)open(AiModelStore.INFO);});add(modelCard,downloadButton,7);
        importButton=button("Model dosyasını içe aktar",false,()->selectModel());add(modelCard,importButton,8);
        add(modelCard,text("Model dosyası yaklaşık 3,66 GB. İlk kurulumda Hugging Face hesabıyla Google'ın model koşullarını kabul edip belirtilen dosyayı indir ve seç. Gallery uygulamasındaki özel dosya doğrudan okunamaz.",12,GRAY,false),7);
        add(modelCard,button("Gemma koşulları / dosyası",false,()->{if(!busy)open(AiModelStore.PAGE);}),5);
        add(modelCard,button("Yerel modeli kaldır",false,()->removeModel()),0);
        add(page,modelCard,12);
        LinearLayout capture=col();capture.setPadding(dp(14),dp(14),dp(14),dp(14));capture.setBackground(bg(WHITE,18));
        add(capture,text("Ürünlerin fotoğrafı",18,DARK,true),6);
        preview=new ImageView(this);preview.setContentDescription("Ürün fotoğrafı önizlemesi");preview.setScaleType(ImageView.ScaleType.FIT_CENTER);preview.setBackground(bg(0xffe7efe9,12));capture.addView(preview,new LinearLayout.LayoutParams(-1,dp(185)));
        LinearLayout actions=row();
        TextView camera=button("Fotoğraf çek",true,()->capture(false)),gallery=button("Galeriden seç",false,()->capture(true));
        LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(0,-2,1);a.rightMargin=dp(6);a.topMargin=dp(9);actions.addView(camera,a);
        LinearLayout.LayoutParams b=new LinearLayout.LayoutParams(0,-2,1);b.topMargin=dp(9);actions.addView(gallery,b);add(capture,actions,9);
        add(capture,text("Birden fazla ürün aynı karede olabilir. Ambalaj yazısı görünür ve net olsun.",12,GRAY,false),7);
        Switch speed=new Switch(this);speed.setText("GPU kullan (önerilen)");speed.setTextColor(DARK);speed.setChecked(gpu);speed.setOnCheckedChangeListener((v,c)->{if(!busy)gpu=c;else v.setChecked(gpu);});add(capture,speed,10);
        analyze=button("Yapay zekâ ile analiz et",true,()->analyze());add(capture,analyze,8);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);progress.setVisibility(View.GONE);add(capture,progress,5);
        message=text("",13,GRAY,false);add(capture,message,4);
        add(capture,text("Fotoğraf cihazdan çıkmaz. Tanınan bilgiler öneridir; kaydetmeden önce kontrol edeceksin.",12,GRAY,false),0);add(page,capture,12);
        if(photo!=null)showPhoto();
        refresh();
    }
    private void refresh(){
        if(!alive())return;
        boolean ready=AiModelStore.ready(this);
        modelInfo.setText(ready?"Model hazır • Çevrimdışı tanıma":"Model henüz kurulu değil");
        analyze.setAlpha(busy?0.55f:1f);analyze.setEnabled(!busy);
        importButton.setEnabled(!busy);downloadButton.setEnabled(!busy);
        message.setText(status.isEmpty()?"Modeli kur, fotoğrafı seç ve analizi başlat.":status);
    }
    private void setStatus(String s){status=s;if(alive())message.setText(s);}
    private void work(boolean yes,String s){busy=yes;setStatus(s);if(alive()){progress.setVisibility(yes?View.VISIBLE:View.GONE);if(yes)progress.setIndeterminate(true);refresh();}}
    private void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){setStatus("Tarayıcı açılamadı.");}}
    private void selectModel(){
        if(busy)return;
        Intent doc=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);
        try{startActivityForResult(doc,MODEL);}catch(Exception e){setStatus("Dosya seçici açılamadı.");}
    }
    private void removeModel(){
        if(busy||RUNNING.get())return;
        if(!AiModelStore.ready(this)){setStatus("Kurulu model yok.");return;}
        new AlertDialog.Builder(this).setTitle("Yerel model kaldırılsın mı?").setMessage("Ürünlerin silinmez. Yapay zekâ kullanmak için modeli yeniden içe aktarman gerekir.").setNegativeButton("Vazgeç",null)
          .setPositiveButton("Kaldır",(d,w)->{boolean deleted=AiModelStore.model(this).delete();if(deleted){deleteTree(new File(getCacheDir(),"gemma-engine"));setStatus("Yerel model kaldırıldı.");}else setStatus("Model kaldırılamadı.");refresh();}).show();
    }
    private static void deleteTree(File dir){File[] files=dir.listFiles();if(files!=null)for(File f:files){if(f.isDirectory())deleteTree(f);else f.delete();}dir.delete();}
    private void capture(boolean fromGallery){
        if(busy)return;
        try{
            if(fromGallery){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,GALLERY);return;}
            File dir=captureDir();if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException();
            pending=File.createTempFile("capture-",".jpg",dir);Uri u=FileProvider.getUriForFile(this,getPackageName()+".files",pending);
            Intent in=new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT,u).addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION);
            in.setClipData(ClipData.newRawUri("ürünler",u));startActivityForResult(in,CAPTURE);
        }catch(Exception e){if(pending!=null){pending.delete();pending=null;}setStatus("Kamera veya galeri açılamadı.");}
    }
    private void showPhoto(){try{Bitmap b=PhotoProductActivity.bitmap(photo,700);if(b!=null)preview.setImageBitmap(b);}catch(Exception ignored){}}
    @Override protected void onActivityResult(int req,int result,Intent intent){
        super.onActivityResult(req,result,intent);
        if(result!=RESULT_OK){if(req==CAPTURE&&pending!=null){pending.delete();pending=null;}return;}
        if(req==MODEL&&intent!=null&&intent.getData()!=null){importModel(intent.getData());return;}
        if(req!=CAPTURE&&req!=GALLERY)return;
        File cameraFile=req==CAPTURE?pending:null;pending=null;
        Uri selected=req==GALLERY&&intent!=null?intent.getData():null;
        if(cameraFile==null&&selected==null)return;
        work(true,"Fotoğraf hazırlanıyor…");
        new Thread(()->{
            File raw=cameraFile,normalized=null;
            try{
                File dir=captureDir();if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException();
                if(raw==null){
                    raw=File.createTempFile("capture-",".jpg",dir);
                    try(InputStream in=getContentResolver().openInputStream(selected);FileOutputStream out=new FileOutputStream(raw)){
                        if(in==null)throw new IOException();byte[] buf=new byte[64*1024];long total=0;int n;while((n=in.read(buf))!=-1){total+=n;if(total>MAX_PHOTO)throw new IOException("Fotoğraf çok büyük");out.write(buf,0,n);}
                    }
                }
                if(raw.length()==0||raw.length()>MAX_PHOTO)throw new IOException();
                Bitmap bmp=PhotoProductActivity.bitmap(raw,1400);if(bmp==null)throw new IOException();
                int w=bmp.getWidth(),h=bmp.getHeight();float scale=Math.min(1f,1600f/Math.max(w,h));
                if(scale<1){Bitmap smaller=Bitmap.createScaledBitmap(bmp,Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)),true);if(smaller!=bmp){bmp.recycle();bmp=smaller;}}
                normalized=File.createTempFile("ai-photo-",".jpg",dir);
                try(FileOutputStream out=new FileOutputStream(normalized)){if(!bmp.compress(Bitmap.CompressFormat.JPEG,93,out))throw new IOException();}
                bmp.recycle();
                final File chosen=normalized;
                runOnUiThread(()->{if(!alive()){chosen.delete();return;}if(photo!=null)photo.delete();photo=chosen;showPhoto();work(false,"Fotoğraf hazır. Analiz edebilirsin.");});
                normalized=null;
            }catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(alive())work(false,"Fotoğraf hazırlanamadı. Daha küçük ve net bir fotoğraf dene.");});}
            finally{if(raw!=null)raw.delete();if(normalized!=null)normalized.delete();}
        },"prepare-ai-photo").start();
    }
    private void importModel(Uri uri){
        if(busy||!RUNNING.compareAndSet(false,true))return;
        cancel=false;work(true,"Model içe aktarılıyor… Uygulamayı açık tut.");
        progress.setIndeterminate(false);progress.setProgress(0);
        new Thread(()->{
            String outcome;
            try{AiModelStore.importModel(this,uri,pct->runOnUiThread(()->{if(alive()){progress.setProgress(pct);setStatus("Model aktarılıyor: %"+pct);}}),()->cancel);outcome="Model kuruldu. Artık fotoğrafları çevrimdışı analiz edebilirsin.";}
            catch(Exception e){outcome=e.getMessage()==null?"Model içe aktarılamadı.":e.getMessage();}
            finally{RUNNING.set(false);}
            String result=outcome;runOnUiThread(()->{if(alive())work(false,result);});
        },"import-gemma").start();
    }
    private void analyze(){
        if(busy)return;
        if(!AiModelStore.ready(this)){setStatus("Önce resmî Gemma model dosyasını içe aktar.");return;}
        if(photo==null||!photo.isFile()){setStatus("Önce fotoğraf çek veya galeriden seç.");return;}
        if(!RUNNING.compareAndSet(false,true)){setStatus("Önceki işlem henüz bitmedi.");return;}
        cancel=false;boolean requestedGpu=gpu;File selectedPhoto=photo;
        work(true,"Model hazırlanıyor ve fotoğraf analiz ediliyor… Bu işlem 30–90 saniye veya daha uzun sürebilir.");
        new Thread(()->{
            String raw=null,error="";boolean usedGpu=requestedGpu;
            try{
                File cache=new File(getCacheDir(),"gemma-engine");
                try{raw=LocalVision.run(AiModelStore.model(this),selectedPhoto,cache,requestedGpu);}
                catch(Exception|LinkageError e){
                    if(!requestedGpu||cancel)throw e;
                    usedGpu=false;runOnUiThread(()->{if(alive())setStatus("GPU kullanılamadı. CPU ile tekrar deneniyor…");});
                    raw=LocalVision.run(AiModelStore.model(this),selectedPhoto,cache,false);
                }
            }catch(Exception|LinkageError|OutOfMemoryError ex){android.util.Log.w("EvdeTasarruf","Local vision failed",ex);error="Yapay zekâ çalıştırılamadı. CPU seçerek yeniden dene veya klasik ürün eklemeyi kullan.";}
            finally{RUNNING.set(false);}
            final String failure=error;final boolean actualGpu=usedGpu;final JSONArray suggestions=AiSuggestions.parse(raw);
            runOnUiThread(()->{
                if(!alive()||cancel){selectedPhoto.delete();return;}
                if(!failure.isEmpty()){work(false,failure);return;}
                if(suggestions.length()==0){work(false,"Okunabilir ürün önerisi bulunamadı. Daha net bir fotoğrafla tekrar dene.");return;}
                usedResult(suggestions,selectedPhoto,actualGpu);
            });
        },"local-product-vision").start();
    }
    private void usedResult(JSONArray suggestions,File f,boolean gpuUsed){
        Intent data=new Intent().putExtra(EXTRA_RESULTS,suggestions.toString()).putExtra(EXTRA_PHOTO,f.getName()).putExtra("gpu",gpuUsed);
        submitted=true;busy=false;setResult(RESULT_OK,data);finish();
    }
}
