package com.bilirebuild.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 轻量图片加载：内存 LRU + 磁盘缓存 + 采样解码。 */
public final class ImageLoader {

    private static final LruCache<String, Bitmap> MEM = new LruCache<String, Bitmap>(24 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };
    private static final ExecutorService POOL = Executors.newFixedThreadPool(4);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static File dir;

    private ImageLoader() {
    }

    public static void init(Context ctx) {
        if (dir == null) {
            dir = new File(ctx.getApplicationContext().getCacheDir(), "img");
            if (!dir.exists()) dir.mkdirs();
        }
    }

    public static void load(ImageView iv, String url) {
        load(iv, url, 0);
    }

    public static void load(final ImageView iv, final String url, final int radiusPx) {
        final String u = C.fix(url);
        if (u.isEmpty()) {
            iv.setImageDrawable(null);
            return;
        }
        iv.setTag(u);
        Bitmap cached = MEM.get(u);
        if (cached != null) {
            iv.setImageBitmap(cached);
            return;
        }
        iv.setImageDrawable(Ui.round(C.CARD2, radiusPx));
        POOL.execute(new Runnable() {
            @Override
            public void run() {
                final Bitmap bm = loadSync(u);
                if (bm == null) return;
                MEM.put(u, bm);
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        if (u.equals(iv.getTag())) iv.setImageBitmap(bm);
                    }
                });
            }
        });
    }

    private static Bitmap loadSync(String url) {
        try {
            String name = Wbi.md5(url);
            File f = new File(dir, name);
            if (f.exists() && f.length() > 0) {
                Bitmap b = decode(f.getAbsolutePath(), 720);
                if (b != null) return b;
            }
            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(12000);
            conn.setReadTimeout(18000);
            conn.setRequestProperty("User-Agent", C.UA);
            conn.setRequestProperty("Referer", C.REFERER);
            conn.setRequestProperty("Accept", "image/*");
            if (conn.getResponseCode() >= 400) return null;
            InputStream in = conn.getInputStream();
            File tmp = new File(dir, name + ".tmp");
            FileOutputStream fos = new FileOutputStream(tmp);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
            fos.close();
            in.close();
            conn.disconnect();
            if (!tmp.renameTo(f)) {
                tmp.delete();
                return null;
            }
            return decode(f.getAbsolutePath(), 720);
        } catch (Exception e) {
            return null;
        }
    }

    private static Bitmap decode(String path, int targetWidth) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, o);
            int sample = 1;
            while (o.outWidth / (sample * 2) >= targetWidth) sample *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            o2.inPreferredConfig = Bitmap.Config.RGB_565;
            return BitmapFactory.decodeFile(path, o2);
        } catch (Throwable t) {
            return null;
        }
    }

    public static void clearDisk(Context ctx) {
        File d = new File(ctx.getCacheDir(), "img");
        File[] fs = d.listFiles();
        if (fs != null) {
            for (File f : fs) f.delete();
        }
        MEM.evictAll();
    }
}
