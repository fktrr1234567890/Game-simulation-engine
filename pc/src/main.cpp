#include <QApplication>
#include <QFrame>
#include <QLabel>
#include <QMessageBox>
#include <QPushButton>
#include <QVBoxLayout>
#include <QWidget>

#include "capability/capabilitywindow.h"
#include "env/envcatalog.h"
#include "env/envsetupwindow.h"
#include "env/envstore.h"
#include "game/gamepickerwindow.h"
#include "splashwindow.h"

namespace {

QString joinGames(const QStringList &games)
{
    return games.join(QStringLiteral("、"));
}

/**
 * 主界面：白底，显示当前装好的游戏环境，外加「启动环境 / 更换设备系统 / 系统能力自检」。
 * 环境没装好时会先被带去装环境，所以这里默认是有环境的。
 */
QWidget *buildMainWindow()
{
    auto *main = new QWidget();
    main->setWindowTitle(QStringLiteral("游戏模拟引擎"));
    main->resize(1120, 720);
    main->setStyleSheet(QStringLiteral("QWidget { background: #FFFFFF; }"));

    auto *root = new QVBoxLayout(main);
    root->setContentsMargins(32, 28, 32, 28);
    root->setSpacing(14);
    root->setAlignment(Qt::AlignTop);

    auto *appName = new QLabel(QStringLiteral("游戏模拟引擎"), main);
    appName->setStyleSheet(QStringLiteral(
        "color: #1B2748; font-size: 22px; font-weight: 600; font-family: 'Microsoft YaHei';"));

    auto *envMeta = new QLabel(main);
    envMeta->setStyleSheet(QStringLiteral("color: #8A94AD; font-size: 12px; letter-spacing: 1px;"));

    auto *card = new QFrame(main);
    card->setStyleSheet(QStringLiteral(
        "QFrame { background: #FFFFFF; border: 1px solid #E6EBF5; border-radius: 16px; }"));
    auto *cardLayout = new QVBoxLayout(card);
    cardLayout->setContentsMargins(20, 18, 20, 18);
    cardLayout->setSpacing(8);

    auto *envTitle = new QLabel(card);
    envTitle->setStyleSheet(QStringLiteral(
        "color: #1B2748; font-size: 17px; font-weight: 600; border: none;"
        " font-family: 'Microsoft YaHei';"));

    auto *envDesc = new QLabel(card);
    envDesc->setWordWrap(true);
    envDesc->setStyleSheet(QStringLiteral(
        "color: #8A94AD; font-size: 13px; border: none; background: transparent;"));

    cardLayout->addWidget(envTitle);
    cardLayout->addWidget(envDesc);

    auto *launch = new QPushButton(QStringLiteral("启动环境"), main);
    launch->setCursor(Qt::PointingHandCursor);
    launch->setFixedHeight(52);
    launch->setStyleSheet(QStringLiteral(
        "QPushButton { color: #FFFFFF; background: #2F6BFF; border: none; border-radius: 26px;"
        " font-size: 16px; }"
        "QPushButton:hover { background: #2258E0; }"));

    auto *changeEnv = new QPushButton(QStringLiteral("更换设备 / 系统"), main);
    changeEnv->setCursor(Qt::PointingHandCursor);
    changeEnv->setFixedHeight(34);
    changeEnv->setStyleSheet(QStringLiteral(
        "QPushButton { color: #8A94AD; background: transparent; border: none; font-size: 14px; }"
        "QPushButton:hover { color: #2F6BFF; }"));

    auto *check = new QPushButton(QStringLiteral("系统能力自检"), main);
    check->setCursor(Qt::PointingHandCursor);
    check->setFixedHeight(34);
    check->setStyleSheet(QStringLiteral(
        "QPushButton { color: #8A94AD; background: transparent; border: none; font-size: 14px; }"
        "QPushButton:hover { color: #2F6BFF; }"));

    root->addWidget(appName);
    root->addWidget(envMeta);
    root->addWidget(card);
    root->addWidget(launch);
    root->addWidget(changeEnv);
    root->addWidget(check);
    root->addStretch(1);

    auto refresh = [envMeta, envTitle, envDesc]() {
        const EnvPack pack = EnvCatalog::packById(EnvStore::installedId());
        if (pack.id.isEmpty()) {
            envMeta->setText(QStringLiteral("还没有准备环境"));
            envTitle->setText(QStringLiteral("还没有准备环境"));
            envDesc->setText(QStringLiteral(
                "点下面「更换设备 / 系统」走一遍：选设备 → 选系统 → 下载环境包。"));
            return;
        }
        envMeta->setText(QStringLiteral("当前环境：%1 · %2")
                             .arg(EnvCatalog::deviceTitle(pack.device), pack.system));
        envTitle->setText(pack.title);
        envDesc->setText(pack.desc + QStringLiteral("\n包含游戏：") + joinGames(pack.games)
                         + QStringLiteral("\n环境包：%1 个文件 · %2（已装在本机）")
                               .arg(pack.files().size())
                               .arg(EnvStore::humanSize(EnvStore::packBytes(pack.id))));
    };
    refresh();

    QObject::connect(launch, &QPushButton::clicked, main, [main]() {
        if (!EnvStore::isReady()) {
            QMessageBox::information(main, QStringLiteral("游戏模拟引擎"),
                                     QStringLiteral("环境还没准备好，先去「更换设备 / 系统」装一个。"));
            return;
        }
        // 进游戏选择页：左边列表（第一个是 Steam），右边帧率 / 设置 / 启动
        auto *picker = new GamePickerWindow();
        picker->setAttribute(Qt::WA_DeleteOnClose);
        picker->show();
    });

    QObject::connect(changeEnv, &QPushButton::clicked, main, [main, refresh]() {
        auto *setup = new EnvSetupWindow();
        setup->setAttribute(Qt::WA_DeleteOnClose);
        QObject::connect(setup, &EnvSetupWindow::finished, main, refresh);
        setup->show();
    });

    QObject::connect(check, &QPushButton::clicked, main, [main]() {
        auto *window = new CapabilityWindow();
        window->setAttribute(Qt::WA_DeleteOnClose);
        window->show();
    });

    return main;
}

} // namespace

/**
 * 电脑端入口：启动页 2 秒（白底 + 图标 + 标语）→ 首次系统能力自检 → 装环境（选设备 → 选系统 →
 * 下载环境包）→ 主界面 → 游戏选择（第一个是 Steam，直接拉起真实 steam.exe）。
 */
int main(int argc, char *argv[])
{
    QApplication app(argc, argv);
    app.setApplicationName(QStringLiteral("游戏模拟引擎"));

    auto *splash = new SplashWindow();
    splash->show();

    auto *main = buildMainWindow();

    QObject::connect(splash, &SplashWindow::finished, [splash, main]() {
        splash->close();
        splash->deleteLater();

        // 1) 首次先过系统能力自检，2) 再选设备 / 系统并下载环境包，3) 最后主界面
        auto openEnv = [main]() {
            if (!EnvStore::isReady()) {
                auto *setup = new EnvSetupWindow();
                setup->setAttribute(Qt::WA_DeleteOnClose);
                QObject::connect(setup, &EnvSetupWindow::finished, main, [main]() { main->show(); });
                setup->show();
                return;
            }
            main->show();
        };

        if (CapabilityWindow::isFirstRun()) {
            auto *check = new CapabilityWindow();
            check->setAttribute(Qt::WA_DeleteOnClose);
            check->show();
            QObject::connect(check, &CapabilityWindow::finished, [openEnv]() { openEnv(); });
        } else {
            openEnv();
        }
    });

    return app.exec();
}
