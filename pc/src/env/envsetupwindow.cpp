#include "envsetupwindow.h"

#include <QEvent>
#include <QFrame>
#include <QLabel>
#include <QProgressBar>
#include <QPushButton>
#include <QScrollArea>
#include <QVBoxLayout>

#include "envcatalog.h"
#include "envdownloader.h"
#include "envstore.h"

namespace {

QString kTextPrimary = QStringLiteral("#1B2748");
QString kTextSecondary = QStringLiteral("#8A94AD");
QString kBlue = QStringLiteral("#2F6BFF");

const char *kCardStyle = "QFrame { background: #FFFFFF; border: 1px solid #E6EBF5;"
                         " border-radius: 16px; }";
const char *kCardSelectedStyle = "QFrame { background: #F4F7FF; border: 1px solid #C9D8FF;"
                                 " border-radius: 16px; }";

} // namespace

EnvSetupWindow::EnvSetupWindow(QWidget *parent)
    : QWidget(parent)
{
    setWindowTitle(QStringLiteral("游戏模拟引擎 · 准备环境"));
    resize(940, 680);
    setStyleSheet(QStringLiteral("QWidget { background: #FFFFFF; }"));

    auto *root = new QVBoxLayout(this);
    root->setContentsMargins(24, 24, 24, 20);
    root->setSpacing(10);

    m_stepLabel = new QLabel(this);
    m_stepLabel->setStyleSheet(QStringLiteral("color: %1; font-size: 12px;").arg(kTextSecondary));

    m_title = new QLabel(this);
    m_title->setStyleSheet(QStringLiteral(
        "color: %1; font-size: 22px; font-family: 'Microsoft YaHei'; font-weight: 600;")
                               .arg(kTextPrimary));

    m_subtitle = new QLabel(this);
    m_subtitle->setWordWrap(true);
    m_subtitle->setStyleSheet(QStringLiteral("color: %1; font-size: 13px;").arg(kTextSecondary));

    root->addWidget(m_stepLabel);
    root->addWidget(m_title);
    root->addWidget(m_subtitle);

    auto *scroll = new QScrollArea(this);
    scroll->setWidgetResizable(true);
    scroll->setFrameShape(QFrame::NoFrame);
    auto *holder = new QWidget();
    m_container = new QVBoxLayout(holder);
    m_container->setContentsMargins(0, 6, 0, 6);
    m_container->setSpacing(12);
    m_container->setAlignment(Qt::AlignTop);
    scroll->setWidget(holder);
    root->addWidget(scroll, 1);

    m_status = new QLabel(this);
    m_status->setWordWrap(true);
    m_status->setStyleSheet(QStringLiteral("color: %1; font-size: 13px;").arg(kTextSecondary));
    m_status->hide();

    m_progress = new QProgressBar(this);
    m_progress->setRange(0, 100);
    m_progress->setValue(0);
    m_progress->setFixedHeight(6);
    m_progress->setTextVisible(false);
    m_progress->setStyleSheet(QStringLiteral(
        "QProgressBar { background: #F0F3F9; border: none; border-radius: 3px; }"
        "QProgressBar::chunk { background: %1; border-radius: 3px; }").arg(kBlue));
    m_progress->hide();

    root->addWidget(m_status);
    root->addWidget(m_progress);

    m_primary = new QPushButton(this);
    m_primary->setCursor(Qt::PointingHandCursor);
    m_primary->setMinimumHeight(52);
    m_primary->setStyleSheet(QStringLiteral(
        "QPushButton { color: #FFFFFF; background: %1; border: none; border-radius: 26px;"
        " font-size: 16px; }"
        "QPushButton:hover { background: #2258E0; }"
        "QPushButton:disabled { background: #C9D8FF; }").arg(kBlue));

    m_secondary = new QPushButton(this);
    m_secondary->setCursor(Qt::PointingHandCursor);
    m_secondary->setMinimumHeight(36);
    m_secondary->setStyleSheet(QStringLiteral(
        "QPushButton { color: %1; background: transparent; border: none; font-size: 14px; }"
        "QPushButton:hover { color: %2; }").arg(kTextSecondary, kBlue));

    root->addWidget(m_primary);
    root->addWidget(m_secondary);

    m_downloader = new EnvDownloader(this);
    connect(m_downloader, &EnvDownloader::progress, this,
            [this](int fileIndex, int fileCount, int percent, qint64 bytes, qint64 total) {
                const int overall = fileCount > 0
                        ? static_cast<int>(((fileIndex - 1) * 100LL + qMax(percent, 0)) / fileCount)
                        : 0;
                m_progress->setValue(overall);
                if (percent >= 0) {
                    m_status->setText(QStringLiteral("第 %1/%2 个文件 · %3% · %4 / %5")
                                          .arg(fileIndex)
                                          .arg(fileCount)
                                          .arg(percent)
                                          .arg(EnvStore::humanSize(bytes),
                                               EnvStore::humanSize(total)));
                } else {
                    m_status->setText(QStringLiteral("第 %1/%2 个文件 · 已下载 %3")
                                          .arg(fileIndex)
                                          .arg(fileCount)
                                          .arg(EnvStore::humanSize(bytes)));
                }
            });
    connect(m_downloader, &EnvDownloader::finished, this, [this](const QString &) {
        m_downloading = false;
        m_done = true;
        m_failed = false;
        const EnvPack pack = EnvCatalog::packFor(m_device, m_system);
        EnvStore::markInstalled(pack.id);
        m_progress->setValue(100);
        m_status->show();
        m_status->setText(QStringLiteral("下载完成 · 共 %1，环境已就绪")
                              .arg(EnvStore::humanSize(EnvStore::packBytes(pack.id))));
        render();
    });
    connect(m_downloader, &EnvDownloader::failed, this, [this](const QString &message) {
        m_downloading = false;
        m_failed = true;
        m_error = message;
        render();
    });

    m_secondary->hide();
    m_device = EnvStore::device();
    m_system = EnvStore::system();
    if (EnvStore::isReady() && !EnvStore::installedId().isEmpty()) {
        m_step = StepReady;
    }
    render();
}

