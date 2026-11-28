package com.fantasyoverlay.tv.overlay;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.util.Log;
import android.util.LruCache;
import android.widget.ImageView;

import com.fantasyoverlay.tv.net.Http;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Loads portraits and avatars with a memory cache and a disk cache, off the main thread.
 * Only HTTPS images from the Sleeper CDN are fetched.
 */
final class ImageLoader {
    private static final String TAG = "ImageLoader";
    private static final String ALLOWED_PREFIX = "https://sleepercdn.com/";
    private static final int MEMORY_CACHE_ENTRIES = 48;
    private static final int THREADS = 2;

    private final File cacheDir;
    private final Handler ui;
    private final ExecutorService workers = Executors.newFixedThreadPool(THREADS);
    private final LruCache<String, Bitmap> memory = new LruCache<>(MEMORY_CACHE_ENTRIES);

    ImageLoader(Context context, Handler ui) {
        this.cacheDir = context.getCacheDir();
        this.ui = ui;
    }

    /**
     * Shows {@code url} in {@code view} once loaded. If the view is reused for another image
     * in the meantime, the stale result is dropped.
     */
    void load(ImageView view, String url) {
        if (url == null || !url.startsWith(ALLOWED_PREFIX)) {
            view.setTag(null);
            return;
        }
        String key = cacheKey(url);
        view.setTag(key);
        Bitmap cached = memory.get(key);
        if (cached != null) {
            view.setImageBitmap(cached);
            return;
        }
        workers.execute(() -> {
            Bitmap bitmap = fetch(key, url);
            if (bitmap != null) {
                ui.post(() -> {
                    if (key.equals(view.getTag())) {
                        view.setImageBitmap(bitmap);
                    }
                });
            }
        });
    }

    /** A file-safe key derived from the URL, so different images never share a cache entry. */
    private static String cacheKey(String url) {
        String tail = url.substring(url.lastIndexOf('/') + 1).replaceAll("[^A-Za-z0-9_-]", "_");
        if (tail.length() > 40) {
            tail = tail.substring(0, 40);
        }
        return "img-" + Integer.toHexString(url.hashCode()) + "-" + tail;
    }

    void shutdown() {
        workers.shutdownNow();
    }

    private Bitmap fetch(String key, String url) {
        File file = new File(cacheDir, key + ".img");
        try {
            Bitmap bitmap = file.exists() ? BitmapFactory.decodeFile(file.getAbsolutePath()) : null;
            if (bitmap == null) {
                Http.download(url, file);
                bitmap = BitmapFactory.decodeFile(file.getAbsolutePath());
            }
            if (bitmap != null) {
                memory.put(key, bitmap);
            }
            return bitmap;
        } catch (IOException e) {
            Log.w(TAG, "Image unavailable: " + key, e);
            return null;
        }
    }
}
