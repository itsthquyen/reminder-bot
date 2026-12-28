package vn.botnhacviec.conversation.dto;

import vn.botnhacviec.reminder.domain.Reminder;
import java.util.List;

/** Lịch mà câu chỉ tới: "cái đầu", "cái lúc 9h". item null khi câu không chỉ lịch nào. */
// ------------------------------------------------------------------ lịch nhắc

/** Lịch mà câu nói tới, cùng phần câu còn lại sau khi bỏ chỗ gọi tên lịch. */
public record PointedReminder(Reminder item, String rest, List<Reminder> several) {}