EnvSetupWindow::~EnvSetupWindow() = default;

QString EnvSetupWindow::joinGames(const QStringList &games)
{
    return games.join(QStringLiteral("、"));
}

QWidget *EnvSetupWindow::makeCard(const QString &title, const QString &desc,
                                  const QString &extra, bool selected, bool clickable,
                                  const std::function<void()> &onClick)
{
    auto *card = new QFrame();
    card->setStyleSheet(QString::fromLatin1(selected ? kCardSelectedStyle : kCardStyle));
    card->setCursor(clickable ? Qt::PointingHandCursor : Qt::ArrowCursor);

    auto *layout = new QVBoxLayout(card);
    layout->setContentsMargins(20, 16, 20, 16);
    layout->setSpacing(6);

    auto *titleLabel = new QLabel(title, card);
    titleLabel->setStyleSheet(QStringLiteral(
        "color: %1; font-size: 17px; font-weight: 600; font-family: 'Microsoft YaHei';"
        " border: none; background: transparent;").arg(kTextPrimary));

    auto *descLabel = new QLabel(desc, card);
    descLabel->setWordWrap(true);
    descLabel->setStyleSheet(QStringLiteral(
        "color: %1; font-size: 13px; border: none; background: transparent;")
                                 .arg(kTextSecondary));

    layout->addWidget(titleLabel);
    layout->addWidget(descLabel);

    if (!extra.isEmpty()) {
        auto *extraLabel = new QLabel(extra, card);
        extraLabel->setWordWrap(true);
        extraLabel->setStyleSheet(QStringLiteral(
            "color: %1; font-size: 12px; border: none; background: transparent;").arg(kBlue));
        layout->addWidget(extraLabel);
    }

    if (clickable && onClick) {
        // QFrame 没有 clicked 信号，这里统一用事件过滤器收点击（点卡片任意位置都算）
        card->installEventFilter(this);
        m_cardActions.insert(card, onClick);
    }
    return card;
}

bool EnvSetupWindow::eventFilter(QObject *watched, QEvent *event)
{
    if (event->type() == QEvent::MouseButtonRelease) {
        const auto it = m_cardActions.constFind(watched);
        if (it != m_cardActions.constEnd() && !m_downloading) {
            const std::function<void()> action = it.value();
            action();
            return true;
        }
    }
    return QWidget::eventFilter(watched, event);
}

