package vn.botnhacviec.linkdigest.dto;

import java.util.List;

/**
 * Chữ đọc được từ một trang. Đây chỉ là dữ liệu để hiển thị, không bao giờ được chuyển cho phần đọc lệnh.
 *
 * @param url       địa chỉ cuối cùng sau khi chuyển hướng
 * @param published ngày đăng như trang ghi, rỗng nếu không có
 */
public record PageContent(String url, String title, String description, String author, String published, List<String> paragraphs) {
}
