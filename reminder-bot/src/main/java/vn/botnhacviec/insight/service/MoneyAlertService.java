package vn.botnhacviec.insight.service;

import vn.botnhacviec.insight.domain.MoneyAlertSetting;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

/** Lựa chọn báo tiền của người dùng và việc tự báo theo giờ. */
public interface MoneyAlertService {

    /** Lựa chọn hiện tại, hoặc mặc định nếu chưa chỉnh gì. */
    MoneyAlertSetting setting(long userId);

    MoneyAlertSetting change(long userId, Consumer<MoneyAlertSetting> change);

    /** category null là mọi hạn mức đang có trong tháng. */
    void muteBudget(long userId, LocalDate today, String category);

    void unmuteBudgets(long userId, LocalDate today);

    /** Tháng này không báo chi bất thường của nhóm này nữa. */
    void muteUnusual(long userId, LocalDate today, String category);

    /** Không tính một khoản vào hạn mức, hoặc tính lại. */
    void excludeFromBudget(long userId, long entryId, boolean excluded);

    /** Những người muốn nhận tổng kết tháng. */
    List<Long> monthlyReaders();

    /** Giành quyền gửi tổng kết tháng trong ngày này. False nếu đã gửi. */
    boolean claimMonthly(long userId, LocalDate day);

    /** Gửi các tổng kết tuần đã tới giờ. Trả về số người nhận. */
    int sendWeekly();

    /** Báo ngay chi bất thường cho người đã chọn báo ngay. Trả về số tin. */
    int sendUnusual();
}
