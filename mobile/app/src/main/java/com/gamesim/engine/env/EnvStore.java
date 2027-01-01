package com.gamesim.engine.env;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;

/** 记住用户选的设备 / 系统 / 已装好的环境包。 */
public final class EnvStore {

    private static final String PREFS = "gamesim_env";
    private static final String KEY_DEVICE = "device";
    private static final String KEY_SYSTEM = "system";
    private static final String KEY_INSTALLED = "installed_pack";

    private EnvStore() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String device(Context context) {
        return prefs(context).getString(KEY_DEVICE, null);
    }

    public static String system(Context context) {
        return prefs(context).getString(KEY_SYSTEM, null);
    }

    public static void setDevice(Context context, String device) {
        prefs(context).edit().putString(KEY_DEVICE, device).apply();
    }

    public static void setSystem(Context context, String system) {
        prefs(context).edit().putString(KEY_SYSTEM, system).apply();
    }

    public static String installedId(Context context) {
        return prefs(context).getString(KEY_INSTALLED, null);
    }

    public static void markInstalled(Context context, String packId) {
        prefs(context).edit().putString(KEY_INSTALLED, packId).apply();
    }

    public static boolean isReady(Context context) {
        String id = installedId(context);
        if (id == null) {
            return false;
        }
        return packFile(context, id).exists();
    }

    /** 环境包在手机上的存放目录。 */
    public static File packDir(Context context, String packId) {
        return new File(new File(context.getFilesDir(), "envs"), packId);
    }

    public static File packFile(Context context, String packId) {
        return new File(packDir(context, packId), "pack.json");
    }
}
