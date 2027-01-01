package com.gamesim.engine.permission;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Environment;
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
                // Android 8.0 起「创建快捷方式」由系统无条件支持，无需单独授权
                return true;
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

    private static boolean has(Context context, String permission) {
        return context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }
}
