#include "capabilityprobe.h"

#include <QCoreApplication>
#include <QDesktopServices>
#include <QDir>
#include <QFile>
#include <QSettings>
#include <QStandardPaths>
#include <QTextStream>
#include <QUrl>

namespace {

/**
 * 读 Windows 隐私开关（设置 → 隐私和安全性）。
 * 值可能是 Allow / Deny；键不存在时返回空，表示这台系统没暴露该开关。
 */
QString consentValue(const QString &capability)
{
#ifdef Q_OS_WIN
    const QString path =
        QStringLiteral("HKEY_CURRENT_USER\\Software\\Microsoft\\Windows\\CurrentVersion"
                       "\\CapabilityAccessManager\\ConsentStore\\") + capability;
    QSettings reg(path, QSettings::NativeFormat);
    if (!reg.contains(QStringLiteral("Value"))) {
        return QString();
    }
    return reg.value(QStringLiteral("Value")).toString();
#else
    Q_UNUSED(capability)
    return QString();
#endif
}

CapabilityItem makeItem(const QString &key, const QString &title, const QString &desc,
                        const QString &actionText)
{
    CapabilityItem item;
    item.key = key;
    item.title = title;
    item.desc = desc;
    item.actionText = actionText;
    return item;
}

void applyConsent(CapabilityItem &item, const QString &capability, const QString &hintWhenClosed)
{
    const QString value = consentValue(capability);
    if (value.compare(QStringLiteral("Allow"), Qt::CaseInsensitive) == 0) {
        item.status = CapabilityItem::Granted;
        item.statusText = QStringLiteral("已允许");
        item.hint = QStringLiteral("系统隐私开关已对本机开放");
    } else if (value.compare(QStringLiteral("Deny"), Qt::CaseInsensitive) == 0) {
        item.status = CapabilityItem::Missing;
        item.statusText = QStringLiteral("已关闭");
        item.hint = hintWhenClosed;
    } else {
        item.status = CapabilityItem::Unknown;
        item.statusText = QStringLiteral("待系统确认");
        item.hint = hintWhenClosed;
    }
}

/** 真的写一个文件再删掉，验证存储能力。 */
bool storageUsable()
{
    const QString dir = QStandardPaths::writableLocation(QStandardPaths::DocumentsLocation);
    if (dir.isEmpty()) {
        return false;
    }
    const QString path = dir + QStringLiteral("/gamesim_write_test.tmp");
    QFile file(path);
    if (!file.open(QIODevice::WriteOnly | QIODevice::Text)) {
        return false;
    }
    QTextStream(&file) << QStringLiteral("write-ok");
    file.close();
    return QFile::remove(path);
}

} // namespace

QString CapabilityProbe::shortcutPath()
{
    const QString desktop = QStandardPaths::writableLocation(QStandardPaths::DesktopLocation);
    if (desktop.isEmpty()) {
        return QString();
    }
    return desktop + QStringLiteral("/游戏模拟引擎.lnk");
}