void EnvSetupWindow::render()
{
    while (QLayoutItem *item = m_container->takeAt(0)) {
        if (QWidget *widget = item->widget()) {
            widget->deleteLater();
        }
        delete item;
    }
    m_primary->setEnabled(!m_downloading);
    m_secondary->setVisible(m_step == StepSystem || m_step == StepPack || m_step == StepReady);

    switch (m_step) {
    case StepDevice:
        renderDeviceStep();
        break;
    case StepSystem:
        renderSystemStep();
        break;
    case StepPack:
        renderPackStep();
        break;
    default:
        renderReadyStep();
        break;
    }
}

void EnvSetupWindow::renderDeviceStep()
{
    m_stepLabel->setText(QStringLiteral("第 1 / 3 步 · 选设备"));
    m_title->setText(QStringLiteral("用哪台设备玩？"));
    m_subtitle->setText(QStringLiteral("先选设备，再选它上面跑什么系统，最后下载对应的游戏环境包。"));
    m_secondary->setText(QStringLiteral("上一步"));
    m_progress->hide();
    m_status->hide();

    m_primary->setText(QStringLiteral("下一步"));
    disconnect(m_primary, nullptr, this, nullptr);
    connect(m_primary, &QPushButton::clicked, this, [this]() {
        if (m_device.isEmpty()) {
            m_status->show();
            m_status->setText(QStringLiteral("先选一个设备"));
            return;
        }
        m_step = StepSystem;
        render();
    });

    for (const QString &device : EnvCatalog::devices()) {
        m_container->addWidget(makeCard(
            EnvCatalog::deviceTitle(device), EnvCatalog::deviceDesc(device),
            device == EnvCatalog::DevicesPc ? QStringLiteral("可选 Windows 11 / 10 / 7")
                                            : QStringLiteral("可选 Android 8-10 / 11-15 / 鸿蒙兼容"),
            device == m_device, true, [this, device]() {
                m_device = device;
                m_system.clear();
                EnvStore::setDevice(device);
                EnvStore::setSystem(QString());
                m_step = StepSystem;
                render();
            }));
    }
}

void EnvSetupWindow::renderSystemStep()
{
    m_stepLabel->setText(QStringLiteral("第 2 / 3 步 · 选系统"));
    m_title->setText(QStringLiteral("选 %1 的系统").arg(EnvCatalog::deviceTitle(m_device)));
    m_subtitle->setText(QStringLiteral("电脑只给 Windows 选项；手机给安卓和鸿蒙兼容的选项。"));
    m_secondary->setText(QStringLiteral("上一步"));
    m_progress->hide();
    m_status->hide();

    m_primary->setText(QStringLiteral("下一步"));
    disconnect(m_primary, nullptr, this, nullptr);
    connect(m_primary, &QPushButton::clicked, this, [this]() {
        if (m_system.isEmpty()) {
            m_status->show();
            m_status->setText(QStringLiteral("先选一个系统"));
            return;
        }
        m_step = StepPack;
        render();
    });

    disconnect(m_secondary, nullptr, this, nullptr);
    connect(m_secondary, &QPushButton::clicked, this, [this]() {
        m_step = StepDevice;
        render();
    });

    for (const QString &system : EnvCatalog::systems(m_device)) {
        const EnvPack pack = EnvCatalog::packFor(m_device, system);
        const QString desc = pack.id.isEmpty()
                ? QStringLiteral("该系统的环境包正在准备中")
                : pack.desc + QStringLiteral("\n可玩：") + joinGames(pack.games);
        m_container->addWidget(makeCard(
            system, desc,
            pack.id.isEmpty() ? QString() : QStringLiteral("环境包 · %1").arg(pack.title),
            system == m_system, true, [this, system]() {
                m_system = system;
                EnvStore::setSystem(system);
                m_step = StepPack;
                render();
            }));
    }
}

