package com.gamesim.engine.env;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * 统一的取文件通道。国内直连 GitHub 的 raw 域名经常连不上（连接超时），所以每个文件按顺序试：
 * jsDelivr 镜像 → ghproxy.net → gh-proxy.com → 官方 raw；全都不通时再用 APK 里内置的同一份文件。
 * 四份内容完全一样，都是从仓库 envs/ 目录来的，不是编出来的。
 */
public final class NetMirror {

    private static final String OWNER = "fktrr1234567890";
    private static final String REPO = "Game-simulation-engine";
    private static final String BRANCH = "main";
    private static final String RAW =
            "https://raw.githubusercontent.com/" + OWNER + "/" + REPO + "/" + BRANCH + "/";

    private NetMirror() {
    }

    public interface Progress {
        void onProgress(int percent, long done, long total);
    }

    /** 同一个仓库路径的多个可访问地址，按可用性排序。 */
    public static List<String> candidates(String relativePath) {
        List<String> list = new ArrayList<>();
        list.add("https://cdn.jsdelivr.net/gh/" + OWNER + "/" + REPO + "@" + BRANCH + "/"
                + relativePath);
        list.add("https://ghproxy.net/" + RAW + relativePath);
        list.add("https://gh-proxy.com/" + RAW + relativePath);
        list.add(RAW + relativePath);
        return list;
    }

    /** 下单个地址到 target（先写 .part 再改名），失败抛 IOException。 */
    public static void fetch(String url, File target, Progress progress) throws IOException {
        HttpURLConnection conn = null;
        File tmp = new File(target.getPath() + ".part");
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(20000);
            conn.setRequestProperty("User-Agent", "GameSimulationEngine/1.4");
            conn.setInstanceFollowRedirects(true);
            conn.connect();

            int code = conn.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP " + code);
            }

            long total = conn.getContentLength();
            InputStream in = conn.getInputStream();
            FileOutputStream out = new FileOutputStream(tmp);
            byte[] buffer = new byte[8192];
            long done = 0;
            int lastPercent = -1;
            int read;
            if (progress != null) {
                progress.onProgress(total > 0 ? 0 : -1, 0, total);
            }
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
                done += read;
                int percent = total > 0 ? (int) (done * 100 / total) : -1;
                if (percent != lastPercent) {
                    lastPercent = percent;
                    if (progress != null) {
                        progress.onProgress(percent, done, total);
                    }
                }
            }
            out.flush();
            out.close();
            in.close();

            if (tmp.length() <= 0) {
                throw new IOException("空文件");
            }
            if (target.exists() && !target.delete()) {
                throw new IOException("覆盖旧文件失败");
            }
            if (!tmp.renameTo(target)) {
                throw new IOException("写入失败");
            }
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
            if (tmp.exists() && !target.exists()) {
                //noinspection ResultOfMethodCallIgnored
                tmp.delete();
            }
        }
    }

    /**
     * 按顺序换源下载；每个源都失败时抛最后一个错误，并带上试过几个源。
     */
    public static void fetchWithFallback(String relativePath, File target, Progress progress)
            throws IOException {
        IOException lastError = null;
        int tried = 0;
        for (String url : candidates(relativePath)) {
            tried++;
            try {
                fetch(url, target, progress);
                return;
            } catch (IOException e) {
                lastError = e;
            }
        }
        throw new IOException(tried + " 个下载源都不通："
                + (lastError == null ? "未知原因" : lastError.getMessage()));
    }

    /** 网络全废的时候，把 APK 里内置的同一份文件写出去（环境包自带，不联网也能装好）。 */
    public static void copyAsset(Context context, String assetPath, File target) throws IOException {
        InputStream in = null;
        FileOutputStream out = null;
        try {
            in = context.getAssets().open(assetPath);
            out = new FileOutputStream(target);
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.flush();
            if (target.length() <= 0) {
                throw new IOException("内置文件为空");
            }
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (IOException ignored) {
                    // 忽略
                }
            }
            if (out != null) {
                try {
                    out.close();
                } catch (IOException ignored) {
                    // 忽略
                }
            }
        }
    }
}
