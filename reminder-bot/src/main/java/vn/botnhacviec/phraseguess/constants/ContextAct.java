package vn.botnhacviec.phraseguess.constants;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Việc mà câu nói tiếp muốn làm, và câu gọn tương ứng. Phần lõi của bot tự nhớ đang nói về mục nào,
 * nên câu gọn chỉ cần nêu việc. {REF} có mặt khi người dùng chỉ mục nói trước, không phải mục mới nhất; {WHAT} là tên mục; {TOPIC} là chủ đề đang nói.
 * Khóa khớp với nhãn trong scripts/context-talk/situations.
 */
public enum ContextAct {

    REMIND_MOVE("remind.move", false, "cái đầu{REF} dời sang {WHEN}", "dời {WHAT} sang {WHEN}", "dời sang {WHEN}"),
    REMIND_CANCEL("remind.cancel", true, "xóa cái đầu{REF}", "hủy lịch {WHAT}", "hủy lịch vừa rồi"),
    REMIND_BEFORE("remind.before", false, "nhắc trước {AMOUNT}"),
    REMIND_EARLIER("remind.earlier", false, "sớm hơn {AMOUNT}"),
    REMIND_LATER("remind.later", false, "lùi {AMOUNT}"),
    REMIND_RENAME("remind.rename", false, "đổi tên thành {WHAT}"),
    REMIND_DETAIL("remind.detail", false, "thêm ghi chú {WHAT}"),
    REMIND_WEEKLY("remind.weekly", false, "lặp lại mỗi tuần"),
    REMIND_DAILY("remind.daily", false, "lặp lại mỗi ngày"),
    REMIND_DONE("remind.done", false, "xong rồi"),
    REMIND_SNOOZE("remind.snooze", false, "nhắc lại sau {AMOUNT}"),
    REMIND_NAG("remind.nag", false, "nhắc dai cái này"),
    AGENDA_ASK("agenda.ask", true, "{WHAT} mấy giờ", "mấy giờ ấy nhỉ"),
    AGENDA_DAY("agenda.day", true, "{WHEN} có lịch gì"),
    AGENDA_RANGE("agenda.range", true, "xem lịch"),
    EXPENSE_EDIT("expense.edit", true, "khoản đầu{REF} sửa thành {MONEY}", "sửa khoản {WHAT} thành {MONEY}", "sửa khoản vừa rồi thành {MONEY}"),
    EXPENSE_MORE("expense.more", true, "thêm {MONEY} nữa"),
    EXPENSE_LESS("expense.less", true, "bớt {MONEY}"),
    EXPENSE_RENAME("expense.rename", false, "đổi tên thành {WHAT}"),
    EXPENSE_AGAIN("expense.again", false, "lần nữa"),
    EXPENSE_DELETE("expense.delete", true, "xóa khoản đầu{REF}", "xóa khoản {WHAT}", "xóa khoản vừa rồi"),
    EXPENSE_DATE("expense.date", false, "khoản vừa rồi là {WHEN}"),
    EXPENSE_CATEGORY("expense.category", true, "tính vào {WHAT}"),
    REPORT_TOTAL("report.total", true, "{WHEN} chi bao nhiêu", "hôm nay chi bao nhiêu"),
    REPORT_CATEGORY("report.category", true, "tháng này tiền {WHAT} hết bao nhiêu"),
    REPORT_DAY("report.day", true, "chi tiết thu chi tháng này"),
    REPORT_COMPARE("report.compare", true, "so với tháng trước"),
    BUDGET_SET("budget.set", true, "đặt hạn mức {TOPIC} {MONEY}", "đặt hạn mức {MONEY}"),
    BUDGET_QUERY("budget.query", true, "ngân sách {TOPIC} còn bao nhiêu", "ngân sách tháng này"),
    DEBT_EDIT("debt.edit", true, "khoản nợ sửa lại {MONEY}"),
    DEBT_REPAID("debt.repaid", true, "{WHO} trả hết rồi", "khoản nợ trả rồi"),
    DEBT_PART("debt.part", false, "khoản nợ trả {MONEY} rồi"),
    DEBT_MORE("debt.more", true, "khoản nợ vay thêm {MONEY}"),
    DEBT_REPAY("debt.repay", true, "đã trả hết nợ {WHO}", "khoản nợ trả rồi"),
    DEBT_QUERY("debt.query", true, "công nợ"),
    WEATHER_ASK("weather.ask", true, "còn ở {WHERE}", "thời tiết {WHEN}"),
    LIST_ADD("list.add", false, "thêm {WHAT}"),
    LIST_CHECK("list.check", false, "mua {WHAT} rồi"),
    LIST_REMOVE("list.remove", false, "bỏ {WHAT} khỏi danh sách đi chợ"),
    LIST_SHOW("list.show", true, "xem danh sách đi chợ"),
    PLACE_QUERY("place.query", true, "xem ghi chú vừa rồi"),
    PLACE_BEFORE("place.before", true, "trước để đâu"),
    PLACE_MOVE("place.move", false, "giờ để ở {WHERE}"),
    NOTE_ASK("note.ask", true, "xem ghi chú vừa rồi"),
    NOTE_DELETE("note.delete", true, "xóa ghi chú vừa rồi"),
    MED_STOP("med.stop", true, "ngừng thuốc này"),
    MED_QUERY("med.query", true, "xem danh sách thuốc"),
    MED_TAKEN("med.taken", false, "uống thuốc rồi"),
    FOCUS_STOP("focus.stop", false, "dừng"),
    FOCUS_MORE("focus.more", false, "thêm {AMOUNT}"),
    PRICE_GOLD("price.gold", true, "còn vàng"),
    PRICE_DOLLAR("price.dollar", true, "còn đô la"),
    METRIC_TREND("metric.trend", true, "tháng này thế nào"),
    DRAFT_SHORTER("draft.shorter", true, "ngắn hơn"),
    DRAFT_POLITE("draft.polite", true, "lịch sự hơn"),
    DRAFT_SOFTER("draft.softer", true, "nhẹ nhàng thôi"),
    JOURNAL_READ("journal.read", true, "đọc lại nhật ký"),
    RAIN_OFF("rain.off", false, "bỏ đi"),
    RENT_PAID("rent.paid", false, "mình đóng cho chủ rồi"),
    QR_EDIT("qr.edit", true, "đổi thành {MONEY}"),
    FOCUS_LEFT("focus.left", true, "còn bao lâu"),
    STOP("bot.stop", true, "thôi");

    /** Câu không nhờ làm gì: than thở, cảm ơn, ước ao. */
    public static final String NOTHING = "none";

    private static final Map<String, ContextAct> BY_KEY = Arrays.stream(values()).collect(Collectors.toMap(ContextAct::key, Function.identity()));

    private final String key;
    /** Chỉ xem, hoặc phần lõi luôn hỏi xác nhận trước khi đổi dữ liệu: đoán nhầm cũng không hại gì. */
    private final boolean gentle;
    private final String[] commands;

    ContextAct(String key, boolean gentle, String... commands) {
        this.key = key;
        this.gentle = gentle;
        this.commands = commands;
    }

    public static Optional<ContextAct> of(String key) {
        return Optional.ofNullable(BY_KEY.get(key));
    }

    public String key() {
        return key;
    }

    public boolean gentle() {
        return gentle;
    }

    /** Các câu gọn, câu đầu tiên đủ chi tiết thì được dùng. */
    public String[] commands() {
        return commands;
    }
}
