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
import java.util.ArrayList;
import java.util.List;

/**
 * 真下载：把环境包里的每个文件依次拉到手机上（HttpURLConnection，带进度回调）。
 * 全部下完再写一个 installed.flag，之后才算「环境就绪」。
 */
public final class EnvDownloader {

    public interface Listener {
        /** fileIndex 从 1 开始；percent 是当前这个文件的百分比（拿不到长度时为 -1）。 */
        void onProgress(int fileIndex, int fileCount, int percent, long bytes, long total);

        void onDone(File dir);

        void onError(String message);
    }

    private final Handler main = new Handler(Looper.getMainLooper());

    public void download(final Context context, final EnvPack pack, final Listener listener) {
        final Context app = context.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                File dir = EnvStore.packDir(app, pack.id);
                List<String> files = new ArrayList<>();
                for (String name : pack.files()) {
                    files.add(name);
                }
                try {
                    if (!dir.exists() && !dir.mkdirs()) {
                        throw new IOException("无法创建目录 " + dir);
                    }

                    int count = files.size();
                    for (int i = 0; i < count; i++) {
                        String name = files.get(i);
                        fetch(pack.urlOf(name), new File(dir, name), i + 1, count, listener);
                    }

                    File flag = EnvStore.readyFlag(app, pack.id);
                    if (!flag.createNewFile() && !flag.exists()) {
                        throw new IOException("写就绪标记失败");
                    }
                    notifyDone(listener, dir);
                } catch (final IOException e) {
                    notifyError(listener, e.getMessage() == null ? "网络异常" : e.getMessage());
                }
            }
        }, "env-download").start();
    }

    /** 下一个文件，边下边报进度。 */
    private void fetch(String url, File target, int index, int count, Listener listener)
            throws IOException {
        HttpURLConnection conn = null;
        File tmp = new File(target.getPath() + ".part");
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            conn.setRequestProperty("User-Agent", "GameSimulationEngine/1.2");
            conn.setInstanceFollowRedirects(true);
            conn.connect();

            int code = conn.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new IOException("下载 " + target.getName() + " 失败，服务器返回 " + code);
            }

            long total = conn.getContentLength();
            InputStream in = conn.getInputStream();
            FileOutputStream out = new FileOutputStream(tmp);
            byte[] buffer = new byte[8192];
            long done = 0;
            int lastPercent = -1;
            int read;
            notifyProgress(listener, index, count, 0, 0, total);
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
                done += read;
                int percent = total > 0 ? (int) (done * 100 / total) : -1;
                if (percent != lastPercent) {
                    lastPercent = percent;
                    notifyProgress(listener, index, count, percent, done, total);
                }
            }
            out.flush();
            out.close();
            in.close();

            if (tmp.length() <= 0) {
                throw new IOException(target.getName() + " 下载到的是空文件");
            }
            if (target.exists() && !target.delete()) {
                throw new IOException("覆盖旧文件失败：" + target.getName());
            }
            if (!tmp.renameTo(target)) {
                throw new IOException("写入文件失败：" + target.getName());
            }
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
            if (tmp.exists() && tmp.length() != target.length()) {
                //noinspection ResultOfMethodCallIgnored
                tmp.delete();
            }
        }
    }

    private void notifyProgress(final Listener listener, final int index, final int count,
                                final int percent, final long done, final long total) {
        main.post(new Runnable() {
            @Override
            public void run() {
                listener.onProgress(index, count, percent, done, total);
            }
        });
    }

    private void notifyDone(final Listener listener, final File dir) {
        main.post(new Runnable() {
            @Override
            public void run() {
                listener.onDone(dir);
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
