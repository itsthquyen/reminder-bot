package vn.botnhacviec.insight.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.expense.dto.ExpenseRow;
import vn.botnhacviec.insight.dto.Allowance;
import vn.botnhacviec.insight.dto.Period;
import vn.botnhacviec.insight.dto.UnusualSpending;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Các phép tính về tiền để trả lời và để tự báo. Không ghi dữ liệu. */
public interface SpendingInsightService {

    /** Tổng chi theo nhóm trong khoảng [from, until), bỏ các khoản có cụm từ trong excluded. */
    Map<String, Long> totalsByCategory(long userId, LocalDate from, LocalDate until, List<String> excluded);

    /** Tổng chi của một nhóm lớn hoặc nhóm nhỏ; category null là tổng chi. */
    long total(long userId, String category, LocalDate from, LocalDate until, List<String> excluded);

    /** Còn tiêu được bao nhiêu mỗi ngày. Rỗng nếu chưa đặt hạn mức. category null là hạn mức chung. */
    Optional<Allowance> allowance(long userId, String category, LocalDate from);

    /** Trung bình một tháng của các tháng trước có ghi chép, 0 nếu chưa có dữ liệu. */
    long usualMonth(long userId, LocalDate today);

    /** Nhóm chi cao bất thường so với cùng kỳ các tháng trước, trừ nhóm đã bảo thôi. */
    List<UnusualSpending> unusual(long userId, LocalDate today);

    /** Vài khoản lớn nhất của một nhóm trong tháng. */
    String largestOf(long userId, String category, LocalDate today);

    /** Tổng và các khoản mới nhất từ một ngày. category null hoặc “Tất cả” là mọi nhóm. */
    String entriesSince(long userId, String category, LocalDate from, LocalDate today);

    Optional<ExpenseRow> largestSince(long userId, String category, LocalDate from, LocalDate today);

    String describeLargest(long userId, String category, LocalDate from, LocalDate today);

    String largestDay(long userId, LocalDate today);
    String largestMonth(long userId, LocalDate today);

    String weeklyReport(long userId, LocalDate anyDay, boolean brief);

    /** Như compare với mọi nhóm, kèm bảng từng nhóm và nút mở trang Thu chi. */
    OutgoingMessage compareTable(long userId, Period period, List<String> excluded);

    /** category null là so tổng chi và nêu nhóm tăng, giảm nhiều nhất. */
    String compare(long userId, String category, Period period, List<String> excluded);
}
