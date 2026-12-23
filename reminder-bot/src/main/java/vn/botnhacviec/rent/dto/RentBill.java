package vn.botnhacviec.rent.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Tiền một tháng của phòng.
 *
 * @param missing lời nhắc về số còn thiếu, rỗng nếu đã đủ
 * @param electricUsed null khi chưa biết đã dùng bao nhiêu số
 */
public record RentBill(LocalDate month, List<Line> lines, String missing, Integer electricUsed) {

    public record Line(String label, long amount) {
    }

    public long total() {
        return lines.stream().mapToLong(Line::amount).sum();
    }
}
