package vn.botnhacviec.phraseguess.constants;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Mọi ý mà bộ đoán phân biệt được. Danh sách này khớp với scripts/phrase-corpus/intents.txt.
 * Trong câu lệnh chuẩn, {WHAT} là chi tiết bắt buộc, {WHEN:hôm nay} là chi tiết có sẵn giá trị khi thiếu.
 */
public enum PhraseIntent {

    REMIND_ADD("remind.add", Kind.WRITE, "đặt lời nhắc", "nhắc mình {WHEN:} {WHAT}", "nhắc mình 9h sáng mai họp"),
    REMIND_REPEAT("remind.repeat", Kind.WRITE, "đặt lời nhắc lặp lại", "nhắc mình {WHEN} {WHAT}", "nhắc mình 7h mỗi ngày uống nước"),
    REMIND_BEFORE("remind.before", Kind.WRITE, "nhắc trước giờ", "nhắc mình {WHEN} {WHAT}, nhắc trước {AMOUNT}", "nhắc mình 9h mai họp, nhắc trước 30 phút"),
    REMIND_NAG("remind.nag", Kind.WRITE, "nhắc tới khi xong", "nhắc dai mình {WHAT} lúc {WHEN}", "nhắc dai mình nộp báo cáo lúc 17h"),
    AGENDA_DAY("agenda.day", Kind.READ, "xem lịch một ngày", "{WHEN:hôm nay} có lịch gì", "mai có lịch gì"),
    AGENDA_RANGE("agenda.range", Kind.READ, "xem lịch cả tuần", "xem lịch", "xem lịch"),
    AGENDA_FREE("agenda.free", Kind.READ, "tìm giờ rảnh", "tìm giờ trống {WHEN:hôm nay}", "tìm giờ trống mai"),
    REMIND_MOVE("remind.move", Kind.WRITE, "dời giờ một lịch", "dời lịch {WHAT} sang {WHEN}", "dời lịch họp sang 10h sáng mai"),
    REMIND_CANCEL("remind.cancel", Kind.WRITE, "hủy một lịch", "hủy lịch {WHAT}", "hủy lịch họp"),
    REMIND_CLEAR("remind.clear", Kind.WRITE, "hủy nhiều lịch", "hủy hết lịch {WHEN}", "hủy hết lịch mai"),
    REMIND_DONE("remind.done", Kind.WRITE, "báo đã xong việc", "xong rồi", "xong rồi"),
    REMIND_SNOOZE("remind.snooze", Kind.WRITE, "nhắc lại sau", "nhắc lại sau {AMOUNT:10 phút}", "nhắc lại sau 10 phút"),
    CLOCK_NOW("clock.now", Kind.READ, "hỏi giờ, ngày", "bây giờ là mấy giờ", "bây giờ là mấy giờ"),
    CLOCK_COUNT("clock.count", Kind.READ, "đếm ngày tới một dịp", "còn bao nhiêu ngày nữa tới {WHAT}", "còn bao nhiêu ngày nữa tới Tết"),
    EXPENSE_ADD("expense.add", Kind.WRITE, "ghi khoản chi", "chi {WHAT} {MONEY}", "ăn trưa 50k"),
    INCOME_ADD("income.add", Kind.WRITE, "ghi khoản thu", "thu {WHAT} {MONEY}", "thu lương 10 triệu"),
    EXPENSE_MANY("expense.many", Kind.WRITE, "ghi nhiều khoản", "{LIST}", "ăn sáng 30k, cà phê 25k"),
    EXPENSE_EDIT("expense.edit", Kind.WRITE, "sửa khoản vừa ghi", "sửa khoản vừa rồi thành {MONEY}", "sửa khoản vừa rồi thành 60k"),
    EXPENSE_DELETE("expense.delete", Kind.WRITE, "xóa khoản vừa ghi", "xóa khoản {WHAT:vừa rồi}", "xóa khoản vừa rồi"),
    REPORT_TOTAL("report.total", Kind.READ, "xem tổng chi tiêu", "{WHEN:tháng này} chi bao nhiêu", "tháng này chi bao nhiêu"),
    REPORT_CATEGORY("report.category", Kind.READ, "xem chi theo nhóm", "{WHEN:tháng này} tiền {WHAT} hết bao nhiêu", "tháng này tiền ăn uống hết bao nhiêu"),
    REPORT_DAY("report.day", Kind.READ, "xem từng khoản", "chi tiết thu chi {WHEN:tháng này}", "chi tiết thu chi tháng này"),
    REPORT_COMPARE("report.compare", Kind.READ, "so với kỳ trước", "so với tháng trước", "so với tháng trước"),
    REPORT_LARGEST("report.largest", Kind.READ, "xem khoản lớn nhất", "khoản chi lớn nhất {WHEN:tháng này}", "khoản chi lớn nhất tháng này"),
    BUDGET_SET("budget.set", Kind.WRITE, "đặt hạn mức", "đặt hạn mức {WHAT:tháng này} {MONEY}", "đặt hạn mức ăn uống 2 triệu"),
    BUDGET_QUERY("budget.query", Kind.READ, "xem hạn mức còn lại", "ngân sách tháng này", "ngân sách tháng này"),
    BUDGET_DAILY("budget.daily", Kind.READ, "hôm nay còn tiêu được bao nhiêu", "hôm nay còn tiêu được bao nhiêu", "hôm nay còn tiêu được bao nhiêu"),
    UNUSUAL_QUERY("unusual.query", Kind.READ, "xem chi bất thường", "tháng này có gì bất thường không", "tháng này có gì bất thường không"),
    EXPORT_MONEY("export.money", Kind.READ, "xuất file thu chi", "xuất thu chi {WHEN:tháng này} ra excel", "xuất thu chi tháng này ra excel"),
    TRIP_START("trip.start", Kind.WRITE, "bắt đầu chuyến đi", "bắt đầu chuyến {WHERE}", "bắt đầu chuyến Đà Nẵng"),
    DEBT_OWE("debt.owe", Kind.WRITE, "ghi mình nợ người khác", "mình nợ {WHO} {MONEY}", "mình nợ Nam 300k"),
    DEBT_LEND("debt.lend", Kind.WRITE, "ghi người khác nợ mình", "{WHO} nợ mình {MONEY}", "Nam nợ mình 300k"),
    DEBT_REPAY("debt.repay", Kind.WRITE, "ghi mình trả nợ", "đã trả {WHO} {MONEY}", "đã trả Nam 300k"),
    DEBT_REPAID("debt.repaid", Kind.WRITE, "ghi người khác trả nợ", "{WHO} trả mình {MONEY}", "Nam trả mình 300k"),
    DEBT_QUERY("debt.query", Kind.READ, "xem sổ nợ", "công nợ", "công nợ"),
    DEBT_CLEAR("debt.clear", Kind.WRITE, "tất toán một khoản nợ", "{WHO} trả hết nợ rồi", "Nam trả hết nợ rồi"),
    WALLET_MOVE("wallet.move", Kind.WRITE, "chuyển tiền giữa hai ví", "", "chuyển 500k từ ví tiền mặt sang ví ngân hàng"),
    WALLET_BALANCE("wallet.balance", Kind.READ, "xem số dư ví", "danh sách ví", "danh sách ví"),
    QR_CREATE("qr.create", Kind.READ, "tạo mã QR nhận tiền", "tạo mã QR nhận {MONEY}", "tạo mã QR nhận 200k"),
    BANK_SAVE("bank.save", Kind.WRITE, "lưu số tài khoản", "lưu số tài khoản của mình", "lưu số tài khoản của mình"),
    STATEMENT_START("statement.start", Kind.WRITE, "nhập sao kê", "nhập sao kê", "nhập sao kê"),
    BANK_PENDING("bank.pending", Kind.READ, "xem giao dịch chờ duyệt", "", "nhập sao kê"),
    HOUSEHOLD_ADD("household.add", Kind.WRITE, "ghi vào ví chung", "ghi ví chung {WHAT} {MONEY}", "ghi ví chung tiền điện 500k"),
    HOUSEHOLD_QUERY("household.query", Kind.READ, "xem ví chung", "ví chung {WHEN:tháng này} chi bao nhiêu", "ví chung tháng này chi bao nhiêu"),
    NOTE_ADD("note.add", Kind.WRITE, "lưu ghi chú", "ghi: {WHAT}", "ghi: mã cổng 2580"),
    NOTE_FIND("note.find", Kind.READ, "tìm ghi chú", "tìm {WHAT}", "tìm mã cổng"),
    NOTE_EDIT("note.edit", Kind.WRITE, "sửa ghi chú", "", "tìm mã cổng, rồi trả lời tin đó bằng nội dung mới"),
    NOTE_DELETE("note.delete", Kind.WRITE, "xóa ghi chú", "", "tìm mã cổng, rồi nhắn “xóa ghi chú vừa rồi”"),
    PLACE_ADD("place.add", Kind.WRITE, "lưu chỗ để đồ", "{WHAT} để {WHERE}", "hộ chiếu để ngăn tủ"),
    PLACE_QUERY("place.query", Kind.READ, "hỏi chỗ để đồ", "{WHAT} để đâu", "hộ chiếu để đâu"),
    PLACE_MOVE("place.move", Kind.WRITE, "đổi chỗ để đồ", "{WHAT} giờ để ở {WHERE}", "hộ chiếu giờ để ở két"),
    NOTE_PHOTO("note.photo", Kind.READ, "tìm ảnh, tài liệu", "gửi lại ảnh gần nhất", "gửi lại ảnh gần nhất"),
    LIST_ADD("list.add", Kind.WRITE, "thêm vào danh sách đi chợ", "thêm {WHAT} vào danh sách đi chợ", "thêm trứng, sữa vào danh sách đi chợ"),
    LIST_CHECK("list.check", Kind.WRITE, "gạch món đã mua", "mua {WHAT} rồi", "mua trứng rồi"),
    LIST_REMOVE("list.remove", Kind.WRITE, "bỏ món khỏi danh sách", "bỏ {WHAT} khỏi danh sách đi chợ", "bỏ trứng khỏi danh sách đi chợ"),
    LIST_SHOW("list.show", Kind.READ, "xem danh sách đi chợ", "xem danh sách đi chợ", "xem danh sách đi chợ"),
    LIST_CLEAR("list.clear", Kind.WRITE, "xóa cả danh sách", "xóa danh sách đi chợ", "xóa danh sách đi chợ"),
    LIST_SHARED("list.shared", Kind.WRITE, "dùng danh sách chung", "danh sách chung", "danh sách chung"),
    WEATHER_RAIN("weather.rain", Kind.READ, "hỏi mưa nắng", "{WHEN:hôm nay} {WHERE:} có mưa không", "mai có mưa không"),
    WEATHER_TEMP("weather.temp", Kind.READ, "hỏi thời tiết, nhiệt độ", "thời tiết {WHERE:} {WHEN:hôm nay}", "thời tiết mai"),
    WEATHER_RULE("weather.rule", Kind.WRITE, "nhắc theo thời tiết", "{WHEN:mai} mưa thì nhắc mình {WHAT:mang áo mưa}", "mai mưa thì nhắc mình mang áo mưa"),
    WEATHER_RAINALERT("weather.rainalert", Kind.WRITE, "báo khi sắp mưa", "sắp mưa thì báo mình", "sắp mưa thì báo mình"),
    NEWS_QUERY("news.query", Kind.READ, "xem tin tức", "tin tức hôm nay", "tin tức hôm nay"),
    PRICE_RATE("price.rate", Kind.READ, "hỏi tỷ giá", "giá {WHAT:đô} hôm nay", "giá đô hôm nay"),
    PRICE_GOLD("price.gold", Kind.READ, "hỏi giá vàng", "giá vàng hôm nay", "giá vàng hôm nay"),
    MED_ADD("med.add", Kind.WRITE, "thêm thuốc cần uống", "{WHAT} {AMOUNT}", "vitamin C ngày 2 viên, 8h và 20h"),
    MED_TAKEN("med.taken", Kind.WRITE, "báo đã uống thuốc", "uống thuốc rồi", "uống thuốc rồi"),
    MED_SKIP("med.skip", Kind.WRITE, "bỏ một liều thuốc", "bỏ liều này", "bỏ liều này"),
    MED_QUERY("med.query", Kind.READ, "hỏi về thuốc", "xem danh sách thuốc", "xem danh sách thuốc"),
    HEALTH_WEIGHT("health.weight", Kind.WRITE, "ghi cân nặng", "cân nặng {AMOUNT}kg", "cân nặng 65kg"),
    HEALTH_BP("health.bp", Kind.WRITE, "ghi huyết áp", "huyết áp {AMOUNT}", "huyết áp 120/80"),
    HEALTH_WATER("health.water", Kind.WRITE, "ghi nước uống", "uống {AMOUNT:1} cốc nước", "uống 2 cốc nước"),
    HEALTH_REPORT("health.report", Kind.READ, "xem chỉ số sức khỏe", "cân nặng tháng này thế nào", "cân nặng tháng này thế nào"),
    SLOT_ADD("slot.add", Kind.WRITE, "thêm lịch học, ca làm", "học {WHAT} {WHEN}", "học toán thứ 3 lúc 7h"),
    SLOT_QUERY("slot.query", Kind.READ, "hỏi lịch học", "{WHEN:hôm nay} học gì", "mai học gì"),
    SLOT_SKIP("slot.skip", Kind.WRITE, "nghỉ một buổi học", "nghỉ buổi {WHAT} {WHEN}", "nghỉ buổi toán mai"),
    FOCUS_START("focus.start", Kind.WRITE, "bắt đầu tập trung", "tập trung {AMOUNT:25 phút}", "tập trung 25 phút"),
    FOCUS_REPORT("focus.report", Kind.READ, "hỏi đã tập trung bao lâu", "hôm nay tập trung được bao lâu", "hôm nay tập trung được bao lâu"),
    CARD_ADD("card.add", Kind.WRITE, "thêm thẻ từ vựng", "", "thêm từ: apple = quả táo"),
    CARD_REVIEW("card.review", Kind.READ, "ôn thẻ từ vựng", "ôn bài", "ôn bài"),
    JOURNAL_ADD("journal.add", Kind.WRITE, "viết nhật ký", "nhật ký: {WHAT}", "nhật ký: hôm nay vui"),
    JOURNAL_SHOW("journal.show", Kind.READ, "đọc lại nhật ký", "{WHEN:hôm nay} mình viết gì", "hôm qua mình viết gì"),
    CAR_KM("car.km", Kind.WRITE, "ghi số km của xe", "xe đang {AMOUNT} km", "xe đang 12000 km"),
    CAR_SERVICE("car.service", Kind.WRITE, "ghi lần bảo dưỡng", "thay nhớt ở {AMOUNT} km", "thay nhớt ở 12000 km"),
    CAR_QUERY("car.query", Kind.READ, "hỏi lịch bảo dưỡng xe", "khi nào thay nhớt", "khi nào thay nhớt"),
    CAR_INSPECT("car.inspect", Kind.WRITE, "ghi hạn đăng kiểm", "xe máy đăng kiểm tới {WHEN}", "xe máy đăng kiểm tới 20/3/2027"),
    RENT_SET("rent.set", Kind.WRITE, "khai tiền phòng trọ", "", "phòng 3tr, điện 3500, nước 100k một người"),
    RENT_METER("rent.meter", Kind.WRITE, "ghi số điện nước", "", "điện 1250, nước 45"),
    RENT_SPLIT("rent.split", Kind.WRITE, "chia tiền trọ", "mỗi người bao nhiêu tiền trọ", "mỗi người bao nhiêu"),
    RENT_QUERY("rent.query", Kind.READ, "hỏi tiền trọ", "tiền trọ tháng này bao nhiêu", "tiền trọ tháng này bao nhiêu"),
    TEAM_ASSIGN("team.assign", Kind.GROUP, "giao việc trong nhóm", "", "giao Nam in tài liệu trước thứ 6"),
    TEAM_PROGRESS("team.progress", Kind.GROUP, "hỏi tiến độ nhóm", "", "tiến độ nhóm"),
    TEAM_DONE("team.done", Kind.GROUP, "báo xong việc nhóm", "", "/cuatoi"),
    POLL_CREATE("poll.create", Kind.GROUP, "tạo bình chọn", "", "tạo bình chọn ăn gì: lẩu, nướng"),
    POLL_VOTE("poll.vote", Kind.GROUP, "bỏ phiếu", "", "chọn lẩu"),
    POLL_CLOSE("poll.close", Kind.GROUP, "chốt bình chọn", "", "chốt bình chọn"),
    FUND_CREATE("fund.create", Kind.GROUP, "lập quỹ nhóm", "", "lập quỹ liên hoan mỗi người 100k"),
    FUND_PAID("fund.paid", Kind.GROUP, "báo đã đóng quỹ", "", "Nam đóng quỹ rồi"),
    FUND_QUERY("fund.query", Kind.GROUP, "hỏi quỹ nhóm", "", "quỹ còn bao nhiêu"),
    LINK_DIGEST("link.digest", Kind.READ, "tóm tắt đường link", "tóm tắt {LINK}", "tóm tắt https://vnexpress.net/…"),
    DRAFT_NEW("draft.new", Kind.READ, "soạn tin nhắn hộ", "viết tin {WHAT}", "viết tin xin nghỉ mai vì ốm"),
    DRAFT_EDIT("draft.edit", Kind.READ, "sửa bản nháp tin nhắn", "", "viết ngắn hơn"),
    CALENDAR_FEED("calendar.feed", Kind.READ, "nối lịch với điện thoại", "nối lịch với điện thoại", "nối lịch với iPhone"),
    WEB_INSTALL("web.install", Kind.TALK, "cài web như ứng dụng", "", ""),
    VOICE_SET("voice.set", Kind.WRITE, "bật tắt giọng nói", "", "bật giọng nói"),
    BRIEFING_SET("briefing.set", Kind.WRITE, "cài bản tin sáng", "gửi bản tin sáng lúc {WHEN}", "gửi bản tin sáng lúc 7h"),
    SETTINGS_SHOW("settings.show", Kind.READ, "xem cài đặt", "/caidat", "/caidat"),
    BOT_ABOUT("bot.about", Kind.READ, "hỏi bot làm được gì", "bạn làm được gì", "bạn làm được gì"),
    BOT_HOW("bot.how", Kind.READ, "hỏi cách dùng", "/help", "/help"),
    BOT_HELLO("bot.hello", Kind.TALK, "chào hỏi, cảm ơn", "", ""),
    BOT_WRONG("bot.wrong", Kind.TALK, "báo bot hiểu sai", "", ""),
    BOT_STOP("bot.stop", Kind.NONE, "thôi, không làm nữa", "", ""),
    BOT_YES("bot.yes", Kind.NONE, "đồng ý", "", ""),
    GUIDE_NEW("guide.new", Kind.READ, "hỏi có gì mới", "bạn làm được gì", "bạn làm được gì"),
    UNDO_LAST("undo.last", Kind.TALK, "hoàn tác việc vừa làm", "", ""),
    FIND_ALL("find.all", Kind.READ, "tìm ở mọi sổ", "tìm {WHAT}", "tìm Đà Nẵng"),
    GIFT_GIVE("gift.give", Kind.WRITE, "ghi tiền mừng, phúng viếng", "mừng cưới {WHO} {MONEY}", "mừng cưới Lan 500k"),
    GIFT_RECEIVE("gift.receive", Kind.WRITE, "ghi tiền người khác mừng mình", "{WHO} mừng cưới mình {MONEY}", "Lan mừng cưới mình 500k"),
    GIFT_LUCKY("gift.lucky", Kind.WRITE, "ghi tiền lì xì", "lì xì {WHO:cháu} {MONEY}", "lì xì cháu 50k"),
    BANK_ALERT("bank.alert", Kind.NONE, "đọc tin báo của ngân hàng", "", ""),
    PICK_NTH("pick.nth", Kind.NONE, "chọn một mục", "", "");

