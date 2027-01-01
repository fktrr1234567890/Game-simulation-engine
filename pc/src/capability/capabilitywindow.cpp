#include "capabilitywindow.h"

#include <QCloseEvent>
#include <QHBoxLayout>
#include <QLabel>
#include <QMessageBox>
#include <QPushButton>
#include <QScrollArea>
#include <QSettings>
#include <QVBoxLayout>

#include "capabilityprobe.h"
#include "capabilityrow.h"

namespace {
const QString kSettingsOrg = QStringLiteral("GameSimulationEngine");
const QString kSettingsApp = QStringLiteral("CapabilityCheck");
const QString kDoneKey = QStringLiteral("first_run_done");
} // namespace

CapabilityWindow::CapabilityWindow(QWidget *parent)
    : QWidget(parent)
{
    setWindowTitle(QStringLiteral("游戏模拟引擎 · 系统能力自检"));
    resize(940, 680);
    setStyleSheet(QStringLiteral("QWidget { background: #FFFFFF; }"));

    auto *root = new QVBoxLayout(this);
    root->setContentsMargins(0, 0, 0, 0);
    root->setSpacing(0);

    auto *header = new QVBoxLayout();
    header->setContentsMargins(28, 28, 28, 12);
    header->setSpacing(8);

    auto *title = new QLabel(QStringLiteral("系统能力自检"), this);
    title->setStyleSheet(QStringLiteral(
        "color: #1B2748; font-size: 22px; font-weight: 600; background: transparent;"));
    auto *subtitle = new QLabel(
        QStringLiteral("每一项都对应 Windows 真实的隐私开关或文件能力，本页不会替系统做决定。"), this);
    subtitle->setStyleSheet(QStringLiteral(
        "color: #8A94AD; font-size: 13px; background: transparent;"));
    subtitle->setWordWrap(true);

    header->addWidget(title);
    header->addWidget(subtitle);
    root->addLayout(header);

    auto *scroll = new QScrollArea(this);
    scroll->setWidgetResizable(true);
    scroll->setFrameShape(QFrame::NoFrame);
    scroll->setStyleSheet(QStringLiteral("QScrollArea { background: #FFFFFF; border: none; }"));

    auto *listHost = new QWidget(scroll);
    auto *list = new QVBoxLayout(listHost);
    list->setContentsMargins(0, 0, 0, 0);
    list->setSpacing(0);

    const QVector<CapabilityItem> items = CapabilityProbe::scan();
    for (int i = 0; i < items.size(); ++i) {
        auto *row = new CapabilityRow(items.at(i), listHost);
        connect(row, &CapabilityRow::actionRequested, this, &CapabilityWindow::handleAction);
        m_rows.insert(items.at(i).key, row);

        auto *line = new QWidget(listHost);
        line->setFixedHeight(1);
        line->setStyleSheet(QStringLiteral("background: #F0F3F9;"));

        list->addWidget(row);
        if (i != items.size() - 1) {
            list->addWidget(line);
        }
    }
    list->addStretch(1);
    scroll->setWidget(listHost);
    root->addWidget(scroll, 1);

    auto *footerRow = new QHBoxLayout();
    footerRow->setContentsMargins(28, 12, 28, 20);
    footerRow->setSpacing(12);

    m_summary = new QLabel(this);
    m_summary->setStyleSheet(QStringLiteral(
        "color: #8A94AD; font-size: 13px; background: transparent;"));

    m_footer = new QLabel(this);
    m_footer->setStyleSheet(QStringLiteral(
        "color: #2F6BFF; font-size: 13px; background: transparent;"));

    auto *rescan = new QPushButton(QStringLiteral("重新扫描"), this);
    rescan->setCursor(Qt::PointingHandCursor);
    rescan->setFixedHeight(34);
    rescan->setStyleSheet(QStringLiteral(
        "QPushButton { color: #2F6BFF; background: #F2F6FF; border: none;"
        " border-radius: 17px; padding: 0 20px; font-size: 14px; }"
        "QPushButton:hover { background: #E4EDFF; }"));

    auto *done = new QPushButton(QStringLiteral("进入主界面"), this);
    done->setCursor(Qt::PointingHandCursor);
    done->setFixedHeight(34);
    done->setStyleSheet(QStringLiteral(
        "QPushButton { color: #FFFFFF; background: #2F6BFF; border: none;"
        " border-radius: 17px; padding: 0 22px; font-size: 14px; }"
        "QPushButton:hover { background: #2258E0; }"));

    connect(rescan, &QPushButton::clicked, this, [this]() {
        m_footer->setText(QString());
        scanAll();
    });
    connect(done, &QPushButton::clicked, this, [this]() {
        markDone();
        close();
    });

    footerRow->addWidget(m_summary, 1);
    footerRow->addWidget(m_footer);
    footerRow->addWidget(rescan);
    footerRow->addWidget(done);
    root->addLayout(footerRow);

    scanAll();
}

