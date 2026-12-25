package com.webstan.evdetasarruf;

import android.Manifest;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import org.json.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class PriceJob extends JobService {
    private static final int JOB_ID=17542;
    private static final AtomicBoolean RUNNING=new AtomicBoolean(false);
    private volatile boolean stop=false;
    static boolean schedule(Context c,boolean on){
      try {
        JobScheduler s=(JobScheduler)c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if(s==null)return false;
        if(!on){s.cancel(JOB_ID);return true;}
        for(JobInfo pending:s.getAllPendingJobs())if(pending.getId()==JOB_ID)return true;
        JobInfo job=new JobInfo.Builder(JOB_ID,new ComponentName(c,PriceJob.class))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(24*60*60*1000L)
            .setPersisted(true).build();
        return s.schedule(job)==JobScheduler.RESULT_SUCCESS;
      }catch(RuntimeException e){
        android.util.Log.e("EvdeTasarruf","Daily price scheduling failed",e);
        return false;
      }
    }
    @Override public boolean onStartJob(JobParameters params){
      stop=false;
      new Thread(()->{try{if(new Data(this).enabled())scan(this,()->stop);}catch(RuntimeException e){android.util.Log.e("EvdeTasarruf","Background scan failed",e);}finally{if(!stop)jobFinished(params,false);}},"price-job").start();
      return true;
    }
    @Override public boolean onStopJob(JobParameters params){stop=true;return true;}
    interface Stop {boolean stopped();}
    static boolean scan(Context c,Stop cancel){
      if(!RUNNING.compareAndSet(false,true))return false;
      Data data=new Data(c);try{
        JSONArray list=data.load();
        for(int i=0;i<list.length()&&!cancel.stopped();i++){
          JSONObject p=list.optJSONObject(i);
          JSONArray arr=p.optJSONArray("sources");
          for(int j=0;arr!=null&&j<arr.length()&&!cancel.stopped();j++){
            JSONObject s=arr.optJSONObject(j);PriceReader.Quote quote=null;String error="";
            try{quote=PriceReader.fetch(s.optString("url"));}
            catch(Exception e){error=e.getMessage()==null?"Bağlantı başarısız":e.getMessage();if(error.length()>120)error=error.substring(0,120);}
            if(cancel.stopped())break;
            Data.Alert a=data.result(p.optString("id"),s.optString("id"),quote,error);
            if(a!=null)notify(c,a);
          }
          // The primary product page can reveal a verified GTIN during this scan.
          if(cancel.stopped())break;
          JSONObject current=data.find(p.optString("id"));if(current==null)continue;
          String barcode=current.optString("barcode");
          if(ProductMatch.validCode(barcode)){
            JSONArray observations=null;String error="";
            try{observations=CommunityPrices.fetch(barcode);}catch(Exception e){error="Açık fiyat kaynağına erişilemedi";}
            if(cancel.stopped())break;
            for(Data.Alert a:data.updateCommunity(current.optString("id"),barcode,observations,error))notify(c,a);
          }

        }
        if(!cancel.stopped())data.done();
        return true;
      }finally{RUNNING.set(false);}
    }
    static void channel(Context c){
      try{
        if(Build.VERSION.SDK_INT>=26){NotificationManager n=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
          if(n!=null)n.createNotificationChannel(new NotificationChannel("discounts","İndirim bildirimleri",NotificationManager.IMPORTANCE_DEFAULT));}
      }catch(RuntimeException e){android.util.Log.e("EvdeTasarruf","Notification channel unavailable",e);}
    }
    static void notify(Context c,Data.Alert a){
      if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
      try{
      channel(c);Intent intent=new Intent(c,MainActivity.class).putExtra("alertItem",a.itemId).putExtra("community",a.url.startsWith("community:"));
      PendingIntent pi=PendingIntent.getActivity(c,(a.itemId+a.url).hashCode(),intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
      Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,"discounts"):new Notification.Builder(c);
      b.setSmallIcon(R.drawable.ic_notice).setContentTitle(a.name).setContentText(a.text).setContentIntent(pi).setAutoCancel(true);
      NotificationManager manager=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
      if(manager!=null)manager.notify((a.name+a.url).hashCode(),b.build());
      }catch(RuntimeException e){android.util.Log.e("EvdeTasarruf","Discount notification unavailable",e);}
    }
}
