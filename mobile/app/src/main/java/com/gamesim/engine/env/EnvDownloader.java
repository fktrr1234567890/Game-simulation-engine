package com.gamesim.engine.env;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * 真下载：把环境包从仓库拉到手机上（HttpURLConnection，带进度回调）。
 * 网络请求放在后台线程，进度和结果回主线程。
 */
public final class EnvDownloader {

    public interface Listener {
        void onProgress(int percent, long bytes, long total);

        void onDone(File file);

        void onError(String message);
    }

    private final Handler main = new Handler(Looper.getMainLooper());

    /** 下载并落盘到 filesDir/envs/<id>/pack.json。 */
    public void download(final Context context, final EnvPack pack, final Listener listener) {
        final Context app = context.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                File target = EnvStore.packFile(app, pack.id);
                File tmp = new File(target.getPath() + ".part");
                try {
                    File dir = EnvStore.packDir(app, pack.id);
                    if (!dir.exists() && !dir.mkdirs()) {
                        throw new IOException("无法创建目录 " + dir);
                    }

                    conn = (HttpURLConnection) new URL(pack.downloadUrl()).openConnection();
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(30000);
                    conn.setRequestProperty("User-Agent", "GameSimulationEngine/1.0");
                    conn.setInstanceFollowRedirects(true);
                    conn.connect();

                    int code = conn.getResponseCode();
                    if (code != HttpURLConnection.HTTP_OK) {
                        throw new IOException("服务器返回 " + code);
                    }

                    long total = conn.getContentLength();
                    InputStream in = conn.getInputStream();
                    FileOutputStream out = new FileOutputStream(tmp);
                    byte[] buffer = new byte[8192];
                    long done = 0;
                    int lastPercent = -1;
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                        done += read;
                        int percent = total > 0 ? (int) (done * 100 / total) : -1;
                        if (percent != lastPercent) {
                            lastPercent = percent;
                            notifyProgress(listener, percent, done, total);
                        }
                    }
                    out.flush();
                    out.close();
                    in.close();

                    if (tmp.length() <= 0) {
                        throw new IOException("下载内容为空");
                    }
                    if (target.exists() && !target.delete()) {
                        throw new IOException("覆盖旧环境包失败");
                    }
                    if (!tmp.renameTo(target)) {
                        throw new IOException("环境包写入失败");
                    }
                    notifyDone(listener, target);
                } catch (final IOException e) {
                    if (tmp.exists()) {
                        //noinspection ResultOfMethodCallIgnored
                        tmp.delete();
                    }
                    notifyError(listener, e.getMessage() == null ? "网络异常" : e.getMessage());
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
            }
        }, "env-download").start();
    }

    private void notifyProgress(final Listener listener, final int percent, final long done,
                                final long total) {
        main.post(new Runnable() {
            @Override
            public void run() {
                listener.onProgress(percent, done, total);
            }
        });
    }

    private void notifyDone(final Listener listener, final File file) {
        main.post(new Runnable() {
            @Override
            public void run() {
                listener.onDone(file);
            }
        });
    }

    private void notifyError(final Listener listener, final String message) {
        main.post(new Runnable() {
            @Override
            public void run() {
                listener.onError(message);
            }
        });
    }
}
