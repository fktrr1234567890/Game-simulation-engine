#pragma once

#include <QString>

#include "envpack.h"

/** 环境在本机的安装位置与状态（QSettings 记选择，envs/<id>/ 放文件）。 */
class EnvStore
{
public:
    static QString device();
    static QString system();
    static void setDevice(const QString &device);
    static void setSystem(const QString &system);

    static QString installedId();
    static bool isReady();
    static bool isReady(const QString &packId);
    static void markInstalled(const QString &packId);

    static QString packDir(const QString &packId);
    static QString packFile(const QString &packId);
    static QString readyFlag(const QString &packId);
    static qint64 packBytes(const QString &packId);
    static QString humanSize(qint64 bytes);
};
