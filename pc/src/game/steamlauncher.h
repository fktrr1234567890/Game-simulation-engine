#pragma once

#include <QString>

/**
 * 找并启动本机真实的 Steam（官方 exe），不自己伪造一个客户端。
 * 先查注册表安装路径，再查常见安装目录。
 */
class SteamLauncher
{
public:
    /** 找到 steam.exe 的完整路径；找不到返回空。 */
    static QString findSteamExe();

    /** 直接拉起已安装的 Steam；失败返回 false 并给出原因。 */
    static bool launchInstalled(QString *error);

    /** 打开 Steam 官方下载页（本机还没装 Steam 时用）。 */
    static void openDownloadPage();

    /** 环境（C 盘映射）里放安装包的目录。 */
    static QString mappedDownloadsDir(const QString &packId);
};
