package com.gamesim.engine.env;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 设备 / 系统 / 环境包的固定清单（后续接真实镜像时只改这里和 pack.json）。 */
public final class EnvCatalog {

    public static final String DEVICE_PC = "pc";
    public static final String DEVICE_PHONE = "phone";

    private static final Map<String, List<String>> SYSTEMS = new LinkedHashMap<>();
    private static final List<EnvPack> PACKS = new ArrayList<>();

    static {
        SYSTEMS.put(DEVICE_PC, new ArrayList<String>() {{
            add("Windows 11");
            add("Windows 10");
            add("Windows 7");
        }});
        SYSTEMS.put(DEVICE_PHONE, new ArrayList<String>() {{
            add("Android 8 - 10");
            add("Android 11 - 15");
            add("HarmonyOS 兼容");
        }});

        PACKS.add(new EnvPack("pc-win11", DEVICE_PC, "Windows 11",
                "现代单机游戏环境",
                "DX12 渲染 + 手柄映射 + 60/120 帧切换，偏新一点的独立游戏。",
                new String[]{"死亡细胞", "空洞骑士", "哈迪斯", "茶杯头"}));
        PACKS.add(new EnvPack("pc-win10", DEVICE_PC, "Windows 10",
                "经典单机游戏环境",
                "DX9 / DX11 运行库 + 局域网联机，老牌单机和网吧常用那批。",
                new String[]{"魔兽争霸3", "CS 1.6", "红色警戒2", "帝国时代2"}));
        PACKS.add(new EnvPack("pc-win7", DEVICE_PC, "Windows 7",
                "怀旧单机游戏环境",
                "只为老游戏准备的兼容层，老显卡老分辨率也能跑。",
                new String[]{"星际争霸", "大富翁4", "仙剑奇侠传", "暴力摩托"}));
        PACKS.add(new EnvPack("android-old", DEVICE_PHONE, "Android 8 - 10",
                "复古安卓游戏环境",
                "低配也能跑的老安卓游戏环境，触屏 + 按键映射。",
                new String[]{"愤怒的小鸟", "植物大战僵尸", "割绳子", "神庙逃亡"}));
        PACKS.add(new EnvPack("android-new", DEVICE_PHONE, "Android 11 - 15",
                "高帧安卓游戏环境",
                "高帧率 + 手柄 + 云端存档，适合现在这批手游。",
                new String[]{"蛋仔派对", "我的世界", "元气骑士", "光·遇"}));
        PACKS.add(new EnvPack("harmony-compat", DEVICE_PHONE, "HarmonyOS 兼容",
                "鸿蒙兼容游戏环境",
                "按安卓兼容层跑常见手游，鸿蒙设备专用的一套配置。",
                new String[]{"蛋仔派对", "元气骑士", "光·遇", "部落冲突"}));
    }

    private EnvCatalog() {
    }

    public static List<String> systems(String device) {
        List<String> list = SYSTEMS.get(device);
        return list == null ? new ArrayList<String>() : list;
    }

    public static EnvPack packFor(String device, String system) {
        for (EnvPack pack : PACKS) {
            if (pack.device.equals(device) && pack.system.equals(system)) {
                return pack;
            }
        }
        return null;
    }

    public static EnvPack packById(String id) {
        for (EnvPack pack : PACKS) {
            if (pack.id.equals(id)) {
                return pack;
            }
        }
        return null;
    }

    public static String deviceTitle(String device) {
        return DEVICE_PC.equals(device) ? "电脑" : "手机";
    }
}
