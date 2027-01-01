#ifndef CAPABILITYPROBE_H
#define CAPABILITYPROBE_H

#include <QVector>

#include "capabilityitem.h"

/**
 * 电脑端系统能力探测：
 * - 麦克风 / 相机 / 位置 / 日历：直接读 Windows 隐私开关的真实状态
 * - 存储：真的往文档目录写一个临时文件再删掉
 * - 快捷方式：看桌面是否真的躺着那个 .lnk
 * - 悬浮窗：Windows 不限制置顶，如实标注
 */
class CapabilityProbe
{
public:
    static QVector<CapabilityItem> scan();

    /// 打开该项对应的真实 Windows 设置页；没有系统页时返回 false
    static bool openSystemPage(const CapabilityItem &item);

    /// 真的创建桌面快捷方式（.lnk），失败时通过 message 返回原因
    static bool createDesktopShortcut(QString *message);

    /// 桌面快捷方式路径（用于状态显示）
    static QString shortcutPath();
};

#endif // CAPABILITYPROBE_H
