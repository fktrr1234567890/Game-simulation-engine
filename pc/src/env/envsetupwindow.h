#pragma once

#include <QHash>
#include <QString>
#include <QStringList>
#include <QWidget>

#include <functional>

class QEvent;
class QLabel;
class QProgressBar;
class QPushButton;
class QVBoxLayout;
class QFrame;

class EnvDownloader;

/**
 * 电脑端的三步装环境页：选设备（电脑 / 手机）→ 选系统（电脑只有 Windows）→ 下载环境包。
 * 白底风格，和手机端同款。
 */
class EnvSetupWindow : public QWidget
{
    Q_OBJECT

public:
    explicit EnvSetupWindow(QWidget *parent = nullptr);
    ~EnvSetupWindow() override;

signals:
    void finished();

protected:
    bool eventFilter(QObject *watched, QEvent *event) override;

private:
    enum Step { StepDevice = 0, StepSystem, StepPack, StepReady };

    void render();
    void renderDeviceStep();
    void renderSystemStep();
    void renderPackStep();
    void renderReadyStep();
    void goBack();
    void startDownload();
    void enterMain();

    QWidget *makeCard(const QString &title, const QString &desc, const QString &extra,
                      bool selected, bool clickable, const std::function<void()> &onClick = {});
    static QString joinGames(const QStringList &games);

    QLabel *m_stepLabel = nullptr;
    QLabel *m_title = nullptr;
    QLabel *m_subtitle = nullptr;
    QLabel *m_status = nullptr;
    QProgressBar *m_progress = nullptr;
    QPushButton *m_primary = nullptr;
    QPushButton *m_secondary = nullptr;
    QVBoxLayout *m_container = nullptr;

    EnvDownloader *m_downloader = nullptr;
    int m_step = StepDevice;
    QHash<QObject *, std::function<void()>> m_cardActions;

    QString m_device;
    QString m_system;
    bool m_downloading = false;
    bool m_done = false;
    bool m_failed = false;
    QString m_error;
};
