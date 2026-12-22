package vn.botnhacviec.daily.service;

import java.time.ZoneId;
import java.util.*;

/**
 * Thời tiết (Open-Meteo) và tiêu đề tin mới (RSS công khai của Dân trí). Không cần khóa API.
 * Chỉ gửi ra ngoài tọa độ hoặc tên nơi người dùng chọn. Nguồn lỗi thì bỏ qua phần đó.
 */
public interface DailyInfoService {

    record Place(String name, double lat, double lon) {}

    record Headline(String title, String link) {}

    /** Trả lời nếu tin nhắn hỏi thời tiết, tin tức hoặc đổi nơi xem. Empty = không phải việc của phần này. */
    Optional<String> reply(long userId, ZoneId zone, String text);

    /** Phần thêm vào bản tin sáng. Chuỗi rỗng nếu tắt hoặc nguồn lỗi. */
    String morning(long userId, ZoneId zone);
}