    /** Ý này làm gì với dữ liệu của người dùng. */
    public enum Kind {
        /** Chỉ xem, chắc thì trả lời luôn. */
        READ,
        /** Có ghi, sửa hoặc xóa, luôn phải hỏi lại. */
        WRITE,
        /** Chỉ dùng được trong nhóm chat. */
        GROUP,
        /** Trả lời bằng một câu soạn sẵn. */
        TALK,
        /** Chỉ có nghĩa khi đang hỏi đáp dở, để bộ khác lo. */
        NONE
    }

    private static final Map<String, PhraseIntent> BY_KEY = Arrays.stream(values()).collect(Collectors.toMap(PhraseIntent::key, Function.identity()));

    private final String key;
    private final Kind kind;
    private final String say;
    private final String command;
    private final String example;

    PhraseIntent(String key, Kind kind, String say, String command, String example) {
        this.key = key;
        this.kind = kind;
        this.say = say;
        this.command = command;
        this.example = example;
    }

    /** Rỗng nghĩa là không phải việc của bot. */
    public static Optional<PhraseIntent> of(String key) {
        return Optional.ofNullable(BY_KEY.get(key));
    }

    public String key() {
        return key;
    }

    public Kind kind() {
        return kind;
    }

    /** Tên việc để hỏi lại, ví dụ “đặt lời nhắc”. */
    public String say() {
        return say;
    }

    public String command() {
        return command;
    }

    public String example() {
        return example;
    }
}
