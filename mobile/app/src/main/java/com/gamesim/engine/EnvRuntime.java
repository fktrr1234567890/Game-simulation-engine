package com.gamesim.engine;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * 手机端的「运行层」：安卓自己跑不了 exe，得有一层 Wine。这里不自己编 Wine（那是几十上百 MB 的
 * 原生库），而是把开源的 Winlator 官方安装包直接下载 + 系统安装器装上，然后把我们的 C 盘
 * （drive_c）放到公共存储里，Winlator 能当外部盘看到——这样 exe 和游戏文件都在同一块地方。
 */
final class EnvRuntime {

    /** 开源 Wine 前端（Winlator）官方发布页与直链。 */
    static final String WINLATOR_PKG = "com.winlator";
    /** 国内直连 GitHub 经常超时，走 ghproxy 镜像，同时留三条备选。 */
    static final String[] WINLATOR_URLS = {
            "https://ghproxy.net/https://github.com/brunodev85/winlator/releases/download/v11.3.0/Winlator_11.3.apk",
            "https://gh-proxy.com/https://github.com/brunodev85/winlator/releases/download/v11.3.0/Winlator_11.3.apk",
            "https://github.com/brunodev85/winlator/releases/download/v11.3.0/Winlator_11.3.apk"
    };
    static final String WINLATOR_URL = WINLATOR_URLS[0];
    static final String WINLATOR_PAGE = "https://github.com/brunodev85/winlator/releases";

    private static final String ACTION_INSTALL_STATUS = "com.gamesim.engine.INSTALL_STATUS";

    private EnvRuntime() {
    }

    /** 公共存储根：/sdcard/Download/GameSim。有全盘权限就用它，没有就退回应用私有目录。 */
    static File root(Context context) {
        if (hasAllFiles(context)) {
            File dir = new File(Environment.getExternalStorageDirectory(),
                    "Download/GameSim");
            if (!dir.exists() && !dir.mkdirs()) {
                return privateRoot(context);
            }
            return dir;
        }
        return privateRoot(context);
    }

    private static File privateRoot(Context context) {
        return new File(context.getFilesDir(), "envs");
    }

    static boolean hasAllFiles(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        }
        return context.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** 这个环境包的 C 盘目录。 */
    static File driveC(Context context, String packId) {
        File dir = new File(new File(root(context), packId), "drive_c");
        mkdirs(new File(dir, "Steam"));
        mkdirs(new File(dir, "Downloads"));
        mkdirs(new File(dir, "Program Files (x86)/Steam/steamapps/common"));
        mkdirs(new File(dir, "GameSim/saves"));
        return dir;
    }

    static boolean winlatorInstalled(Context context) {
        try {
            context.getPackageManager().getPackageInfo(WINLATOR_PKG, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /** 打开 Winlator（它会进上次的容器），我们在提示里给出要双击的 exe 路径。 */
    static boolean openWinlator(Context context) {
        Intent intent = context.getPackageManager().getLaunchIntentForPackage(WINLATOR_PKG);
        if (intent == null) {
            return false;
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
        return true;
    }

    static void openInstallSettings(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent intent = new Intent(android.provider.Settings
                    .ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.getPackageName()));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        }
    }

    static boolean canInstall(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return context.getPackageManager().canRequestPackageInstalls();
        }
        return true;
    }

    /** 安装包写进系统安装会话，弹出系统安装器（不是我们自己画个弹窗）。 */
    static void installApk(final Context context, final File apk,
                           final Callback callback) {
        final PackageManager pm = context.getPackageManager();
        final PackageInstaller installer = pm.getPackageInstaller();

        final BroadcastReceiver receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context ctx, Intent intent) {
                int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS,
                        PackageInstaller.STATUS_FAILURE);
                String message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
                if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                    Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
                    if (confirm != null) {
                        confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        context.startActivity(confirm);
                        callback.onState(true, "请在系统安装器里点「安装」");
                    }
                    return;
                }
                try {
                    context.unregisterReceiver(this);
                } catch (IllegalArgumentException ignored) {
                    // 已经注销过
                }
                callback.onState(status == PackageInstaller.STATUS_SUCCESS,
                        status == PackageInstaller.STATUS_SUCCESS
                                ? "运行层装好了"
                                : "安装失败：" + (message == null ? String.valueOf(status) : message));
            }
        };

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver,
                    new IntentFilter(ACTION_INSTALL_STATUS), Context.RECEIVER_EXPORTED);
        } else {
            context.registerReceiver(receiver, new IntentFilter(ACTION_INSTALL_STATUS));
        }

        try {
            PackageInstaller.SessionParams params =
                    new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            int sessionId = installer.createSession(params);
            PackageInstaller.Session session = installer.openSession(sessionId);
            OutputStream out = session.openWrite("gamesim-winlator", 0, apk.length());
            FileInputStream in = new FileInputStream(apk);
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            in.close();
            session.fsync(out);
            out.close();

            Intent status = new Intent(ACTION_INSTALL_STATUS).setPackage(context.getPackageName());
            int flags = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    ? PendingIntent.FLAG_MUTABLE : 0;
            PendingIntent pending = PendingIntent.getBroadcast(context, 1, status, flags);
            session.commit(pending.getIntentSender());
            session.close();
            callback.onState(true, "已交给系统安装器");
        } catch (IOException | SecurityException e) {
            callback.onState(false, "安装失败：" + e.getMessage());
        }
    }

    private static void mkdirs(File dir) {
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
    }

    interface Callback {
        void onState(boolean ok, String message);
    }
}
