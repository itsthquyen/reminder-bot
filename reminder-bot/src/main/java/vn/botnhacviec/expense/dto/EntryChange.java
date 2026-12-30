package vn.botnhacviec.expense.dto;

import java.time.LocalDate;

/** Nội dung mới của một khoản. day null là giữ ngày cũ, category null là để bot tự xếp nhóm. */
public record EntryChange(long amount, String label, LocalDate day, String category) {
}
