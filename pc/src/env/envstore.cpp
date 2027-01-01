#include "envstore.h"

#include <QDir>
#include <QFile>
#include <QFileInfo>
#include <QSettings>
#include <QStandardPaths>

namespace {

QSettings settings()
{
    return QSettings(QStringLiteral("GameSimulationEngine"), QStringLiteral("EnvStore"));
}

QString envRoot()
{
    const QString base = QStandardPaths::writableLocation(QStandardPaths::AppDataLocation);
    return QDir(base).filePath(QStringLiteral("envs"));
}

} // namespace

QString EnvStore::device()
{
    return settings().value(QStringLiteral("device")).toString();
}

QString EnvStore::system()
{
    return settings().value(QStringLiteral("system")).toString();
}

void EnvStore::setDevice(const QString &device)
{
    QSettings s = settings();
    s.setValue(QStringLiteral("device"), device);
}

void EnvStore::setSystem(const QString &system)
{
    QSettings s = settings();
    s.setValue(QStringLiteral("system"), system);
}

QString EnvStore::installedId()
{
    return settings().value(QStringLiteral("installed_pack")).toString();
}

bool EnvStore::isReady()
{
    const QString id = installedId();
    return !id.isEmpty() && isReady(id);
}

bool EnvStore::isReady(const QString &packId)
{
    return QFile::exists(readyFlag(packId)) && QFile::exists(packFile(packId));
}

void EnvStore::markInstalled(const QString &packId)
{
    QSettings s = settings();
    s.setValue(QStringLiteral("installed_pack"), packId);
}

QString EnvStore::packDir(const QString &packId)
{
    return QDir(envRoot()).filePath(packId);
}

QString EnvStore::packFile(const QString &packId)
{
    return QDir(packDir(packId)).filePath(EnvPack::filePackId());
}

QString EnvStore::readyFlag(const QString &packId)
{
    return QDir(packDir(packId)).filePath(QStringLiteral("installed.flag"));
}

qint64 EnvStore::packBytes(const QString &packId)
{
    QDir dir(packDir(packId));
    qint64 total = 0;
    const QFileInfoList entries = dir.entryInfoList(QDir::Files);
    for (const QFileInfo &info : entries) {
        total += info.size();
    }
    return total;
}

QString EnvStore::humanSize(qint64 bytes)
{
    if (bytes <= 0) {
        return QStringLiteral("0 B");
    }
    if (bytes < 1024) {
        return QStringLiteral("%1 B").arg(bytes);
    }
    const double kb = static_cast<double>(bytes) / 1024.0;
    if (kb < 1024.0) {
        return QStringLiteral("%1 KB").arg(kb, 0, 'f', 1);
    }
    return QStringLiteral("%1 MB").arg(kb / 1024.0, 0, 'f', 1);
}
