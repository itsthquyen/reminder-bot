package vn.botnhacviec.linkdigest.service.impl;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.botnhacviec.linkdigest.constants.LinkProblem;
import vn.botnhacviec.linkdigest.utils.PageReader;
import vn.botnhacviec.linkdigest.utils.PageSummarizer;
import vn.botnhacviec.linkdigest.utils.PublicAddress;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Link không được dẫn bot vào mạng nội bộ, kể cả khi trang chuyển hướng. */
class PageFetcherTest {

    private HttpServer server;
    private String base;
    /** Chỉ cho mở máy chủ giả trên máy này, mọi địa chỉ khác vẫn theo luật thật. */
    private final PageFetcherImpl local = new PageFetcherImpl(a -> a.isLoopbackAddress() || PublicAddress.isPublic(a), u -> true);

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        base = "http://127.0.0.1:" + server.getAddress().getPort();
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private void page(String path, int code, String type, String body, String location) {
        server.createContext(path, x -> {
            byte[] data = body.getBytes(StandardCharsets.UTF_8);
            if (type != null) x.getResponseHeaders().add("Content-Type", type);
            if (location != null) x.getResponseHeaders().add("Location", location);
            x.sendResponseHeaders(code, data.length == 0 ? -1 : data.length);
            if (data.length > 0) x.getResponseBody().write(data);
            x.close();
        });
    }

    @Test
    void internalAddressesAreNotPublic() throws UnknownHostException {
        for (String ip : List.of("127.0.0.1", "10.0.0.5", "172.16.0.1", "172.31.255.1", "192.168.1.1", "169.254.169.254", "0.0.0.0", "100.64.0.1", "192.0.2.1", "198.18.0.1", "224.0.0.1", "255.255.255.255",
                "::1", "fe80::1", "fc00::1", "fd12:3456::1", "::ffff:10.0.0.1", "64:ff9b::a00:1", "2002:a00:1::1", "2001:db8::1", "::"))
            assertThat(PublicAddress.isPublic(InetAddress.getByName(ip))).as(ip).isFalse();
        for (String ip : List.of("1.1.1.1", "8.8.8.8", "172.32.0.1", "100.128.0.1", "2606:4700:4700::1111")) assertThat(PublicAddress.isPublic(InetAddress.getByName(ip))).as(ip).isTrue();
    }

    @Test
    void strictFetcherRefusesTheLocalMachine() {
        page("/", 200, "text/html", "<p>bí mật của máy chủ, không được lộ ra ngoài</p>", null);
        int port = server.getAddress().getPort();
        var strict = new PageFetcherImpl(PublicAddress::isPublic, u -> true);
        for (String url : List.of("http://127.0.0.1:" + port + "/", "http://localhost:" + port + "/", "http://[::1]:" + port + "/", "http://2130706433:" + port + "/", "http://0x7f.0.0.1:" + port + "/", "http://127.1:" + port + "/")) {
            var result = strict.read(url);
            assertThat(result.ok()).as(url).isFalse();
        }
        assertThat(new PageFetcherImpl().read("http://example.com:8080/").problem()).as("cổng lạ").isEqualTo(LinkProblem.PRIVATE_ADDRESS);
        for (String url : List.of("file:///etc/passwd", "ftp://example.com/a", "gopher://example.com", "http://admin:pass@example.com/", "không phải link")) assertThat(strict.read(url).problem()).as(url).isEqualTo(LinkProblem.NOT_WEB);
        assertThat(strict.read("https://www.facebook.com/x").problem()).isEqualTo(LinkProblem.NEEDS_LOGIN);
    }

    @Test
    void redirectsAreCheckedAgain() {
        page("/meta", 302, null, "", "http://169.254.169.254/latest/meta-data/");
        page("/inside", 302, null, "", "http://192.168.0.1/");
        page("/file", 302, null, "", "file:///etc/passwd");
        page("/loop", 302, null, "", "/loop");
        page("/ok", 302, null, "", "/bai");
        page("/bai", 200, "text/html; charset=utf-8", "<title>Bài viết</title><p>Một đoạn văn đủ dài để được giữ lại.</p>", null);
        assertThat(local.read(base + "/meta").problem()).isEqualTo(LinkProblem.PRIVATE_ADDRESS);
        assertThat(local.read(base + "/inside").problem()).isEqualTo(LinkProblem.PRIVATE_ADDRESS);
        assertThat(local.read(base + "/file").problem()).isEqualTo(LinkProblem.NOT_WEB);
        assertThat(local.read(base + "/loop").problem()).isEqualTo(LinkProblem.TOO_MANY_REDIRECTS);
        assertThat(local.read(base + "/ok").page().title()).isEqualTo("Bài viết");
    }

    @Test
    void onlyReadablePagesPass() {
        page("/anh", 200, "image/png", "x", null);
        page("/khoa", 403, "text/html", "x", null);
        page("/hong", 500, "text/html", "x", null);
        page("/rong", 200, "text/html", "<div id=app></div><script>chay()</script>", null);
        page("/lon", 200, "text/html", "<title>Trang lớn</title><p>Đoạn đầu tiên của trang rất lớn này.</p>" + "<div>x</div>".repeat(400_000), null);
        assertThat(local.read(base + "/anh").problem()).isEqualTo(LinkProblem.NOT_TEXT);
        assertThat(local.read(base + "/khoa").problem()).isEqualTo(LinkProblem.NEEDS_LOGIN);
        assertThat(local.read(base + "/hong").problem()).isEqualTo(LinkProblem.UNREACHABLE);
        assertThat(local.read(base + "/rong").problem()).isEqualTo(LinkProblem.EMPTY);
        assertThat(local.read(base + "/lon").page().title()).as("quá 2 MB thì đọc phần đầu").isEqualTo("Trang lớn");
        server.stop(0);
        assertThat(local.read(base + "/anh").problem()).isEqualTo(LinkProblem.UNREACHABLE);
    }

    @Test
    void summaryOnlyQuotesThePage() {
        var page = PageReader.html("https://example.com", "<title>Giá cà phê tăng &amp; giảm</title><script>var a='<p>đoạn giả trong mã lệnh</p>'</script><nav><p>Danh mục các bài viết khác nhau</p></nav>"
                + "<p>Giá cà phê hôm nay tăng mạnh tại Đắk Lắk. Nông dân chờ giá cà phê lên nữa mới bán.</p><p>Thời tiết khô kéo dài làm sản lượng giảm. Một câu chuyện khác không liên quan nhiều lắm.</p>");
        assertThat(page.title()).isEqualTo("Giá cà phê tăng & giảm");
        assertThat(page.paragraphs()).hasSize(2).noneMatch(p -> p.contains("mã lệnh") || p.contains("Danh mục"));
        String all = String.join(" ", page.paragraphs());
        assertThat(PageSummarizer.points(page, 2)).hasSize(2).allMatch(all::contains).anyMatch(s -> s.contains("cà phê"));
        assertThat(PageSummarizer.about(page, "thoi tiet", 3)).singleElement().asString().contains("Thời tiết khô");
    }
}
