package vn.botnhacviec.planner.domain;

import java.time.LocalDate;

/**
 * Một khoản chi trong sổ.
 *
 * @param refunded số tiền đã được hoàn
 * @param linked   khoản thuộc chuyến đi, khoản định kỳ hoặc đã tách, nên không ghép được
 */
public record LedgerEntry(long id, LocalDate day, long amount, String title, long refunded, Long wallet, String source, boolean linked) {
}
