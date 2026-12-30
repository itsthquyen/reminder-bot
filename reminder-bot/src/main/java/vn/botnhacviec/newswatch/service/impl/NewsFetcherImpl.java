package vn.botnhacviec.newswatch.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import vn.botnhacviec.newswatch.constants.NewsWatchConstants;
import vn.botnhacviec.newswatch.dto.FetchedPage;
import vn.botnhacviec.newswatch.service.NewsFetcher;
import vn.botnhacviec.common.constants.HttpCodes;

import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.zip.GZIPInputStream;

@Service
public class NewsFetcherImpl implements NewsFetcher {

    private static final Logger log = LoggerFactory.getLogger(NewsFetcherImpl.class);

    /** Theo chuyển hướng nhưng không bao giờ từ https xuống http. */
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(NewsWatchConstants.TIMEOUT).followRedirects(HttpClient.Redirect.NORMAL).build();

    @Override
    public FetchedPage fetch(String url, String etag, String lastModified) {
        try {
            var request = HttpRequest.newBuilder(URI.create(url)).timeout(NewsWatchConstants.TIMEOUT).header("User-Agent", NewsWatchConstants.AGENT)
                    .header("Accept-Encoding", "gzip");
            if (etag != null) request.header("If-None-Match", etag);
            if (lastModified != null) request.header("If-Modified-Since", lastModified);
            var response = http.send(request.build(), HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream in = response.body()) {
                if (response.statusCode() == HttpCodes.NOT_MODIFIED) return new FetchedPage(true, true, new byte[0], etag, lastModified);
                if (response.statusCode() != HttpCodes.OK) {
                    log.debug("Nguồn tin {} trả về {}", url, response.statusCode());
                    return FetchedPage.FAILED;
                }
                byte[] body = unpacked(in).readNBytes(NewsWatchConstants.MAX_BYTES + 1);
                if (body.length > NewsWatchConstants.MAX_BYTES) return FetchedPage.FAILED;
                return new FetchedPage(true, false, body, response.headers().firstValue("etag").orElse(null),
                        response.headers().firstValue("last-modified").orElse(null));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return FetchedPage.FAILED;
        } catch (IOException | IllegalArgumentException e) {
            log.debug("Không tải được nguồn tin {}: {}", url, e.getClass().getSimpleName());
            return FetchedPage.FAILED;
        }
    }

    /** Nhìn hai byte đầu thay vì tin tiêu đề: có máy chủ nén mà không báo. Giới hạn dung lượng tính trên bản đã giải nén. */
    private static InputStream unpacked(InputStream in) throws IOException {
        var peek = new PushbackInputStream(in, 2);
        byte[] head = peek.readNBytes(2);
        peek.unread(head);
        boolean gzip = head.length == 2 && (head[0] & 0xff) == 0x1f && (head[1] & 0xff) == 0x8b;
        return gzip ? new GZIPInputStream(peek) : peek;
    }
}
