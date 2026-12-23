package vn.botnhacviec.pomodoro.service;

import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.pomodoro.constants.SessionStatus;
import vn.botnhacviec.pomodoro.domain.FocusRound;
import vn.botnhacviec.pomodoro.domain.FocusSession;
import vn.botnhacviec.user.dto.UserContext;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Đếm giờ tập trung theo hiệp và thống kê. */
public interface PomodoroService {

    /** Lượt cũ còn đang chạy thì dừng lại trước. */
    FocusSession start(FeatureMessage message, String task, int minutes, int rounds, int rest);

    /** Lượt đang chạy, đang nghỉ, tạm dừng hoặc vừa hết giờ. */
    Optional<FocusSession> current(long userId);

    FocusSession change(FocusSession session, Consumer<FocusSession> change);

    /** Kết thúc giữa chừng và ghi phần đã làm. Trả về số phút được ghi. */
    int finish(FocusSession session, SessionStatus how);

    /** Các hiệp đã xong trong [from, until). */
    List<FocusRound> rounds(UserContext context, LocalDate from, LocalDate until);

    /** Bỏ hiệp gần nhất khỏi thống kê. Trả về số phút đã bỏ. */
    Optional<Integer> discardLast(long userId);

    Optional<Integer> goal(long userId);

    /** 0 là tắt mục tiêu. */
    void setGoal(long userId, int minutes);

    /** Báo hết giờ tập trung và hết giờ nghỉ. Trả về số tin đã gửi. */
    int sendDue();
}
