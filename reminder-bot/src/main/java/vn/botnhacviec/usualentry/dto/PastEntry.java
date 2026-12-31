package vn.botnhacviec.usualentry.dto;

import java.time.LocalDate;

/** Một khoản chi đã có trong sổ, do người dùng tự ghi. */
public record PastEntry(long id, LocalDate day, String label, long amount) {
}
