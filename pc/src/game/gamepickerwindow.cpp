#include "gamepickerwindow.h"

#include <QDir>
#include <QFile>
#include <QFrame>
#include <QHBoxLayout>
#include <QLabel>
#include <QListWidget>
#include <QMessageBox>
#include <QPushButton>
#include <QScrollArea>
#include <QVBoxLayout>

#include "env/envcatalog.h"
#include "env/envstore.h"
#include "steamlauncher.h"

namespace {

QString kText = QStringLiteral("#1B2748");
QString kSub = QStringLiteral("#8A94AD");
QString kBlue = QStringLiteral("#2F6BFF");
QString kSoft = QStringLiteral("#F0F3F9");

const int kFps[] = {30, 60, 90, 120};
const char *kRes[] = {"720p", "1080p", "2K"};
const char *kQuality[] = {"流畅", "均衡", "高清"};

} // namespace

GamePickerWindow::GamePickerWindow(QWidget *parent)
    : QWidget(parent)
{
    setWindowTitle(QStringLiteral("游戏模拟引擎 · 选择游戏"));
    resize(1120, 680);
    setStyleSheet(QStringLiteral("QWidget { background: #FFFFFF; }"));

    const QString packId = EnvStore::installedId();
    const EnvPack pack = EnvCatalog::packById(packId);
    m_packId = packId;
    m_system = pack.system;
    m_games = pack.games;

    auto *root = new QVBoxLayout(this);
    root->setContentsMargins(20, 16, 20, 12);
    root->setSpacing(8);

    auto *top = new QHBoxLayout();
    auto *back = new QPushButton(QStringLiteral("‹ 返回"), this);
    back->setCursor(Qt::PointingHandCursor);
    back->setFlat(true);
    back->setStyleSheet(QStringLiteral("QPushButton { color: %1; border: none; font-size: 14px; }")
                            .arg(kSub));
    connect(back, &QPushButton::clicked, this, [this]() {
        emit finished();
        close();
    });

    auto *title = new QLabel(QStringLiteral("选择游戏"), this);
    title->setStyleSheet(QStringLiteral(
        "color: %1; font-size: 20px; font-weight: 600; font-family: 'Microsoft YaHei';")
                             .arg(kText));

    auto *env = new QLabel(QStringLiteral("%1 · %2  |  %3")
                               .arg(EnvCatalog::deviceTitle(pack.device), pack.system, pack.title),
                           this);
    env->setStyleSheet(QStringLiteral("color: %1; font-size: 12px;").arg(kSub));

    top->addWidget(back);
    top->addWidget(title);
    top->addStretch(1);
    top->addWidget(env);
    root->addLayout(top);

    auto *body = new QHBoxLayout();
    body->setSpacing(12);
    root->addLayout(body, 1);

    m_list = new QListWidget(this);
    m_list->setFixedWidth(300);
    m_list->setFrameShape(QFrame::NoFrame);
    m_list->setStyleSheet(QStringLiteral(
        "QListWidget { border: none; }"
        "QListWidget::item { background: #FFFFFF; border: 1px solid #E6EBF5; border-radius: 14px;"
        " padding: 12px; margin: 0 0 8px 0; color: %1; font-size: 15px; }"
        "QListWidget::item:selected { background: #F4F7FF; border: 1px solid #C9D8FF;"
        " color: %1; }").arg(kText));
    m_list->addItem(QStringLiteral("Steam\n环境生态 · 官方客户端"));
    for (const QString &game : m_games) {
        m_list->addItem(game + QStringLiteral("\n环境内游戏"));
    }
    body->addWidget(m_list);

    auto *right = new QScrollArea(this);
    right->setWidgetResizable(true);
    right->setFrameShape(QFrame::NoFrame);
    auto *holder = new QWidget();
    m_detail = new QVBoxLayout(holder);
    m_detail->setContentsMargins(8, 0, 8, 8);
    m_detail->setSpacing(6);
    m_detail->setAlignment(Qt::AlignTop);
    right->setWidget(holder);
    body->addWidget(right, 1);

    m_log = new QLabel(this);
    m_log->setStyleSheet(QStringLiteral("color: %1; font-size: 12px;").arg(kSub));
    root->addWidget(m_log);

    connect(m_list, &QListWidget::currentRowChanged, this, [this](int row) {
        m_index = qMax(row, 0);
        renderDetail();
    });

    m_list->setCurrentRow(0);
    renderDetail();
}

GamePickerWindow::~GamePickerWindow() = default;

QLabel *GamePickerWindow::label(const QString &text)
{
    auto *view = new QLabel(text, this);
    view->setStyleSheet(QStringLiteral("color: %1; font-size: 12px;").arg(kSub));
    return view;
}

QWidget *GamePickerWindow::infoLine(const QString &text)
{
    auto *view = new QLabel(text, this);
    view->setWordWrap(true);
    view->setStyleSheet(QStringLiteral(
        "background: %1; color: %2; font-size: 12px; padding: 8px 10px; border-radius: 8px;")
                            .arg(kSoft, kText));
    return view;
}

QWidget *GamePickerWindow::chip(const QString &text, bool active,
                                const std::function<void()> &onClick)
{
    auto *button = new QPushButton(text, this);
    button->setCursor(Qt::PointingHandCursor);
    button->setStyleSheet(active
        ? QStringLiteral("QPushButton { color: #FFFFFF; background: %1; border: none;"
                         " border-radius: 14px; padding: 7px 14px; font-size: 12px; }").arg(kBlue)
        : QStringLiteral("QPushButton { color: %1; background: #FFFFFF; border: 1px solid #E6EBF5;"
                         " border-radius: 14px; padding: 7px 14px; font-size: 12px; }").arg(kText));
    connect(button, &QPushButton::clicked, this, onClick);
    return button;
}

