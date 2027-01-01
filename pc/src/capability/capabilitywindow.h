#ifndef CAPABILITYWINDOW_H
#define CAPABILITYWINDOW_H

#include <QHash>
#include <QWidget>

class QCloseEvent;
class QLabel;
class CapabilityRow;

/**
 * 电脑端「系统能力自检」页：与手机端权限页一一对应，
 * 但每一项都指向 Windows 真实开关，不在应用里假装授权。
 */
class CapabilityWindow : public QWidget
{
    Q_OBJECT

public:
    explicit CapabilityWindow(QWidget *parent = nullptr);

    /// 首次进入才自动弹这一页，之后从主界面手动打开
    static bool isFirstRun();
    static void markDone();

signals:
    void finished();

protected:
    void closeEvent(QCloseEvent *event) override;

private:
    void scanAll();
    void handleAction(const QString &key);

    QHash<QString, CapabilityRow *> m_rows;
    QLabel *m_footer = nullptr;
    QLabel *m_summary = nullptr;
    bool m_finished = false;
};

#endif // CAPABILITYWINDOW_H
