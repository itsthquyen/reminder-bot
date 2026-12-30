package vn.botnhacviec.insight.repository;

import vn.botnhacviec.insight.dto.MoneyHabit;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/** Bảng money_habit và số ngày có ghi sổ. */
public interface MoneyHabitRepository {

    Optional<MoneyHabit> find(long userId);

    List<MoneyHabit> findOn();

    void save(long userId, boolean on, LocalTime at);

    void saveInvited(long userId, LocalTime at, LocalDate day);

    /** Giành quyền xét ngày này. False nếu tiến trình khác đã làm. */
    boolean claim(long userId, LocalDate day);

    void saveIgnored(long userId, int ignored, boolean on);

    /** Số ngày khác nhau có khoản thu chi, tính từ một ngày. */
    int countDays(long userId, LocalDate from);
}