void EnvSetupWindow::renderPackStep()
{
    m_stepLabel->setText(QStringLiteral("第 3 / 3 步 · 装环境"));
    m_title->setText(QStringLiteral("确认环境包"));
    m_subtitle->setText(QStringLiteral("这个环境包会下载到本机，装好之后游戏就跑在它里面。"));
    m_secondary->setText(QStringLiteral("上一步"));

    disconnect(m_secondary, nullptr, this, nullptr);
    connect(m_secondary, &QPushButton::clicked, this, [this]() {
        m_step = StepSystem;
        render();
    });

    const EnvPack pack = EnvCatalog::packFor(m_device, m_system);
    if (pack.id.isEmpty()) {
        m_status->show();
        m_status->setText(QStringLiteral("这个系统暂时没有可用环境包，先选别的一档。"));
        m_progress->hide();
        m_primary->setText(QStringLiteral("返回上一步"));
        disconnect(m_primary, nullptr, this, nullptr);
        connect(m_primary, &QPushButton::clicked, this, [this]() {
            m_step = StepSystem;
            render();
        });
        return;
    }

    m_container->addWidget(makeCard(
        pack.title, pack.desc + QStringLiteral("\n包含游戏：") + joinGames(pack.games),
        QStringLiteral("%1 · %2").arg(EnvCatalog::deviceTitle(pack.device), pack.system),
        true, false));

    auto *note = new QLabel(QStringLiteral(
        "包里三个文件：pack.json（游戏清单、渲染后端、帧率、按键映射、存档路径）"
        "+ launch.json（每个游戏怎么起、启动参数）+ README.md（这个环境怎么用）。"
        "三个全部下完才写就绪标记，缺一个都不算装好。"));
    note->setWordWrap(true);
    note->setStyleSheet(QStringLiteral("color: %1; font-size: 12px;").arg(kTextSecondary));
    m_container->addWidget(note);

    if (m_done) {
        m_progress->show();
        m_progress->setValue(100);
        m_status->show();
        m_primary->setText(QStringLiteral("进入主界面"));
        disconnect(m_primary, nullptr, this, nullptr);
        connect(m_primary, &QPushButton::clicked, this, [this]() { enterMain(); });
        return;
    }

    if (m_failed) {
        m_status->show();
        m_status->setText(QStringLiteral("下载失败：%1").arg(m_error));
    }

    m_primary->setText(m_failed ? QStringLiteral("重试下载") : QStringLiteral("下载并准备环境"));
    disconnect(m_primary, nullptr, this, nullptr);
    connect(m_primary, &QPushButton::clicked, this, [this]() { startDownload(); });
}

void EnvSetupWindow::renderReadyStep()
{
    m_stepLabel->setText(QStringLiteral("环境就绪"));
    m_title->setText(QStringLiteral("环境已就绪"));
    m_subtitle->setText(QStringLiteral("以后启动游戏都从这个环境进。"));
    m_secondary->setText(QStringLiteral("更换设备 / 系统"));
    m_progress->hide();
    m_status->hide();

    const EnvPack pack = EnvCatalog::packById(EnvStore::installedId());
    if (!pack.id.isEmpty()) {
        m_container->addWidget(makeCard(
            pack.title, pack.desc + QStringLiteral("\n包含游戏：") + joinGames(pack.games),
            QStringLiteral("已就绪 · %1 个文件 · %2")
                .arg(pack.files().size())
                .arg(EnvStore::humanSize(EnvStore::packBytes(pack.id))),
            true, false));
    }

    auto *note = new QLabel(QStringLiteral("想换设备或者换系统，点下面「更换设备 / 系统」重新走一遍。"));
    note->setWordWrap(true);
    note->setStyleSheet(QStringLiteral("color: %1; font-size: 12px;").arg(kTextSecondary));
    m_container->addWidget(note);

    m_primary->setText(QStringLiteral("进入主界面"));
    disconnect(m_primary, nullptr, this, nullptr);
    connect(m_primary, &QPushButton::clicked, this, [this]() { enterMain(); });

    disconnect(m_secondary, nullptr, this, nullptr);
    connect(m_secondary, &QPushButton::clicked, this, [this]() {
        m_step = StepDevice;
        m_done = false;
        m_failed = false;
        render();
    });
}

void EnvSetupWindow::startDownload()
{
    const EnvPack pack = EnvCatalog::packFor(m_device, m_system);
    if (pack.id.isEmpty() || m_downloading) {
        return;
    }
    m_downloading = true;
    m_failed = false;
    m_done = false;
    m_progress->show();
    m_progress->setValue(0);
    m_status->show();
    m_status->setText(QStringLiteral("正在连接…"));
    m_primary->setEnabled(false);
    m_primary->setText(QStringLiteral("正在下载…"));
    m_downloader->start(pack);
}

void EnvSetupWindow::goBack()
{
    if (m_step == StepPack) {
        m_step = StepSystem;
    } else if (m_step == StepSystem) {
        m_step = StepDevice;
    }
    render();
}

void EnvSetupWindow::enterMain()
{
    emit finished();
    close();
}
