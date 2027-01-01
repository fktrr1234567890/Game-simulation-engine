#ifndef CAPABILITYITEM_H
#define CAPABILITYITEM_H

#include <QString>

/**
 * 电脑端的一条「系统能力」：与手机端七项权限一一对应，
 * 但落地方式换成 Windows 真实的隐私开关 / 文件读写 / 桌面快捷方式。
 */
struct CapabilityItem
{
    enum Status { Granted, Missing, Unknown };

    QString key;
    QString title;
    QString desc;
    QString actionText;
    Status status = Unknown;
    QString statusText;
    QString hint;
};

#endif // CAPABILITYITEM_H
