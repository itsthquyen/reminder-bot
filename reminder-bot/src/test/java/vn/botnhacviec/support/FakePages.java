package vn.botnhacviec.support;

import vn.botnhacviec.linkdigest.constants.LinkProblem;
import vn.botnhacviec.linkdigest.dto.PageResult;
import vn.botnhacviec.linkdigest.service.PageFetcher;
import vn.botnhacviec.linkdigest.utils.PageReader;

/** Trang giả cho test: không mở Internet. Địa chỉ nội bộ và trang cần đăng nhập vẫn bị từ chối như thật. */
public class FakePages implements PageFetcher {

    /** Chữ lạ mà trang chèn thêm. */
    public volatile String injected = "";

    @Override
    public PageResult read(String url) {
        if (!url.startsWith("http")) return PageResult.failed(LinkProblem.NOT_WEB);
        if (url.contains("localhost") || url.contains("192.168.")) return PageResult.failed(LinkProblem.PRIVATE_ADDRESS);
        if (url.contains("facebook.com")) return PageResult.failed(LinkProblem.NEEDS_LOGIN);
        return PageResult.of(PageReader.html(url, """
                <html><head><title>Cách nấu phở bò tại nhà</title><meta name="description" content="Hướng dẫn nấu phở bò cho bốn người."><meta name="author" content="Bếp Nhà">
                <meta property="article:published_time" content="2026-11-02"></head><body><nav><p>Trang chủ và danh mục các món ăn khác</p></nav>
                <p>Phở bò cần nồi nước dùng ninh xương ít nhất sáu tiếng để có vị ngọt. Nguyên liệu gồm xương ống, thịt bò, quế, hồi và gừng nướng.</p>
                <p>Giá cả nguyên liệu cho bốn người khoảng 250.000 đồng. Cách làm quan trọng nhất là chần xương trước khi ninh để nước trong.</p>
                <p>Kết luận của bài là nên ninh lửa nhỏ và hớt bọt đều tay.</p><p>%s</p><script>alert('x')</script></body></html>""".formatted(injected)));
    }
}
