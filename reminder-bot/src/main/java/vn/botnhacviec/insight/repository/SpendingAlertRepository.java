package vn.botnhacviec.insight.repository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

/** Bảng budget_alert_state và unusual_alert_log: đã báo gì, người dùng bảo thôi báo gì. */
public interface SpendingAlertRepository {

    boolean isBudgetMuted(long userId, LocalDate month, String category);

    void muteBudget(long userId, LocalDate month, String category);

    void unmuteBudgets(long userId, LocalDate month);

    int findShownPercent(long userId, LocalDate month, String category);

    void saveShownPercent(long userId, LocalDate month, String category, int percent, long shownAt);

    /** Hạn mức được báo gần nhất kể từ since. */
    Optional<String> findLastWarned(long userId, LocalDate month, long since);

    /** Nhóm không báo bất thường nữa trong tháng này. */
    Set<String> findMutedUnusual(long userId, LocalDate month);

    /** Nhóm đã báo bất thường trong tháng này, kể cả nhóm đã bảo thôi. */
    Set<String> findReportedUnusual(long userId, LocalDate month);

    void saveUnusual(long userId, LocalDate month, String category, boolean muted);
}
