package com.gamesim.engine.permission;

import java.util.ArrayList;
import java.util.List;

/** 七项权限清单（顺序即首次进入时的逐项授权顺序）。 */
public final class PermissionCatalog {

    private PermissionCatalog() {
    }

    public static List<PermissionItem> items() {
        List<PermissionItem> list = new ArrayList<>();
        list.add(new PermissionItem(PermissionItem.KEY_STORAGE,
                "存储", "读取手机中的游戏文件与存档"));
        list.add(new PermissionItem(PermissionItem.KEY_LOCATION,
                "位置信息", "附近联机配对、按地区推荐场景"));
        list.add(new PermissionItem(PermissionItem.KEY_MICROPHONE,
                "麦克风", "语音开黑与语音指令"));
        list.add(new PermissionItem(PermissionItem.KEY_OVERLAY,
                "悬浮窗", "游戏中显示悬浮操作面板"));
        list.add(new PermissionItem(PermissionItem.KEY_CAMERA,
                "相机", "扫描二维码快速配对设备"));
        list.add(new PermissionItem(PermissionItem.KEY_CALENDAR,
                "读取日历", "把联机开局时间写进日历"));
        list.add(new PermissionItem(PermissionItem.KEY_SHORTCUT,
                "创建快捷方式", "在桌面加一个游戏直达图标"));
        return list;
    }
}
