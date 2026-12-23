package vn.botnhacviec.journal.service;

import vn.botnhacviec.journal.domain.JournalEntry;
import vn.botnhacviec.journal.domain.JournalSetting;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Nhật ký theo ngày và câu hỏi mỗi tối. */
public interface JournalService {

    /** Viết vào trang của ngày; đã có thì nối thêm. */
    JournalEntry write(long userId, LocalDate day, String text);

    /** Chỉ ghi tâm trạng, giữ nguyên phần đã viết. */
    JournalEntry mood(long userId, LocalDate day, int score);

    Optional<JournalEntry> on(long userId, LocalDate day);

    /** Mới nhất trước. */
    List<JournalEntry> all(long userId);

    void change(JournalEntry entry, Consumer<JournalEntry> change);

    /** Chuyển sang ngày khác; ngày đó đã có trang thì gộp lại. */
    void move(long userId, JournalEntry entry, LocalDate day);

    void remove(JournalEntry entry);

    void clear(long userId);

    JournalSetting setting(long userId);

    JournalSetting changeSetting(long userId, Consumer<JournalSetting> change);

    /** Câu hỏi kế tiếp, xoay vòng. */
    String nextPrompt(long userId);

    /** Gửi câu hỏi tối. Trả về số tin đã gửi. */
    int askDue();
}
