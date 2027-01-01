#ifndef SPLASHWINDOW_H
#define SPLASHWINDOW_H

#include <QWidget>

/**
 * 启动页（电脑端）：纯白背景，居中应用图标，图标下方一行标语。
 * 停留约 2000ms 后发出 finished()，由 main.cpp 切到主界面。
 */
class SplashWindow : public QWidget
{
    Q_OBJECT

public:
    explicit SplashWindow(QWidget *parent = nullptr);

    /// 启动页停留时长（毫秒）
    static constexpr int kDurationMs = 2000;

signals:
    void finished();
};

#endif // SPLASHWINDOW_H
