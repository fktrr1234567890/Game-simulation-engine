#include "steamlauncher.h"

#include <QDesktopServices>
#include <QDir>
#include <QFileInfo>
#include <QProcess>
#include <QSettings>
#include <QUrl>

#include "env/envstore.h"

namespace {

QString fromRegistry()
{
#ifdef Q_OS_WIN
    const QStringList keys = {
        QStringLiteral("HKEY_CURRENT_USER\\Software\\Valve\\Steam"),
        QStringLiteral("HKEY_LOCAL_MACHINE\\SOFTWARE\\WOW6432Node\\Valve\\Steam"),
        QStringLiteral("HKEY_LOCAL_MACHINE\\SOFTWARE\\Valve\\Steam"),
    };
    for (const QString &key : keys) {
        QSettings settings(key, QSettings::NativeFormat);
        QString path = settings.value(QStringLiteral("SteamPath")).toString();
        if (path.isEmpty()) {
            path = settings.value(QStringLiteral("InstallPath")).toString();
        }
        if (path.isEmpty()) {
            continue;
        }
        const QString exe = QDir(path).filePath(QStringLiteral("steam.exe"));
        if (QFileInfo::exists(exe)) {
            return exe;
        }
    }
#else
    Q_UNUSED(0)
#endif
    return QString();
}

QString fromCommonPaths()
{
    const QString programFiles86 = qEnvironmentVariable("ProgramFiles(x86)");
    const QString programFiles64 = qEnvironmentVariable("ProgramFiles");
    QStringList candidates;
    if (!programFiles86.isEmpty()) {
        candidates << QDir(programFiles86).filePath(QStringLiteral("Steam/steam.exe"));
    }
    if (!programFiles64.isEmpty()) {
        candidates << QDir(programFiles64).filePath(QStringLiteral("Steam/steam.exe"));
    }
    candidates << QStringLiteral("C:/Steam/steam.exe")
               << QStringLiteral("D:/Steam/steam.exe")
               << QStringLiteral("E:/Steam/steam.exe");
    for (const QString &path : candidates) {
        if (QFileInfo::exists(path)) {
            return path;
        }
    }
    return QString();
}

} // namespace

QString SteamLauncher::findSteamExe()
{
    const QString byRegistry = fromRegistry();
    if (!byRegistry.isEmpty()) {
        return byRegistry;
    }
    return fromCommonPaths();
}

bool SteamLauncher::launchInstalled(QString *error)
{
    const QString exe = findSteamExe();
    if (exe.isEmpty()) {
        if (error) {
            *error = QStringLiteral("这台电脑上没找到 steam.exe");
        }
        return false;
    }
    const bool ok = QProcess::startDetached(exe, QStringList(),
                                            QFileInfo(exe).absolutePath());
    if (!ok && error) {
        *error = QStringLiteral("启动失败：%1").arg(exe);
    }
    return ok;
}

void SteamLauncher::openDownloadPage()
{
    QDesktopServices::openUrl(QUrl(QStringLiteral("https://store.steampowered.com/about/")));
}

QString SteamLauncher::mappedDownloadsDir(const QString &packId)
{
    // 电脑端的 C 盘映射也走应用自己的目录，显示是 C:\，实际落在这里
    return QDir(EnvStore::packDir(packId)).filePath(QStringLiteral("drive_c/Downloads"));
}
