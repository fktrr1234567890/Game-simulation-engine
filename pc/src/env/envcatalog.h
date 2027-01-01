#pragma once

#include <QList>
#include <QString>
#include <QStringList>

#include "envpack.h"

/** 设备 / 系统 / 环境包清单（和手机端完全同一份数据）。 */
class EnvCatalog
{
public:
    static const QString DevicesPc;
    static const QString DevicesPhone;

    static QStringList devices();
    static QStringList systems(const QString &device);
    static EnvPack packFor(const QString &device, const QString &system);
    static EnvPack packById(const QString &id);
    static QString deviceTitle(const QString &device);
    static QString deviceDesc(const QString &device);
};