void CapabilityWindow::scanAll()
{
    const QVector<CapabilityItem> items = CapabilityProbe::scan();
    int granted = 0;
    for (const CapabilityItem &item : items) {
        CapabilityRow *row = m_rows.value(item.key);
        if (row) {
            row->render(item);
        }
        if (item.status == CapabilityItem::Granted) {
            ++granted;
        }
    }
    m_summary->setText(QStringLiteral("已就绪 %1 / %2 项").arg(granted).arg(items.size()));
}

void CapabilityWindow::handleAction(const QString &key)
{
    const QVector<CapabilityItem> items = CapabilityProbe::scan();
    for (const CapabilityItem &item : items) {
        if (item.key != key) {
            continue;
        }

        if (key == QLatin1String("shortcut")) {
            QString message;
            const bool ok = CapabilityProbe::createDesktopShortcut(&message);
            m_footer->setText(message);
            m_footer->setStyleSheet(ok
                ? QStringLiteral("color: #17A673; font-size: 13px; background: transparent;")
                : QStringLiteral("color: #E08A2E; font-size: 13px; background: transparent;"));
            scanAll();
            return;
        }

        if (key == QLatin1String("overlay")) {
            const bool onTop = !(windowFlags() & Qt::WindowStaysOnTopHint);
            setWindowFlag(Qt::WindowStaysOnTopHint, onTop);
            show();
            m_footer->setText(onTop ? QStringLiteral("已置顶，再点一次可取消")
                                    : QStringLiteral("已取消置顶"));
            m_footer->setStyleSheet(QStringLiteral(
                "color: #2F6BFF; font-size: 13px; background: transparent;"));
            return;
        }

        if (key == QLatin1String("storage")) {
            scanAll();
            m_footer->setText(QStringLiteral("已重新测试文档目录读写"));
            m_footer->setStyleSheet(QStringLiteral(
                "color: #2F6BFF; font-size: 13px; background: transparent;"));
            return;
        }

        if (!CapabilityProbe::openSystemPage(item)) {
            QMessageBox::information(this, QStringLiteral("无法跳转"),
                                     QStringLiteral("这台系统没有开放该项设置页，请手动到 "
                                                    "Windows 设置 → 隐私和安全性 里查看。"));
            return;
        }
        m_footer->setText(QStringLiteral("已打开 Windows 设置页，改完回来点「重新扫描」"));
        m_footer->setStyleSheet(QStringLiteral(
            "color: #2F6BFF; font-size: 13px; background: transparent;"));
        return;
    }
}

void CapabilityWindow::closeEvent(QCloseEvent *event)
{
    markDone();
    if (!m_finished) {
        m_finished = true;
        emit finished();
    }
    QWidget::closeEvent(event);
}

bool CapabilityWindow::isFirstRun()
{
    QSettings settings(kSettingsOrg, kSettingsApp);
    return !settings.value(kDoneKey, false).toBool();
}

void CapabilityWindow::markDone()
{
    QSettings settings(kSettingsOrg, kSettingsApp);
    settings.setValue(kDoneKey, true);
}
