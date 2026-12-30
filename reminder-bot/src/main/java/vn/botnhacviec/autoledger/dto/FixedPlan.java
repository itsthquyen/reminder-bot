package vn.botnhacviec.autoledger.dto;

import java.time.LocalDate;

/**
 * Phần tự ghi của một hóa đơn hằng tháng. Kỳ nào cũng viết bằng ngày mùng 1 của tháng đó.
 *
 * @param from       kỳ đầu tiên tự ghi
 * @param told       kỳ gần nhất đã báo trước, null là chưa
 * @param done       kỳ gần nhất đã xong hoặc bỏ qua, null là chưa
 * @param once       kỳ có số tiền khác thường lệ, null là không
 * @param onceAmount số tiền của kỳ đó
 */
public record FixedPlan(LocalDate from, LocalDate told, LocalDate done, LocalDate once, Long onceAmount) {
}
