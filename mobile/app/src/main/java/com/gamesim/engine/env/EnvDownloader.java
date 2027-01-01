package com.gamesim.engine.env;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 真下载：把环境包里的每个文件依次拉到手机上（带进度回调）。
 * 每个文件都走 NetMirror 的多源通道（国内连不上 raw.githubusercontent 时自动换镜像），
 * 所有网络源都不通时退回 APK 内置的同一份文件。全部下完才写 installed.flag，之后才算「环境就绪」。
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
                        fetch(app, pack.id, name, new File(dir, name), i + 1, count, listener);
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

    /** 一个文件：多源下载，全不通就用内置副本。 */
    private void fetch(Context context, String packId, String name, File target,
                       int index, int count, Listener listener) throws IOException {
        final int[] last = {-1};
        NetMirror.Progress progress = new NetMirror.Progress() {
            @Override
            public void onProgress(int percent, long done, long total) {
                if (percent != last[0]) {
                    last[0] = percent;
                    notifyProgress(listener, index, count, percent, done, total);
                }
            }
        };

        try {
            NetMirror.fetchWithFallback(packId + "/" + name, target, progress);
            return;
        } catch (IOException network) {
            // 这一轮网络全都不通：用 APK 内置的同一份文件（内容来自仓库 envs/，一模一样）
            try {
                NetMirror.copyAsset(context, packId + "/" + name, target);
                notifyProgress(listener, index, count, 100, target.length(), target.length());
            } catch (IOException assetError) {
                throw new IOException(name + " 下载失败（" + network.getMessage()
                        + "），内置副本也读不到：" + assetError.getMessage());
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
