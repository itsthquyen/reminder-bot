package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.service.UserService.UserContext;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Lớp hiểu câu đời thường, đứng trước các bộ xử lý. Việc chính là dịch câu sang lệnh mà bot đã hiểu, nên mọi quy tắc
 * kiểm tra quyền, xem trước và xác nhận phía sau vẫn giữ nguyên. Chỉ trả lời trực tiếp khi câu không ghi dữ liệu,
 * hoặc khi sửa đúng mục vừa tạo.
 */
public interface EverydayPhraseService {

    /** text khác null: dùng câu này thay câu gốc. reply khác null: trả lời luôn. Cả hai null: không có gì để làm. */
    record Step(String text, OutgoingMessage reply) {
        public static final Step NONE = new Step(null, null);
        public static Step say(String reply) { return new Step(null, OutgoingMessage.of(reply)); }
        public static Step as(String text) { return new Step(text, null); }
    }

    /** Mục vừa tạo hoặc vừa sửa trong chat này. last: R lịch, S thu chi, D nợ. */
    record Recent(Long reminder, Long entry, Long note, String last, long at) {}

    /** Chủ đề vừa hỏi: Q thu chi, A lịch, W thời tiết, T tin tức, B ngân sách, G bản tin. */
    record Topic(String kind, String detail) {}

    /** Một lựa chọn bot đưa ra khi chưa rõ ý: chữ trên nút và câu sẽ chạy khi chọn. */
    record Option(String label, String text) {}

    /** template: câu có chỗ trống {} để điền ngày giờ người dùng tự gõ. */
    record Options(String token, List<Option> items, String template) {}

    record Waiting(String content) {}

    /** Các khoản vừa lưu trong cùng một lần đồng ý. */
    record Batch(List<Long> ids) {}

    /** Giá vừa nghe nhưng chưa ghi, để hiểu câu "mình cũng mua cái áo đó rồi". */
    record Price(String label, String amount) {}

    record Prices(List<Price> items) {}

    /** Các lời nhắc vừa gửi trong ít phút gần đây. */
    record Fired(List<Long> ids, long at) {}

    /** Câu có ngày giờ nhưng không có từ "nhắc": bot đề nghị đặt lịch, chỉ đặt khi người dùng đồng ý. */
    record Proposed(String text, String task, String at) {}

    final class MoneyLike {
        private static final Pattern P = Pattern.compile("\\d ?(?:k|tr\\d*k?|trieu|nghin|ngan|d|dong|₫)(?![\\p{L}\\d])");
        public static boolean has(String f) { return P.matcher(f).find(); }
    }

    // ------------------------------------------------------------------ mục vừa làm
    void touchedReminder(long account, long id);

    /** Các lời nhắc vừa gửi mà người dùng chưa trả lời. */
    List<Long> fired(long account);

    void answered(long account, long id);

    void touchedNotes(long account, List<Long> ids);

    void topic(long account, String kind, String detail);

    Topic topic(long account);

    /** Đưa các lựa chọn: bấm nút, nhắn số thứ tự, hoặc nhắn tên lựa chọn đều được. */
    OutgoingMessage ask(long account, String question, String template, Option... options);

    /** Câu ứng với nút vừa bấm, null nếu nút đã cũ. */
    String option(long account, String data);

    /** Các khoản vừa lưu cùng lúc mà vẫn còn trong sổ. */
    List<ExpenseConversationService.EntryView> batch(long account, List<ExpenseConversationService.EntryView> latest);

    void touchedMoney(long account, String reply, String text, LocalDate today);

    void touchedBatch(long uid, long account, String reply);

    /** Chữ nhận từ giọng nói: bỏ tiếng ngập ngừng, lấy số nói lại sau cùng, rồi dịch sang câu bot quen đọc. Nhiều khoản tiền thì mỗi khoản một dòng. */
    String heardAs(String raw, LocalDate today);

    /** Có việc nhưng chưa có giờ: gợi ý vài giờ hay dùng. */
    OutgoingMessage askTime(UserContext ctx, String task);

    /** Không hiểu câu này: thay vì chỉ báo lỗi, hỏi người dùng muốn làm gì với nó. */
    OutgoingMessage unsure(long account, String text, boolean question, OutgoingMessage plain);

    /** Thêm nút chọn vào câu bot hỏi lại về tiền. */
    OutgoingMessage choices(long uid, long account, String text, OutgoingMessage reply);

    void touchedDaily(long account, String text, String reply);

    OutgoingMessage propose(UserContext ctx, String text, ParseResult parsed);

    OutgoingMessage propose(AppUser user, long account, String text, ParseResult parsed);

    void forget(long account);

    Recent recent(long account);

    // ------------------------------------------------------------------ bước sớm
    Step awaitAmount(long account, String question, long entry);

    Step early(UserContext ctx, String raw);

    /** quoted: người dùng trả lời đúng một tin cũ, nên không suy ra từ việc vừa làm. */
    Step early(UserContext ctx, String raw, boolean quoted);

    Step changed(AppUser user, long account, Reminder r, LocalDateTime at, Recurrence rule, boolean setRule, Integer before, String content);

    /** Một thứ trong tuần sang giờ riêng, các thứ còn lại giữ nguyên. */
    Step split(UserContext ctx, Reminder item, DayOfWeek day, LocalTime clock);

    /** Dời đúng lịch này theo cụm chỉ thời gian: chỉ nói giờ thì giữ ngày, chỉ nói ngày thì giữ giờ. */
    Step moveTo(AppUser user, long account, Reminder item, String words, LocalDateTime now);

    // ------------------------------------------------------------------ xem lịch, giờ trống
    Step showAgenda(AppUser user, long account, LocalDate from, LocalDate to, String part, LocalDate today);

    Step biggest(long uid, long account, String when, LocalDate today);

    // ------------------------------------------------------------------ bước cuối: khi không bộ nào hiểu
    Step late(UserContext ctx, String raw);
}
