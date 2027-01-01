package com.gamesim.engine.permission;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import com.gamesim.engine.MainActivity;
import com.gamesim.engine.R;

/**
 * 把每一项权限翻译成真实的系统授权入口：
 * 运行时权限走系统授权弹窗，特殊权限直接打开系统设置页，不在应用内自弹假弹窗。
 */
public final class PermissionRequester {

    public static final int REQ_RUNTIME = 0x2101;
    public static final int REQ_SETTINGS = 0x2102;
    public static final String SHORTCUT_ID = "gamesim_launch";

    private PermissionRequester() {
    }

    /** 需要跳系统设置页的权限返回 Intent；运行时权限返回 null。 */
    public static Intent settingsIntent(Activity activity, String key) {
        switch (key) {
            case PermissionItem.KEY_STORAGE:
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Intent allFiles = new Intent(
                            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            Uri.parse("package:" + activity.getPackageName()));
                    if (resolve(activity, allFiles)) {
                        return allFiles;
                    }
                }
                return appDetailsIntent(activity);
            case PermissionItem.KEY_OVERLAY:
                Intent overlay = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + activity.getPackageName()));
                return resolve(activity, overlay) ? overlay : appDetailsIntent(activity);
            default:
                return null;
        }
    }

    /** 运行时权限数组；返回 null 表示该项不需要系统授权弹窗。 */
    public static String[] runtimePermissions(String key) {
        switch (key) {
            case PermissionItem.KEY_STORAGE:
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    return null; // Android 11+ 走「所有文件访问」系统设置页
                }
                return new String[]{Manifest.permission.READ_EXTERNAL_STORAGE,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE};
            case PermissionItem.KEY_LOCATION:
                return new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION};
            case PermissionItem.KEY_MICROPHONE:
                return new String[]{Manifest.permission.RECORD_AUDIO};
            case PermissionItem.KEY_CAMERA:
                return new String[]{Manifest.permission.CAMERA};
            case PermissionItem.KEY_CALENDAR:
                return new String[]{Manifest.permission.READ_CALENDAR};
            default:
                return null;
        }
    }

    public static Intent appDetailsIntent(Activity activity) {
        return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + activity.getPackageName()));
    }

    /** 桌面快捷方式：先把快捷方式发布到系统，再调「添加到主屏幕」确认框。 */
    public static boolean requestPinShortcut(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return false;
        }
        ShortcutManager manager = activity.getSystemService(ShortcutManager.class);
        if (manager == null || !manager.isRequestPinShortcutSupported()) {
            return false;
        }
        ShortcutInfo info = new ShortcutInfo.Builder(activity, SHORTCUT_ID)
                .setShortLabel(activity.getString(R.string.app_name))
                .setIcon(Icon.createWithResource(activity, R.drawable.ic_logo))
                .setIntent(new Intent(activity, MainActivity.class).setAction(Intent.ACTION_VIEW))
                .build();
        try {
            // 先发布成动态快捷方式，用户确认固定后系统才认得出来
            java.util.List<ShortcutInfo> list = new java.util.ArrayList<>();
            list.add(info);
            manager.setDynamicShortcuts(list);
        } catch (RuntimeException ignored) {
            // 启动器不支持动态快捷方式时，下面的固定请求大概率也不会成功
        }
        return manager.requestPinShortcut(info, null);
    }

    private static boolean resolve(Activity activity, Intent intent) {
        return intent.resolveActivity(activity.getPackageManager()) != null;
    }
}
