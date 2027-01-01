#pragma once

#include <QString>
#include <QStringList>

/**
 * 一个「游戏环境包」：一台设备 + 一个系统对应一个包，包里有几个文件要一起下。
 * 和手机端 EnvPack 一一对应，目录结构也在同一条线上：envs/<id>/。
 */
struct EnvPack
{
    QString id;
    QString device;   // "pc" / "phone"
    QString system;   // "Windows 11" / "Android 11 - 15"
    QString title;
    QString desc;
    QStringList games;

    static const QString &filePackId() { static const QString s = QStringLiteral("pack.json"); return s; }
    static const QString &fileLaunchId() { static const QString s = QStringLiteral("launch.json"); return s; }
    static const QString &fileReadmeId() { static const QString s = QStringLiteral("README.md"); return s; }

    QStringList files() const
    {
        return {filePackId(), fileLaunchId(), fileReadmeId()};
    }

    QString urlOf(const QString &fileName) const
    {
        return QStringLiteral("https://raw.githubusercontent.com/fktrr1234567890/")
               + QStringLiteral("Game-simulation-engine/main/envs/") + id + QLatin1Char('/')
               + fileName;
    }
};
