#ifndef CAPABILITYROW_H
#define CAPABILITYROW_H

#include <QWidget>

#include "capabilityitem.h"

class QLabel;
class QPushButton;

/** 系统能力清单里的一行：名称 + 说明 + 真实状态 + 操作按钮。 */
class CapabilityRow : public QWidget
{
    Q_OBJECT

public:
    explicit CapabilityRow(const CapabilityItem &item, QWidget *parent = nullptr);

    void render(const CapabilityItem &item);
    QString key() const { return m_key; }

signals:
    void actionRequested(const QString &key);

private:
    QString m_key;
    QLabel *m_status = nullptr;
    QPushButton *m_action = nullptr;
};

#endif // CAPABILITYROW_H
