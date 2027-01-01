#include "splashwindow.h"

#include <QGuiApplication>
#include <QLabel>
#include <QPainter>
#include <QPixmap>
#include <QScreen>
#include <QSvgRenderer>
#include <QTimer>
#include <QVBoxLayout>

namespace {

/// 用矢量源渲染图标位图，按设备像素比缩放，保证高分屏清晰
QPixmap renderLogo(int edge)
{
    const qreal dpr = qGuiApp ? qGuiApp->devicePixelRatio() : 1.0;
    QPixmap pm(QSize(edge, edge) * dpr);
    pm.setDevicePixelRatio(dpr);
    pm.fill(Qt::transparent);

#ifdef APP_ICON_SVG_PATH
    QSvgRenderer renderer(QString::fromUtf8(APP_ICON_SVG_PATH));
    if (renderer.isValid()) {
        QPainter painter(&pm);
        painter.setRenderHint(QPainter::Antialiasing, true);
        painter.setRenderHint(QPainter::SmoothPixmapTransform, true);
        renderer.render(&painter, QRectF(0, 0, edge, edge));
    }
#endif
    return pm;
}

} // namespace

SplashWindow::SplashWindow(QWidget *parent)
    : QWidget(parent)
{
    setWindowFlags(Qt::SplashScreen | Qt::FramelessWindowHint);
    setFixedSize(880, 600);
    setStyleSheet(QStringLiteral("QWidget { background: #FFFFFF; }"));

    auto *layout = new QVBoxLayout(this);
    layout->setContentsMargins(0, 0, 0, 24);
    layout->setSpacing(0);
    layout->setAlignment(Qt::AlignCenter);

    auto *logo = new QLabel(this);
    logo->setPixmap(renderLogo(264));
    logo->setFixedSize(264, 264);
    logo->setAlignment(Qt::AlignCenter);

    auto *tagline = new QLabel(QStringLiteral("让游戏随时随地，立即开玩"), this);
    tagline->setAlignment(Qt::AlignCenter);
    tagline->setStyleSheet(QStringLiteral(
        "color: #1B2748;"
        "font-family: 'Microsoft YaHei', 'PingFang SC', 'Noto Sans CJK SC', sans-serif;"
        "font-size: 28px;"
        "font-weight: 500;"
        "letter-spacing: 2px;"
        "background: transparent;"));

    layout->addWidget(logo, 0, Qt::AlignHCenter);
    layout->addSpacing(30);
    layout->addWidget(tagline, 0, Qt::AlignHCenter);
    layout->addStretch(1);

    if (auto *screen = QGuiApplication::primaryScreen()) {
        move(screen->geometry().center() - rect().center());
    }

    QTimer::singleShot(kDurationMs, this, [this]() { emit finished(); });
}
