#pragma once

#include <QObject>
#include <QStringList>

#include <memory>

#include "envpack.h"

class QNetworkAccessManager;
class QNetworkReply;
class QFile;

/** 多文件下载器：按顺序把环境包里的文件拉到 envs/<id>/，全程报进度。 */
class EnvDownloader : public QObject
{
    Q_OBJECT

public:
    explicit EnvDownloader(QObject *parent = nullptr);
    ~EnvDownloader() override;

    void start(const EnvPack &pack);
    void cancel();
    bool isRunning() const { return m_running; }

signals:
    /** fileIndex 从 1 开始，percent 拿不到长度时为 -1。 */
    void progress(int fileIndex, int fileCount, int percent, qint64 bytes, qint64 total);
    void finished(const QString &dirPath);
    void failed(const QString &message);

private:
    void fetchNext();
    void onReplyFinished();
    void onReadyRead();

    std::unique_ptr<QNetworkAccessManager> m_network;
    QNetworkReply *m_reply = nullptr;
    EnvPack m_pack;
    QStringList m_files;
    int m_index = -1;
    qint64 m_bytes = 0;
    qint64 m_total = 0;
    bool m_running = false;
    QFile *m_out = nullptr;
};