QVector<CapabilityItem> CapabilityProbe::scan()
{
    QVector<CapabilityItem> list;

    // 1. 存储
    CapabilityItem storage = makeItem(QStringLiteral("storage"), QStringLiteral("存储"),
                                      QStringLiteral("读写本机文件、存放游戏与存档"),
                                      QStringLiteral("重测"));
    if (storageUsable()) {
        storage.status = CapabilityItem::Granted;
        storage.statusText = QStringLiteral("可读写");
        storage.hint = QStringLiteral("文档目录读写正常");
    } else {
        storage.status = CapabilityItem::Missing;
        storage.statusText = QStringLiteral("不可写");
        storage.hint = QStringLiteral("文档目录写入失败，可能被安全软件拦截");
    }
    list.append(storage);

    // 2. 位置信息
    CapabilityItem location = makeItem(QStringLiteral("location"), QStringLiteral("位置信息"),
                                       QStringLiteral("附近联机配对、按地区推荐场景"),
                                       QStringLiteral("打开设置"));
    applyConsent(location, QStringLiteral("location"),
                 QStringLiteral("Windows 设置 → 隐私和安全性 → 位置"));
    list.append(location);

    // 3. 麦克风
    CapabilityItem microphone = makeItem(QStringLiteral("microphone"), QStringLiteral("麦克风"),
                                         QStringLiteral("语音开黑与语音指令"),
                                         QStringLiteral("打开设置"));
    applyConsent(microphone, QStringLiteral("microphone"),
                 QStringLiteral("Windows 设置 → 隐私和安全性 → 麦克风"));
    list.append(microphone);

    // 4. 悬浮窗
    CapabilityItem overlay = makeItem(QStringLiteral("overlay"), QStringLiteral("悬浮窗"),
                                      QStringLiteral("游戏中显示悬浮操作面板"),
                                      QStringLiteral("试置顶"));
    overlay.status = CapabilityItem::Granted;
    overlay.statusText = QStringLiteral("已允许");
    overlay.hint = QStringLiteral("Windows 不限制窗口置顶，应用可自行悬浮");
    list.append(overlay);

    // 5. 相机
    CapabilityItem camera = makeItem(QStringLiteral("camera"), QStringLiteral("相机"),
                                     QStringLiteral("扫描二维码快速配对设备"),
                                     QStringLiteral("打开设置"));
    applyConsent(camera, QStringLiteral("webcam"),
                 QStringLiteral("Windows 设置 → 隐私和安全性 → 相机"));
    list.append(camera);

    // 6. 读取日历
    CapabilityItem calendar = makeItem(QStringLiteral("calendar"), QStringLiteral("读取日历"),
                                       QStringLiteral("把联机开局时间写进日历"),
                                       QStringLiteral("打开设置"));
    applyConsent(calendar, QStringLiteral("calendar"),
                 QStringLiteral("Windows 设置 → 隐私和安全性 → 日历"));
    list.append(calendar);

    // 7. 创建快捷方式
    CapabilityItem shortcut = makeItem(QStringLiteral("shortcut"), QStringLiteral("创建快捷方式"),
                                       QStringLiteral("在桌面加一个游戏直达图标"),
                                       QStringLiteral("创建"));
    const QString link = shortcutPath();
    if (!link.isEmpty() && QFile::exists(link)) {
        shortcut.status = CapabilityItem::Granted;
        shortcut.statusText = QStringLiteral("已创建");
        shortcut.hint = QStringLiteral("桌面已有「游戏模拟引擎」快捷方式");
    } else {
        shortcut.status = CapabilityItem::Missing;
        shortcut.statusText = QStringLiteral("未创建");
        shortcut.hint = QStringLiteral("点「创建」会在桌面真的生成 .lnk");
    }
    list.append(shortcut);

    return list;
}

bool CapabilityProbe::openSystemPage(const CapabilityItem &item)
{
#ifdef Q_OS_WIN
    QString uri;
    if (item.key == QLatin1String("microphone")) {
        uri = QStringLiteral("ms-settings:privacy-microphone");
    } else if (item.key == QLatin1String("camera")) {
        uri = QStringLiteral("ms-settings:privacy-webcam");
    } else if (item.key == QLatin1String("location")) {
        uri = QStringLiteral("ms-settings:privacy-location");
    } else if (item.key == QLatin1String("calendar")) {
        uri = QStringLiteral("ms-settings:privacy-calendar");
    } else if (item.key == QLatin1String("storage")) {
        uri = QStringLiteral("ms-settings:privacy-broadfilesystemaccess");
    }
    if (uri.isEmpty()) {
        return false;
    }
    return QDesktopServices::openUrl(QUrl(uri));
#else
    Q_UNUSED(item)
    return false;
#endif
}

bool CapabilityProbe::createDesktopShortcut(QString *message)
{
    const QString link = shortcutPath();
    if (link.isEmpty()) {
        if (message) {
            *message = QStringLiteral("找不到桌面目录");
        }
        return false;
    }
    if (QFile::exists(link)) {
        QFile::remove(link);
    }
    // Windows 下 QFile::link 生成的就是 .lnk 快捷方式
    const bool ok = QFile::link(QCoreApplication::applicationFilePath(), link);
    if (message) {
        *message = ok ? QStringLiteral("桌面快捷方式已创建")
                      : QStringLiteral("创建失败，可能被组策略或安全软件拦截");
    }
    return ok;
}
