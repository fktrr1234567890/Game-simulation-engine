#pragma once

#include <QString>
#include <QStringList>
#include <QWidget>

#include <functional>

class QLabel;
class QListWidget;
class QPushButton;
class QVBoxLayout;

/**
 * 电脑端的游戏选择页：左边游戏列表（第一个是 Steam），右边是帧率 / 分辨率 / 画质 / 存储
 * 和「启动」。Steam 启动走 SteamLauncher，拉起本机真实的官方 exe。
 */
class GamePickerWindow : public QWidget
{
    Q_OBJECT

public:
    explicit GamePickerWindow(QWidget *parent = nullptr);
    ~GamePickerWindow() override;

signals:
    void finished();

private:
    void renderDetail();
    QWidget *chip(const QString &text, bool active, const std::function<void()> &onClick);
    QWidget *infoLine(const QString &text);
    QLabel *label(const QString &text);
    void startSelected();
    void startSteam();
    void log(const QString &message);

    QListWidget *m_list = nullptr;
    QVBoxLayout *m_detail = nullptr;
    QLabel *m_log = nullptr;
    QPushButton *m_launch = nullptr;

    QString m_packId;
    QString m_system;
    QStringList m_games;
    int m_index = 0;
    int m_fps = 1;
    int m_res = 1;
    int m_quality = 1;
};