void GamePickerWindow::renderDetail()
{
    while (QLayoutItem *item = m_detail->takeAt(0)) {
        if (QWidget *widget = item->widget()) {
            widget->deleteLater();
        }
        delete item;
    }

    const bool steam = m_index == 0;
    const QString name = steam ? QStringLiteral("Steam")
                               : m_games.value(m_index - 1, QStringLiteral("游戏"));

    auto *title = new QLabel(name, this);
    title->setStyleSheet(QStringLiteral(
        "color: %1; font-size: 20px; font-weight: 600; font-family: 'Microsoft YaHei';")
                             .arg(kText));
    m_detail->addWidget(title);

    auto *desc = new QLabel(steam
        ? QStringLiteral("环境里的正牌 Steam，启动就是本机真实的 steam.exe，不是仿的界面。"
                         "库里的游戏下到 C:\\Program Files (x86)\\Steam\\steamapps。")
        : QStringLiteral("这个游戏跑在当前环境里，帧率和画质按下面的设置走。"), this);
    desc->setWordWrap(true);
    desc->setStyleSheet(QStringLiteral("color: %1; font-size: 12px;").arg(kSub));
    m_detail->addWidget(desc);

    m_detail->addWidget(label(QStringLiteral("帧率")));
    auto *fpsRow = new QHBoxLayout();
    for (int i = 0; i < 4; ++i) {
        fpsRow->addWidget(chip(QStringLiteral("%1 帧").arg(kFps[i]), i == m_fps, [this, i]() {
            m_fps = i;
            renderDetail();
        }));
    }
    fpsRow->addStretch(1);
    m_detail->addLayout(fpsRow);

    m_detail->addWidget(label(QStringLiteral("分辨率")));
    auto *resRow = new QHBoxLayout();
    for (int i = 0; i < 3; ++i) {
        resRow->addWidget(chip(QString::fromUtf8(kRes[i]), i == m_res, [this, i]() {
            m_res = i;
            renderDetail();
        }));
    }
    resRow->addStretch(1);
    m_detail->addLayout(resRow);

    m_detail->addWidget(label(QStringLiteral("画质")));
    auto *qualityRow = new QHBoxLayout();
    for (int i = 0; i < 3; ++i) {
        qualityRow->addWidget(chip(QString::fromUtf8(kQuality[i]), i == m_quality, [this, i]() {
            m_quality = i;
            renderDetail();
        }));
    }
    qualityRow->addStretch(1);
    m_detail->addLayout(qualityRow);

    m_detail->addWidget(label(QStringLiteral("存储位置（C 盘映射）")));
    m_detail->addWidget(infoLine(steam
        ? QStringLiteral("C:\\Program Files (x86)\\Steam")
        : QStringLiteral("C:\\GameSim\\games\\%1").arg(name)));
    m_detail->addWidget(infoLine(QStringLiteral("映射到本机：%1")
                                     .arg(EnvStore::packDir(m_packId))));
    m_detail->addWidget(infoLine(QStringLiteral("存档：C:\\GameSim\\saves")));

    m_detail->addWidget(label(QStringLiteral("环境里的 Steam")));
    const QString exe = SteamLauncher::findSteamExe();
    m_detail->addWidget(infoLine(exe.isEmpty()
        ? QStringLiteral("本机没找到 steam.exe，点启动会打开官方下载页")
        : QStringLiteral("已找到：%1").arg(exe)));

    m_launch = new QPushButton(steam ? QStringLiteral("启动 Steam")
                                     : QStringLiteral("启动 %1").arg(name), this);
    m_launch->setCursor(Qt::PointingHandCursor);
    m_launch->setMinimumHeight(52);
    m_launch->setStyleSheet(QStringLiteral(
        "QPushButton { color: #FFFFFF; background: %1; border: none; border-radius: 26px;"
        " font-size: 16px; }"
        "QPushButton:hover { background: #2258E0; }").arg(kBlue));
    connect(m_launch, &QPushButton::clicked, this, [this]() { startSelected(); });
    m_detail->addWidget(m_launch);

    m_detail->addStretch(1);
}

void GamePickerWindow::startSelected()
{
    const bool steam = m_index == 0;
    log(QStringLiteral("启动：%1 · %2 帧 · %3 · %4")
            .arg(steam ? QStringLiteral("Steam") : m_games.value(m_index - 1),
                 QString::number(kFps[m_fps]),
                 QString::fromUtf8(kRes[m_res]),
                 QString::fromUtf8(kQuality[m_quality])));
    if (steam) {
        startSteam();
    } else {
        QMessageBox::information(this, QStringLiteral("游戏模拟引擎"),
                                 QStringLiteral("这个游戏的运行镜像还没接进来，接上就能从这里直接开。"));
    }
}

void GamePickerWindow::startSteam()
{
    QString error;
    if (SteamLauncher::launchInstalled(&error)) {
        log(QStringLiteral("已启动本机真实的 Steam：%1").arg(SteamLauncher::findSteamExe()));
        return;
    }
    log(error);
    auto answer = QMessageBox::question(this, QStringLiteral("还没装 Steam"),
                                        QStringLiteral("%1。要不要打开 Steam 官方下载页？")
                                            .arg(error),
                                        QMessageBox::Yes | QMessageBox::No);
    if (answer == QMessageBox::Yes) {
        SteamLauncher::openDownloadPage();
        QDir().mkpath(SteamLauncher::mappedDownloadsDir(m_packId));
        log(QStringLiteral("已打开官方页，下载好的安装包放进 %1 就是环境里的 C:\\Downloads")
                .arg(SteamLauncher::mappedDownloadsDir(m_packId)));
    }
}

void GamePickerWindow::log(const QString &message)
{
    m_log->setText(message);
}
