package vn.botnhacviec.personalitem.dto;

import java.time.LocalDate;

/** Một hàng của bảng personal_item, tiêu đề và chi tiết đã giải mã. */
public record PersonalItemRow(long id, String kind, String title, String detail, LocalDate dueOn, Long parentId, Long blockedBy,
                              String stage, int priority, long amount, Integer cycleDay, long revision, Long reminderId, LocalDate createdOn) {
}
