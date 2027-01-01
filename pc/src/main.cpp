#include <QApplication>
#include <QLabel>
#include <QVBoxLayout>
#include <QWidget>

#include "splashwindow.h"

/**
 * 电脑端入口：先显示约 2 秒启动页（白底 + 图标 + 标语），
 * 然后切到主界面（当前为占位窗口，功能待后续指令补充）。
 */
int main(int argc, char *argv[])
{
    QApplication app(argc, argv);
    app.setApplicationName(QStringLiteral("游戏模拟引擎"));

    auto *splash = new SplashWindow();
    splash->show();

    // 主界面占位：白底风格与启动页保持一致
    auto *main = new QWidget();
    main->setWindowTitle(QStringLiteral("游戏模拟引擎"));
    main->resize(1120, 720);
    main->setStyleSheet(QStringLiteral("QWidget { background: #FFFFFF; }"));
    auto *layout = new QVBoxLayout(main);
    auto *hint = new QLabel(QStringLiteral("主界面施工中"), main);
    hint->setAlignment(Qt::AlignCenter);
    hint->setStyleSheet(QStringLiteral("color: #8A94AD; font-size: 16px; letter-spacing: 1px;"));
    layout->addWidget(hint);

    QObject::connect(splash, &SplashWindow::finished, [splash, main]() {
        main->show();
        splash->close();
        splash->deleteLater();
    });

    return app.exec();
}
