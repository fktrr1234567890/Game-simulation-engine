package com.gamesim.engine.permission;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Environment;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.provider.Settings;

/** 扫描当前真实的系统授权状态（不缓存、每次现查）。 */
public final class PermissionScanner {

    private PermissionScanner() {
    }

    public static boolean isGranted(Context context, String key) {
        switch (key) {
            case PermissionItem.KEY_STORAGE:
                return isStorageGranted(context);
            case PermissionItem.KEY_LOCATION:
                return has(context, Manifest.permission.ACCESS_FINE_LOCATION)
                        || has(context, Manifest.permission.ACCESS_COARSE_LOCATION);
            case PermissionItem.KEY_MICROPHONE:
                return has(context, Manifest.permission.RECORD_AUDIO);
            case PermissionItem.KEY_CAMERA:
                return has(context, Manifest.permission.CAMERA);
            case PermissionItem.KEY_CALENDAR:
                return has(context, Manifest.permission.READ_CALENDAR);
            case PermissionItem.KEY_OVERLAY:
                return Settings.canDrawOverlays(context);
            case PermissionItem.KEY_SHORTCUT:
                return isShortcutPinned(context);
            default:
                return false;
        }
    }

    private static boolean isStorageGranted(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        }
        return has(context, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                || has(context, Manifest.permission.READ_EXTERNAL_STORAGE);
    }

    /**
     * 「创建快捷方式」的真实状态：桌面（启动器）里到底有没有这个已固定的快捷方式。
     * Android 8.0 以下或启动器不支持固定快捷方式时，系统不提供该入口，视为无需授权。
     */
    private static boolean isShortcutPinned(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return true;
        }
        ShortcutManager manager = context.getSystemService(ShortcutManager.class);
        if (manager == null || !manager.isRequestPinShortcutSupported()) {
            return true;
        }
        for (ShortcutInfo info : manager.getPinnedShortcuts()) {
            if ("gamesim_launch".equals(info.getId())) {
                return true;
            }
        }
        return false;
    }

    private static boolean has(Context context, String permission) {
        return context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }
}
