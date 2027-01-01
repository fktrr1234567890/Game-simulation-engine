#include "capabilityrow.h"

#include <QHBoxLayout>
#include <QLabel>
#include <QPushButton>
#include <QVBoxLayout>

CapabilityRow::CapabilityRow(const CapabilityItem &item, QWidget *parent)
    : QWidget(parent)
    , m_key(item.key)
{
    auto *root = new QHBoxLayout(this);
    root->setContentsMargins(28, 16, 28, 16);
    root->setSpacing(16);

    auto *texts = new QVBoxLayout();
    texts->setSpacing(6);

    auto *title = new QLabel(item.title, this);
    title->setStyleSheet(QStringLiteral(
        "color: #1B2748; font-size: 16px; font-weight: 600; background: transparent;"));

    auto *desc = new QLabel(item.desc, this);
    desc->setStyleSheet(QStringLiteral(
        "color: #8A94AD; font-size: 13px; background: transparent;"));

    texts->addWidget(title);
    texts->addWidget(desc);
    root->addLayout(texts, 1);

    m_status = new QLabel(this);
    m_status->setMinimumWidth(84);
    m_status->setAlignment(Qt::AlignRight | Qt::AlignVCenter);
    root->addWidget(m_status);

    m_action = new QPushButton(item.actionText, this);
    m_action->setCursor(Qt::PointingHandCursor);
    m_action->setFixedHeight(30);
    m_action->setStyleSheet(QStringLiteral(
        "QPushButton { color: #2F6BFF; background: transparent; border: 1px solid #C9D8FF;"
        " border-radius: 15px; padding: 0 16px; font-size: 13px; }"
        "QPushButton:hover { background: #F2F6FF; }"
        "QPushButton:disabled { color: #B7C0D4; border-color: #E6EBF5; }"));
    connect(m_action, &QPushButton::clicked, this, [this]() { emit actionRequested(m_key); });
    root->addWidget(m_action);

    render(item);
}

void CapabilityRow::render(const CapabilityItem &item)
{
    m_key = item.key;
    m_action->setText(item.actionText);
    m_action->setEnabled(item.status != CapabilityItem::Unknown);

    QString color;
    switch (item.status) {
    case CapabilityItem::Granted:
        color = QStringLiteral("#17A673");
        break;
    case CapabilityItem::Missing:
        color = QStringLiteral("#E08A2E");
        break;
    default:
        color = QStringLiteral("#8A94AD");
        break;
    }
    m_status->setText(item.statusText);
    m_status->setStyleSheet(QStringLiteral("color: %1; font-size: 13px; background: transparent;")
                                .arg(color));
    setToolTip(item.hint);
}
