package vn.botnhacviec.usualentry.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Các khoản chi của một ngày trước, xem hôm nay còn khoản nào chưa ghi.
 *
 * @param count    ngày đó ghi mấy khoản
 * @param left     khoản hôm nay chưa ghi, bấm là ghi được
 * @param unspoken tên các khoản không viết lại thành câu ngắn được, người dùng phải gõ
 */
public record DayEntries(LocalDate day, int count, List<QuickEntry> left, List<String> unspoken) {
}
