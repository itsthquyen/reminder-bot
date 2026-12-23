package vn.botnhacviec.marketprice.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Một chỉ số chứng khoán ở phiên gần nhất.
 *
 * @param traded giá trị giao dịch, tính bằng đồng
 * @param up     số mã tăng
 * @param down   số mã giảm
 */
public record StockIndex(String label, LocalDate day, BigDecimal close, BigDecimal change, BigDecimal percent, BigDecimal traded, int up, int down) {
}
