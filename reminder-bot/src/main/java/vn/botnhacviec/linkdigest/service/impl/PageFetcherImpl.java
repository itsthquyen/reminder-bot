package vn.botnhacviec.linkdigest.service.impl;

import okhttp3.CookieJar;
import okhttp3.Dns;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import vn.botnhacviec.common.constants.HttpCodes;
import vn.botnhacviec.linkdigest.constants.LinkConstants;
import vn.botnhacviec.linkdigest.constants.LinkPatterns;
import vn.botnhacviec.linkdigest.constants.LinkProblem;
import vn.botnhacviec.linkdigest.constants.LinkWords;
import vn.botnhacviec.linkdigest.dto.PageResult;
import vn.botnhacviec.linkdigest.service.PageFetcher;
import vn.botnhacviec.linkdigest.utils.PageReader;
import vn.botnhacviec.linkdigest.utils.PublicAddress;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.UnknownHostException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Chỉ mở địa chỉ ngoài Internet. Tên miền được phân giải một lần rồi kết nối đúng địa chỉ đã kiểm,
 * nên trang không đổi được sang địa chỉ nội bộ giữa chừng; mỗi lần chuyển hướng lại kiểm từ đầu.
 */
@Service
public class PageFetcherImpl implements PageFetcher {

    private static final Logger log = LoggerFactory.getLogger(PageFetcherImpl.class);
    private static final Set<String> SCHEMES = Set.of("http", "https");

    /** Địa chỉ không được phép mở. */
    private static class PrivateAddressException extends UnknownHostException {
        PrivateAddressException(String host) {
            super(host);
        }
    }

    private final OkHttpClient client;
    private final Predicate<HttpUrl> portAllowed;
    private final Predicate<InetAddress> allowed;

    @Autowired
    public PageFetcherImpl() {
        this(PublicAddress::isPublic, url -> url.port() == HttpUrl.defaultPort(url.scheme()));
    }

    /** Test dùng để mở máy chủ giả trên chính máy này. */
    public PageFetcherImpl(Predicate<InetAddress> allowed, Predicate<HttpUrl> portAllowed) {
        this.portAllowed = portAllowed;
        this.allowed = allowed;
        Dns checked = host -> {
            List<InetAddress> found = Dns.SYSTEM.lookup(host);
            if (!found.stream().allMatch(allowed)) throw new PrivateAddressException(host);
            return found;
        };
        this.client = new OkHttpClient.Builder().dns(checked).proxy(Proxy.NO_PROXY).cookieJar(CookieJar.NO_COOKIES).followRedirects(false)
                .followSslRedirects(false).callTimeout(LinkConstants.TIMEOUT)
                .addNetworkInterceptor(chain -> {
                    // Kiểm thêm một lần nữa đúng địa chỉ đã nối
                    var remote = (InetSocketAddress) chain.connection().route().socketAddress();
                    if (!allowed.test(remote.getAddress())) throw new PrivateAddressException(remote.getHostString());
                    return chain.proceed(chain.request());
                }).build();
    }

    @Override
    public PageResult read(String url) {
        HttpUrl next = HttpUrl.parse(url);
        if (next == null) return PageResult.failed(LinkProblem.NOT_WEB);
        try {
            for (int hop = 0; hop <= LinkConstants.MAX_REDIRECTS; hop++) {
                if (next == null || !SCHEMES.contains(next.scheme()) || !next.username().isEmpty()) return PageResult.failed(LinkProblem.NOT_WEB);
                if (!portAllowed.test(next)) return PageResult.failed(LinkProblem.PRIVATE_ADDRESS);
                // Địa chỉ viết thẳng bằng số không qua bước phân giải tên, nên kiểm trước khi nối
                if (LinkPatterns.NUMERIC_HOST.matcher(next.host()).matches()
                        && !allowed.test(InetAddress.getByName(next.host()))) return PageResult.failed(LinkProblem.PRIVATE_ADDRESS);
                if (needsLogin(next)) return PageResult.failed(LinkProblem.NEEDS_LOGIN);
                var request = new Request.Builder().url(next).header("User-Agent", LinkConstants.AGENT).header("Accept", LinkConstants.ACCEPT).build();
                try (Response response = client.newCall(request).execute()) {
                    if (!response.isRedirect()) return content(next, response);
                    String to = response.header("Location");
                    next = to == null ? null : next.resolve(to);
                }
            }
            return PageResult.failed(LinkProblem.TOO_MANY_REDIRECTS);
        } catch (PrivateAddressException e) {
            return PageResult.failed(LinkProblem.PRIVATE_ADDRESS);
        } catch (IOException e) {
            log.debug("Không đọc được trang: {}", e.toString());
            return PageResult.failed(LinkProblem.UNREACHABLE);
        }
    }

    private static boolean needsLogin(HttpUrl url) {
        String host = url.host().startsWith("www.") ? url.host().substring(4) : url.host();
        return LinkConstants.LOGIN_SITES.contains(host) || host.startsWith("m.") && LinkConstants.LOGIN_SITES.contains(host.substring(2));
    }

    private static PageResult content(HttpUrl url, Response response) throws IOException {
        if (response.code() == HttpCodes.UNAUTHORIZED || response.code() == HttpCodes.FORBIDDEN) return PageResult.failed(LinkProblem.NEEDS_LOGIN);
        if (!response.isSuccessful() || response.body() == null) return PageResult.failed(LinkProblem.UNREACHABLE);
        var type = response.body().contentType();
        boolean html = type != null && type.subtype().contains(LinkWords.HTML);
        if (type == null || !type.type().equals(LinkWords.TEXT) && !html) return PageResult.failed(LinkProblem.NOT_TEXT);
        var source = response.body().source();
        // Trang dài quá thì chỉ đọc phần đầu
        source.request(LinkConstants.MAX_BYTES);
        byte[] data = source.getBuffer().readByteArray(Math.min(source.getBuffer().size(), LinkConstants.MAX_BYTES));
        Charset charset = type.charset(StandardCharsets.UTF_8);
        String text = new String(data, charset);
        var page = html ? PageReader.html(url.toString(), text) : PageReader.plain(url.toString(), url.host(), text);
        return page.paragraphs().isEmpty() && page.description().isEmpty() ? PageResult.failed(LinkProblem.EMPTY) : PageResult.of(page);
    }
}
