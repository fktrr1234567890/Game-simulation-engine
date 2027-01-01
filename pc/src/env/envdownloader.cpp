#include "envdownloader.h"

#include <QDir>
#include <QFile>
#include <QNetworkAccessManager>
#include <QNetworkReply>
#include <QNetworkRequest>
#include <QUrl>

#include "envstore.h"

EnvDownloader::EnvDownloader(QObject *parent)
    : QObject(parent)
    , m_network(std::make_unique<QNetworkAccessManager>())
{
}

EnvDownloader::~EnvDownloader()
{
    cancel();
}

void EnvDownloader::start(const EnvPack &pack)
{
    if (m_running) {
        return;
    }
    m_pack = pack;
    m_files = pack.files();
    m_index = -1;
    m_running = true;

    const QString dir = EnvStore::packDir(pack.id);
    if (!QDir().mkpath(dir)) {
        m_running = false;
        emit failed(QStringLiteral("无法创建目录：%1").arg(dir));
        return;
    }
    fetchNext();
}

void EnvDownloader::cancel()
{
    if (m_reply) {
        m_reply->abort();
        m_reply->deleteLater();
        m_reply = nullptr;
    }
    if (m_out) {
        m_out->close();
        delete m_out;
        m_out = nullptr;
    }
    m_running = false;
}

void EnvDownloader::fetchNext()
{
    ++m_index;
    if (m_index >= m_files.size()) {
        m_running = false;
        const QString dir = EnvStore::packDir(m_pack.id);
        QFile flag(EnvStore::readyFlag(m_pack.id));
        if (!flag.open(QIODevice::WriteOnly)) {
            emit failed(QStringLiteral("写就绪标记失败"));
            return;
        }
        flag.write(QByteArrayLiteral("ready\n"));
        flag.close();
        emit finished(dir);
        return;
    }

    const QString name = m_files.at(m_index);
    const QString target = QDir(EnvStore::packDir(m_pack.id)).filePath(name);
    if (m_out) {
        m_out->close();
        delete m_out;
        m_out = nullptr;
    }
    m_out = new QFile(target + QStringLiteral(".part"));
    if (!m_out->open(QIODevice::WriteOnly | QIODevice::Truncate)) {
        m_running = false;
        emit failed(QStringLiteral("写不了文件：%1").arg(target));
        return;
    }
    m_bytes = 0;
    m_total = 0;

    QNetworkRequest request(QUrl(m_pack.urlOf(name)));
    request.setHeader(QNetworkRequest::UserAgentHeader,
                      QStringLiteral("GameSimulationEngine/1.2"));
    request.setAttribute(QNetworkRequest::RedirectPolicyAttribute,
                         QNetworkRequest::NoLessSafeRedirectPolicy);

    m_reply = m_network->get(request);
    connect(m_reply, &QNetworkReply::readyRead, this, &EnvDownloader::onReadyRead);
    connect(m_reply, &QNetworkReply::finished, this, &EnvDownloader::onReplyFinished);
    emit progress(m_index + 1, m_files.size(), 0, 0, 0);
}

void EnvDownloader::onReadyRead()
{
    if (!m_reply || !m_out) {
        return;
    }
    const QByteArray chunk = m_reply->readAll();
    m_out->write(chunk);
    m_bytes += chunk.size();
    if (m_total <= 0) {
        m_total = m_reply->header(QNetworkRequest::ContentLengthHeader).toLongLong();
    }
    const int percent = m_total > 0 ? static_cast<int>(m_bytes * 100 / m_total) : -1;
    emit progress(m_index + 1, m_files.size(), percent, m_bytes, m_total);
}

void EnvDownloader::onReplyFinished()
{
    if (!m_reply) {
        return;
    }
    QNetworkReply *reply = m_reply;
    m_reply = nullptr;

    const int status = reply->attribute(QNetworkRequest::HttpStatusCodeAttribute).toInt();
    const QByteArray rest = reply->readAll();
    if (m_out && !rest.isEmpty()) {
        m_out->write(rest);
        m_bytes += rest.size();
    }
    const QNetworkReply::NetworkError error = reply->error();
    const QString errorText = reply->errorString();
    reply->deleteLater();

    if (m_out) {
        m_out->close();
    }

    const QString name = m_files.value(m_index);
    const QString target = QDir(EnvStore::packDir(m_pack.id)).filePath(name);

    if (error != QNetworkReply::NoError || status != 200) {
        if (m_out) {
            QFile::remove(m_out->fileName());
            delete m_out;
            m_out = nullptr;
        }
        m_running = false;
        emit failed(QStringLiteral("下载 %1 失败：%2（HTTP %3）")
                        .arg(name, errorText)
                        .arg(status));
        return;
    }

    if (m_out) {
        const QString partPath = m_out->fileName();
        delete m_out;
        m_out = nullptr;
        QFile::remove(target);
        if (!QFile::rename(partPath, target)) {
            m_running = false;
            emit failed(QStringLiteral("写入文件失败：%1").arg(target));
            return;
        }
    }

    fetchNext();
}
