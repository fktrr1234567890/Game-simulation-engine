package com.gamesim.engine.permission;

/** 一条权限项：系统标识、展示名、用途说明。 */
public final class PermissionItem {

    public static final String KEY_STORAGE = "storage";
    public static final String KEY_LOCATION = "location";
    public static final String KEY_MICROPHONE = "microphone";
    public static final String KEY_OVERLAY = "overlay";
    public static final String KEY_CAMERA = "camera";
    public static final String KEY_CALENDAR = "calendar";
    public static final String KEY_SHORTCUT = "shortcut";

    public final String key;
    public final String title;
    public final String desc;

    public PermissionItem(String key, String title, String desc) {
        this.key = key;
        this.title = title;
        this.desc = desc;
    }
}
