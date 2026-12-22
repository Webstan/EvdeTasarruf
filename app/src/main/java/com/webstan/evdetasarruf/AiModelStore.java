package com.webstan.evdetasarruf;

import android.content.Context;
import android.net.Uri;
import android.os.StatFs;
import android.provider.OpenableColumns;
import android.database.Cursor;
import java.io.*;

/** The official gated model is user-selected, never downloaded with a bundled token. */
final class AiModelStore {
    static final String NAME="gemma-3n-E2B-it-int4.litertlm";
    static final long SIZE=3655827456L;
    static final long MIN_FREE=SIZE+1000L*1000*1000;
    static final String PAGE="https://huggingface.co/google/gemma-3n-E2B-it-litert-lm/resolve/ba9ca88da013b537b6ed38108be609b8db1c3a16/"+NAME+"?download=true";
    static final String INFO="https://huggingface.co/google/gemma-3n-E2B-it-litert-lm";
    interface Progress{void update(int percent);}
    interface Cancel{boolean cancelled();}
    static File model(Context c){return new File(new File(c.getFilesDir(),"models"),NAME);}
    static boolean ready(Context c){File f=model(c);return f.isFile()&&f.length()==SIZE;}
    static long selectedSize(Context c,Uri uri){
        try(Cursor row=c.getContentResolver().query(uri,new String[]{OpenableColumns.SIZE},null,null,null)){
            if(row!=null&&row.moveToFirst()&&!row.isNull(0))return row.getLong(0);
        }catch(Exception ignored){}
        return -1;
    }
    static void importModel(Context c,Uri uri,Progress progress,Cancel cancel)throws IOException {
        File dest=model(c),dir=dest.getParentFile();
        if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Model klasörü oluşturulamadı");
        long declared=selectedSize(c,uri);
        if(declared>=0&&declared!=SIZE)throw new IOException("Beklenen Gemma 3n E2B dosyası 3.655.827.456 bayt. Seçilen dosya farklı veya eksik.");
        if(new StatFs(dir.getAbsolutePath()).getAvailableBytes()<MIN_FREE)throw new IOException("Model ve önbellek için en az 4,7 GB ek boş alan gerekiyor.");
        File temp=new File(dir,"import.part");
        if(temp.exists()&&!temp.delete())throw new IOException("Önceki geçici dosya temizlenemedi.");
        long total=0;int last=-1;
        try {
            try(InputStream in=c.getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(temp)){
                if(in==null)throw new IOException("Model dosyasına erişilemedi.");
                byte[] buf=new byte[1024*1024];int n;
                while((n=in.read(buf))!=-1){
                    if(cancel.cancelled())throw new IOException("İçe aktarma iptal edildi.");
                    total+=n;if(total>SIZE)throw new IOException("Model dosyası beklenenden büyük.");
                    out.write(buf,0,n);
                    int pct=(int)(total*100L/SIZE);if(pct!=last){last=pct;progress.update(pct);}
                }
                out.getFD().sync();
            }
            if(total!=SIZE||cancel.cancelled())throw new IOException("Dosya tamamlanmadı.");
            // Same-filesystem rename atomically replaces the prior model only after complete copy.
            if(!temp.renameTo(dest))throw new IOException("Model kaydedilemedi.");
        }finally{if(temp.exists())temp.delete();}
    }
}
