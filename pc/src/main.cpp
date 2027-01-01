#include <QApplication>
#include <QLabel>
#include <QPushButton>
#include <QVBoxLayout>
#include <QWidget>

#include "capability/capabilitywindow.h"
#include "splashwindow.h"

namespace {

/** 主界面占位：白底 + 一个随时可重开系统能力自检的入口。 */
QWidget *buildMainWindow()
{
    auto *main = new QWidget();
    main->setWindowTitle(QStringLiteral("游戏模拟引擎"));
    main->resize(1120, 720);
    main->setStyleSheet(QStringLiteral("QWidget { background: #FFFFFF; }"));

    auto *layout = new QVBoxLayout(main);
    layout->setAlignment(Qt::AlignCenter);
    layout->setSpacing(18);

    auto *hint = new QLabel(QStringLiteral("主界面施工中"), main);
    hint->setAlignment(Qt::AlignCenter);
    hint->setStyleSheet(QStringLiteral(
        "color: #8A94AD; font-size: 16px; letter-spacing: 1px;"));

    auto *check = new QPushButton(QStringLiteral("系统能力自检"), main);
    check->setCursor(Qt::PointingHandCursor);
    check->setFixedHeight(36);
    check->setStyleSheet(QStringLiteral(
        "QPushButton { color: #FFFFFF; background: #2F6BFF; border: none;"
        " border-radius: 18px; padding: 0 24px; font-size: 14px; }"
        "QPushButton:hover { background: #2258E0; }"));

    layout->addWidget(hint, 0, Qt::AlignHCenter);
    layout->addWidget(check, 0, Qt::AlignHCenter);

    QObject::connect(check, &QPushButton::clicked, [main]() {
        auto *window = new CapabilityWindow();
        window->setAttribute(Qt::WA_DeleteOnClose);
        window->show();
    });

    return main;
}

} // namespace

/**
 * 电脑端入口：启动页 2 秒（白底 + 图标 + 标语）→ 首次进系统能力自检页 → 主界面。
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

        if (CapabilityWindow::isFirstRun()) {
            auto *check = new CapabilityWindow();
            check->setAttribute(Qt::WA_DeleteOnClose);
            check->show();
            QObject::connect(check, &CapabilityWindow::finished, [main]() {
                main->show();
            });
        } else {
            main->show();
        }
    });

    return app.exec();
}
