#include "envcatalog.h"

const QString EnvCatalog::DevicesPc = QStringLiteral("pc");
const QString EnvCatalog::DevicesPhone = QStringLiteral("phone");

namespace {

QList<EnvPack> packs()
{
    static const QList<EnvPack> list = {
        {QStringLiteral("pc-win11"), QStringLiteral("pc"), QStringLiteral("Windows 11"),
         QStringLiteral("现代单机游戏环境"),
         QStringLiteral("DX12 渲染 + 手柄映射 + 60/120 帧切换，偏新一点的独立游戏。"),
         {QStringLiteral("死亡细胞"), QStringLiteral("空洞骑士"), QStringLiteral("哈迪斯"),
          QStringLiteral("茶杯头")}},
        {QStringLiteral("pc-win10"), QStringLiteral("pc"), QStringLiteral("Windows 10"),
         QStringLiteral("经典单机游戏环境"),
         QStringLiteral("DX9 / DX11 运行库 + 局域网联机，老牌单机和网吧常用那批。"),
         {QStringLiteral("魔兽争霸3"), QStringLiteral("CS 1.6"), QStringLiteral("红色警戒2"),
          QStringLiteral("帝国时代2")}},
        {QStringLiteral("pc-win7"), QStringLiteral("pc"), QStringLiteral("Windows 7"),
         QStringLiteral("怀旧单机游戏环境"),
         QStringLiteral("只为老游戏准备的兼容层，老显卡老分辨率也能跑。"),
         {QStringLiteral("星际争霸"), QStringLiteral("大富翁4"), QStringLiteral("仙剑奇侠传"),
          QStringLiteral("暴力摩托")}},
        {QStringLiteral("android-old"), QStringLiteral("phone"), QStringLiteral("Android 8 - 10"),
         QStringLiteral("复古安卓游戏环境"),
         QStringLiteral("低配也能跑的老安卓游戏环境，触屏 + 按键映射。"),
         {QStringLiteral("愤怒的小鸟"), QStringLiteral("植物大战僵尸"), QStringLiteral("割绳子"),
          QStringLiteral("神庙逃亡")}},
        {QStringLiteral("android-new"), QStringLiteral("phone"), QStringLiteral("Android 11 - 15"),
         QStringLiteral("高帧安卓游戏环境"),
         QStringLiteral("高帧率 + 手柄 + 云端存档，适合现在这批手游。"),
         {QStringLiteral("蛋仔派对"), QStringLiteral("我的世界"), QStringLiteral("元气骑士"),
          QStringLiteral("光·遇")}},
        {QStringLiteral("harmony-compat"), QStringLiteral("phone"), QStringLiteral("HarmonyOS 兼容"),
         QStringLiteral("鸿蒙兼容游戏环境"),
         QStringLiteral("按安卓兼容层跑常见手游，鸿蒙设备专用的一套配置。"),
         {QStringLiteral("蛋仔派对"), QStringLiteral("元气骑士"), QStringLiteral("光·遇"),
          QStringLiteral("部落冲突")}},
    };
    return list;
}

} // namespace

QStringList EnvCatalog::devices()
{
    return {DevicesPc, DevicesPhone};
}

QStringList EnvCatalog::systems(const QString &device)
{
    if (device == DevicesPc) {
        return {QStringLiteral("Windows 11"), QStringLiteral("Windows 10"), QStringLiteral("Windows 7")};
    }
    return {QStringLiteral("Android 8 - 10"), QStringLiteral("Android 11 - 15"),
            QStringLiteral("HarmonyOS 兼容")};
}

EnvPack EnvCatalog::packFor(const QString &device, const QString &system)
{
    for (const EnvPack &pack : packs()) {
        if (pack.device == device && pack.system == system) {
            return pack;
        }
    }
    return EnvPack();
}

EnvPack EnvCatalog::packById(const QString &id)
{
    for (const EnvPack &pack : packs()) {
        if (pack.id == id) {
            return pack;
        }
    }
    return EnvPack();
}

QString EnvCatalog::deviceTitle(const QString &device)
{
    return device == DevicesPc ? QStringLiteral("电脑") : QStringLiteral("手机");
}

QString EnvCatalog::deviceDesc(const QString &device)
{
    if (device == DevicesPc) {
        return QStringLiteral("Windows 环境：把电脑当成一台单机游戏机来用。\n可选 Windows 11 / 10 / 7");
    }
    return QStringLiteral("安卓 / 鸿蒙环境：模拟一台手游机，跑手机游戏。\n可选 Android 8-10 / 11-15 / 鸿蒙兼容");
}
