package vn.botnhacviec.planner.constants;

import vn.botnhacviec.planner.dto.PlannerAction.Access;
import vn.botnhacviec.planner.dto.PlannerAction;
import vn.botnhacviec.planner.dto.PlannerField;
import vn.botnhacviec.planner.dto.PlannerOption;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static vn.botnhacviec.planner.constants.PlannerArea.*;
import static vn.botnhacviec.planner.constants.PlannerAsk.*;
import static vn.botnhacviec.planner.dto.PlannerAction.Access.ADMIN;
import static vn.botnhacviec.planner.dto.PlannerAction.Access.ADMIN_PRIVATE;
import static vn.botnhacviec.planner.dto.PlannerAction.Access.MEMBER_PRIVATE;
import static vn.botnhacviec.planner.dto.PlannerAction.Access.MINE;
import static vn.botnhacviec.planner.dto.PlannerAction.Access.SHARED;

/** Bảng các việc trong menu /plan: chữ trên nút, câu hỏi từng bước và lệnh sẽ chạy. */
public final class PlannerActions {

    public static final String NEW_APPOINTMENT = "hen";
    public static final String APPOINTMENT_WITH_BUFFER = "henDem";
    public static final String SPLIT_ORDER = "tach";
    public static final String OPEN_SHIFT = "moca";
    public static final String FOCUS_STEP = "phien";
    public static final String IF_BUY = "mua";
    public static final String TAKE_DEPOSIT_BACK = "nhancoc";

    private static final PlannerField DAY_FIELD = ask(DAY, "Ngày nào?");
    private static final PlannerField TIME_FIELD = ask(TIME, "Lúc mấy giờ?");
    private static final PlannerField REASON = ask(TEXT, "Lý do là gì?");

    private static final List<PlannerAction> ALL = List.of(
            of("ton", LICH, "Việc đã quá hạn", "77"),
            of(APPOINTMENT_WITH_BUFFER, null, "Đặt cuộc hẹn có giờ chuẩn bị", "68|{1} {2}|{3}|{0}|{4}",
                    ask(TEXT,"Hẹn việc gì?"),DAY_FIELD,TIME_FIELD,ask(MINUTES,"Kéo dài bao lâu?"),ask(MINUTES,"Chừa bao lâu trước giờ hẹn?")),
            of(NEW_APPOINTMENT, LICH, "➕ Đặt cuộc hẹn", "68|{1} {2}|{3}|{0}", ask(TEXT, "Hẹn việc gì? Ví dụ “gặp khách”."), DAY_FIELD, TIME_FIELD, ask(MINUTES, "Kéo dài bao lâu?")),
            of("doi", LICH, "🕒 Dời một lịch", "72|{0}|{1} {2}", ask(REMINDER_ONCE, "Dời lịch nào?"), ask(DAY, "Dời sang ngày nào?"), TIME_FIELD),
            of("saptoi", LICH, "📋 Lịch sắp tới", "67"),
            of("trong", LICH, "🔎 Tìm giờ trống", "70|{0}|{1}", DAY_FIELD, ask(MINUTES, "Cần trống bao lâu?")),
            of("trung", LICH, "⚠️ Kiểm tra trùng giờ", "69|{0} {1}|{2}", DAY_FIELD, TIME_FIELD, ask(MINUTES, "Kéo dài bao lâu?")),
            of("quahan", LICH, "🧹 Dọn lịch quá hạn", "77|{0}|{1}", ask(REMINDER_OVERDUE, "Lịch nào?"),
                    choose("Xử lý thế nào?", "Đã xong", "xong", "Bỏ", "bỏ", "Dời sang 9h mai", "mai 09:00")),
            of("loat", LICH, "⏩ Dời cả ngày", "73|{0}|{1}|{2}", ask(DAY, "Dời lịch của ngày nào?"), ask(DAY, "Sang ngày nào?"), maybe(TEXT, "Giữ nguyên lịch nào? Gõ vài chữ trong tên, cách nhau bằng dấu phẩy.")),
            of("rieng", LICH, "🔁 Đổi riêng buổi lặp tới", "74|{0}|{1}", ask(REMINDER_REPEATING, "Lịch lặp nào?"), ask(TIME, "Buổi tới đổi sang mấy giờ?")),
            of("dem", LICH, "🚗 Chừa giờ chuẩn bị", "71|{0}|{1}", ask(REMINDER_ANY, "Lịch nào?"),
                    choose(MINUTES, "Chừa trước bao lâu?", "10 phút", "10", "15 phút", "15", "20 phút", "20", "30 phút", "30", "1 tiếng", "60")),
            of("cakip", LICH, "🌗 Lịch ca theo chu kỳ", "75|{0}|{1}|{2}", ask(DAY, "Bắt đầu ngày nào?"),
                    ask(ITEMS, "Giờ từng ngày trong một chu kỳ, dấu trừ là ngày nghỉ. Ví dụ “08:00-16:00, 20:00-06:00, -”."), ask(COUNT, "Lặp mấy chu kỳ?")),
            of("nghi", LICH, "🏖️ Đi nghỉ", "76|{0}|{1}|{2}", ask(DAY, "Nghỉ từ ngày nào?"), ask(DAY, "Đến hết ngày nào?"), maybe(TEXT, "Vẫn nhắc việc nào? Gõ vài chữ trong tên.")),
            of("huynghi", LICH, "Hủy kỳ nghỉ", "76|{0}|hủy", ask(DAY, "Kỳ nghỉ bắt đầu ngày nào?")),
            of("khung", LICH, "Giờ làm việc của mình", "70|khung|{0}|{1}", ask(TIME, "Bắt đầu lúc mấy giờ?"), ask(TIME, "Kết thúc lúc mấy giờ?")),
            of("noilich", LICH, "📱 Nối lịch với thiết bị", "117|thêm|{0}", ask(TEXT, "Đặt tên cho thiết bị, ví dụ “điện thoại”.")),
            of("ngatlich", LICH, "Ngắt một thiết bị", "117|ngắt|{0}", ask(DEVICE, "Ngắt thiết bị nào?")),

            of("viec", VIEC, "➕ Thêm việc chờ", "78|{0}|{1}|{2}|{3}|{4}", ask(TEXT, "Việc gì?"), maybe(MINUTES, "Ước chừng mất bao lâu?"),
                    new PlannerField(CHOICE, "Có gấp không?", true, options("Gấp", "1", "Bình thường", "2", "Để sau cũng được", "3")), maybe(DAY, "Hạn ngày nào?"), maybe(TEXT, "Thuộc dự án nào?")),
            of("dsviec", VIEC, "📋 Việc đang chờ", "78"),
            of("xongviec", VIEC, "✔️ Đánh dấu xong", "78|xong|{0}", ask(JOB, "Việc nào xong rồi?")),
            of("ranh", VIEC, "⏱️ Đang rảnh, làm gì?", "79|{0}", ask(MINUTES, "Bạn rảnh bao lâu?")),
            of("tap", VIEC, "🎯 Bắt đầu tập trung", "85|{0}|{1}", ask(JOB, "Làm việc nào?"), ask(MINUTES, "Tập trung bao lâu?")),
            of(FOCUS_STEP, VIEC, "⏯️ Phiên đang chạy", "85|{0}", choose("Bạn muốn làm gì?", "Xem", "xem", "Tạm dừng", "dừng", "Làm tiếp", "tiếp", "Kết thúc", "xong")),
            of("chia", VIEC, "🧩 Chia việc thành nhiều buổi", "80|{0}|{1}|{2}|{3}", ask(TEXT, "Việc gì?"),
                    choose(MINUTES, "Tổng cộng bao lâu?", "1 tiếng", "60", "2 tiếng", "120", "3 tiếng", "180", "5 tiếng", "300"), ask(COUNT, "Chia mấy buổi?"), ask(DAY, "Xong trước ngày nào?")),
            of("tai", VIEC, "📊 Có kịp không?", "87|{0}", ask(DAY, "Tính tới ngày nào?")),
            of("cho", VIEC, "⏳ Chờ người khác trả lời", "84|{0}|{1}|{2}", ask(JOB, "Việc nào?"), ask(TEXT, "Chờ ai?"), ask(DAY, "Nhắc mình vào ngày nào nếu chưa có?")),
            of("danhan", VIEC, "Đã có câu trả lời", "84|{0}|xong", ask(JOB_WAITING, "Việc nào?")),
            of("sau", VIEC, "🔗 Việc này sau việc kia", "81|{0}|{1}", ask(JOB, "Việc làm sau là việc nào?"), ask(JOB, "Phải xong việc nào trước?")),
            of("nguoc", VIEC, "📆 Tính ngược từ hạn", "83|{0}|{1}|{2}", ask(TEXT, "Hạn cuối là việc gì? Ví dụ “giao hàng”."), ask(DAY, "Hạn ngày nào?"),
                    ask(PAIRS, "Các bước làm trước đó mấy ngày? Ví dụ “đóng gói trước 1 ngày, nhập hàng trước 3 ngày”.")),
            of("luumau", VIEC, "Lưu dự án làm mẫu", "82|lưu|{0}", ask(PROJECT, "Dự án nào?")),
            of("taomau", VIEC, "Tạo dự án từ mẫu", "82|tạo|{0}|{1}|{2}", ask(TEMPLATE, "Dùng mẫu nào?"), ask(TEXT, "Tên dự án mới?"), ask(DAY, "Bắt đầu ngày nào?")),
            of("vuot", VIEC, "Việc lâu hơn dự tính", "86|2"),
            of("nhatky", VIEC, "Lịch sử thay đổi", "116|{0}", ask(HISTORY, "Xem mục nào?")),

            of("hoan", TIEN, "↩️ Được hoàn tiền", "89|{0}|{1}", ask(ENTRY, "Hoàn cho khoản nào?"), ask(MONEY, "Hoàn bao nhiêu?")),
            of("coc", TIEN, "🔒 Đặt cọc", "88|{0}|{1}", ask(TEXT, "Cọc cho ai, việc gì?"), ask(MONEY, "Bao nhiêu tiền?")),
            of(TAKE_DEPOSIT_BACK, TIEN, "Nhận lại tiền cọc", "88|{0}|nhận|{1}", ask(CLAIM_DEPOSIT, "Khoản cọc nào?"), ask(MONEY, "Nhận lại bao nhiêu?")),
            of("ung", TIEN, "🏢 Ứng tiền cho công ty", "93|{0}|{1}", ask(TEXT, "Ứng cho việc gì?"), ask(MONEY, "Bao nhiêu tiền?")),
            of("nhanung", TIEN, "Công ty trả lại", "93|{0}|nhận|{1}", ask(CLAIM_COMPANY, "Khoản ứng nào?"), ask(MONEY, "Trả bao nhiêu?")),
            of(SPLIT_ORDER, TIEN, "🧾 Tách một hóa đơn", "90|{0}|{1}|{2}", ask(TEXT, "Hóa đơn ở đâu?"), ask(MONEY, "Tổng cộng bao nhiêu?"), ask(PAIRS, "Gồm những gì? Ví dụ “đồ ăn 350k, đồ nhà 150k”.")),
            of(IF_BUY, TIEN, "🤔 Nếu mua thì sao?", "96|{0}|{1}", ask(MONEY, "Món đó bao nhiêu tiền?"), ask(DAY, "Xem số dư tới ngày nào?")),
            of("dong", TIEN, "📈 Dòng tiền sắp tới", "95|{0}", ask(DAY, "Xem tới ngày nào?")),
            of("dukien", TIEN, "Thêm khoản dự kiến", "95|{0}|{1}|{2}|{3}", choose("Thu hay chi?", "Thu", "thu", "Chi", "chi"), ask(TEXT, "Khoản gì?"), DAY_FIELD, ask(MONEY, "Bao nhiêu tiền?")),
            of("bodukien", TIEN, "Bỏ khoản dự kiến", "95|bỏ|{0}", ask(FLOW, "Bỏ khoản nào?")),
            of("kiemvi", TIEN, "👛 Kiểm kê ví", "92|{0}|{1}", ask(MONEY, "Đếm được bao nhiêu?"), new PlannerField(TEXT, "Ghi lý do nếu có chênh lệch.", false, options("Kiểm kê", "kiểm kê"))),
            of("trungkhoan", TIEN, "Tìm khoản ghi trùng", "91|{0}", ask(PAST_DAY, "Kiểm tra ngày nào?")),
            of("ghep", TIEN, "Ghép khoản ghi trùng", "91|{0}|{1}", ask(PAST_DAY, "Khoản trùng của ngày nào?"), ask(DUPLICATE, "Ghép các khoản nào?")),
            of("quyettoan", TIEN, "Quyết toán chuyến đi", "94|{0}", ask(TRIP, "Chuyến nào?")),
            of("khoaso", TIEN, "Khóa sổ tháng", "97|{0}", ask(MONTH, "Khóa tháng nào?")),
            of("moso", TIEN, "Mở lại sổ", "97|{0}|mở|{1}", ask(MONTH, "Mở tháng nào?"), REASON),
            of("dscoc", TIEN, "Các khoản cọc", "88"),
            of("dsung", TIEN, "Các khoản ứng", "93"),

            of("kho", NHA, "➕ Nhập đồ vào kho", SHARED, "98|{0}|{1}|{2}", ask(TEXT, "Món gì? Ví dụ “gạo”."), ask(COUNT, "Mấy gói?"), ask(AMOUNT, "Mỗi gói bao nhiêu? Ví dụ “5kg”.")),
            of("dskho", NHA, "📦 Trong nhà còn gì", SHARED, "98"),
            of("dungkho", NHA, "➖ Vừa dùng", SHARED, "98|{0}|dùng|{1}", ask(STOCK, "Dùng món nào?"), ask(AMOUNT, "Dùng bao nhiêu? Ví dụ “400g”.")),
            of("themkho", NHA, "Mua thêm món đã có", SHARED, "98|{0}|thêm|{1}", ask(STOCK, "Thêm món nào?"), ask(AMOUNT, "Thêm bao nhiêu? Ví dụ “2kg”.")),
            of("nguong", NHA, "🔔 Báo khi sắp hết", SHARED, "99|{0}|{1}", ask(STOCK, "Món nào?"), ask(AMOUNT, "Dưới bao nhiêu thì thêm vào danh sách đi chợ? Ví dụ “2kg”.")),
            of("mon", NHA, "🍲 Lưu công thức", SHARED, "100|{0}|{1}|{2}", ask(TEXT, "Món gì?"), ask(COUNT, "Cho mấy người?"), ask(PAIRS, "Nguyên liệu gồm gì? Ví dụ “gạo 400g, thịt 300g”.")),
            of("xemmon", NHA, "Xem công thức", SHARED, "100|{0}|{1}", ask(RECIPE, "Món nào?"), ask(COUNT, "Nấu cho mấy người?")),
            of("thucdon", NHA, "🛒 Nấu món này cần mua gì", SHARED, "101|{0}:{1}", ask(RECIPE, "Món nào?"), ask(COUNT, "Mấy người ăn?")),
            of("sogia", NHA, "⚖️ Gói nào rẻ hơn", "102|{0}|{1}|{2}", ask(TEXT, "Món gì?"), ask(PAIRS, "Các gói và giá? Ví dụ “750g 90k, 1kg 115k”."), maybe(TEXT, "Lưu giá này ở cửa hàng nào?")),
            of("chiso", NHA, "💡 Ghi số điện, nước", "103|{0}|{1}", choose("Công tơ nào?", "Điện", "điện", "Nước", "nước"), ask(COUNT, "Chỉ số bây giờ?")),
            of("thung", NHA, "📦 Cất đồ vào thùng", "104|{0}|{1}|{2}", ask(TEXT, "Thùng tên gì? Ví dụ “B3”."), ask(TEXT, "Để ở đâu?"), ask(ITEMS, "Trong thùng có gì? Ví dụ “sách, bút”.")),
            of("timdo", NHA, "🔎 Đồ này ở thùng nào", "104|{0}", ask(BOXED, "Tìm món nào?")),
            of("hanhly", NHA, "🧳 Lập danh sách hành lý", "105|{0}|{1}|{2}", ask(TEXT, "Chuyến nào?"), ask(COUNT, "Đi mấy ngày?"), ask(ITEMS, "Mang gì? Thêm dấu * sau món cần mỗi ngày một cái. Ví dụ “áo*, kính”.")),
            of("xephanhly", NHA, "Đánh dấu đã xếp", "105|{0}|{1}|{2}", ask(BAG, "Chuyến nào?"), choose("Lượt đi hay về?", "Đi", "đi", "Về", "về"), ask(BAG_ITEM, "Xếp xong món nào?")),
            of("xemhanhly", NHA, "Xem hành lý", "105|{0}|{1}", ask(BAG, "Chuyến nào?"), choose("Lượt đi hay về?", "Đi", "đi", "Về", "về")),

            of("dsca", NHOM, "📋 Các ca", Access.MEMBER, "108"),
            of("nhanca", NHOM, "🙋 Nhận ca", Access.MEMBER, "108|{0}|nhận", ask(SHIFT, "Nhận ca nào?")),
            of("boca", NHOM, "Bỏ ca", Access.MEMBER, "108|{0}|bỏ", ask(SHIFT, "Bỏ ca nào?")),
            of("hang", NHOM, "Xếp hàng chờ ca", Access.MEMBER, "110|{0}", ask(SHIFT, "Chờ ca nào?")),
            of("doica", NHOM, "🔄 Đề nghị đổi ca", Access.MEMBER, "109|{0}|{1}|{2}", ask(SHIFT_MINE, "Ca của bạn?"), ask(SHIFT, "Đổi lấy ca nào?"), ask(MEMBER, "Đổi với ai?")),
            of("nhandoi", NHOM, "Đồng ý đổi ca", Access.MEMBER, "109|nhận|{0}", ask(SWAP, "Lời đề nghị nào?")),
            of(OPEN_SHIFT, NHOM, "➕ Mở ca", ADMIN, "108|{0}|{1} {2}|{3}|{4}", ask(TEXT, "Tên ca?"), DAY_FIELD, TIME_FIELD, ask(MINUTES, "Kéo dài bao lâu?"), ask(COUNT, "Cần mấy người?")),
            of("xemchot", NHOM, "Xem quyết định", Access.MEMBER, "111|{0}", ask(DECISION, "Quyết định nào?")),
            of("chot", NHOM, "🗳️ Chốt bình chọn", ADMIN, "111|{0}|{1}", ask(POLL, "Chốt mục nào?"), REASON),
            of("giao", NHOM, "📌 Giao việc sau họp", ADMIN, "112|{0}|{1}:{2}:{3}", ask(DECISION, "Theo quyết định nào?"), ask(NAME, "Việc gì?"), ask(MEMBER, "Giao cho ai?"), ask(DAY, "Hạn ngày nào?")),
            of("chiquy", NHOM, "💸 Đề nghị chi quỹ", Access.MEMBER, "113|{0}|{1}", ask(TEXT, "Chi cho việc gì?"), ask(MONEY, "Bao nhiêu tiền?")),
            of("duyet", NHOM, "Duyệt chi quỹ", Access.MEMBER, "113|{0}|duyệt", ask(PAYMENT, "Duyệt khoản nào?")),
            of("nguongquy", NHOM, "Mức chi cần hai người duyệt", Access.MEMBER, "113|ngưỡng|{0}", ask(MONEY, "Từ bao nhiêu tiền?")),
            of("capduyet", NHOM, "Thêm người duyệt quỹ", Access.MEMBER, "113|cấp|{0}", ask(MEMBER, "Ai được duyệt?")),
            of("choan", NHOM, "🐾 Báo đã cho thú cưng ăn", MEMBER_PRIVATE, "106|{0}|{1}", ask(TEXT, "Tên thú cưng?"), choose("Bữa nào?", "Sáng", "sáng", "Trưa", "trưa", "Tối", "tối")),
            of("dontre", NHOM, "🧒 Nhận đón trẻ", MEMBER_PRIVATE, "107|{0}|{1}|nhận", ask(TEXT, "Tên bé?"), DAY_FIELD),
            of("aidon", NHOM, "Ai đón trẻ?", MEMBER_PRIVATE, "107|{0}|{1}", ask(TEXT, "Tên bé?"), DAY_FIELD),
            of("duphong", NHOM, "Làm người đón dự phòng", MEMBER_PRIVATE, "107|{0}|{1}|dự phòng", ask(TEXT, "Tên bé?"), DAY_FIELD),
            of("moinuoi", NHOM, "Mời chăm thú cưng", ADMIN_PRIVATE, "106|{0}|mời|{1}", ask(TEXT, "Tên thú cưng?"), ask(MEMBER, "Mời ai?")),
            of("moidon", NHOM, "Mời đón trẻ", ADMIN_PRIVATE, "107|{0}|mời|{1}", ask(TEXT, "Tên bé?"), ask(MEMBER, "Mời ai?")),
            of("oknuoi", NHOM, "Nhận lời chăm thú cưng", MEMBER_PRIVATE, "106|{0}|đồng ý", ask(TEXT, "Tên thú cưng?")),
            of("okdon", NHOM, "Nhận lời đón trẻ", MEMBER_PRIVATE, "107|{0}|đồng ý", ask(TEXT, "Tên bé?")),
            of("xemds", NHOM, "Xem danh sách được chia sẻ", MEMBER_PRIVATE, "114|{0}", ask(TEXT, "Tên danh sách?")),
            of("chiase", NHOM, "Chia sẻ một danh sách", ADMIN_PRIVATE, "114|{0}|{1}|{2}|{3}", ask(TEXT, "Tên danh sách?"), ask(MEMBER, "Cho ai xem?"), ask(DAY, "Xem đến hết ngày nào?"), ask(TEXT, "Nội dung?")),
            of("thuquyen", NHOM, "Thôi chia sẻ", ADMIN_PRIVATE, "114|{0}|{1}|hủy", ask(SHARED_LIST, "Danh sách nào?"), ask(MEMBER, "Thu quyền của ai?")),
            of("tiendo", NHOM, "📊 Tiến độ nhóm", ADMIN_PRIVATE, "115"),
            of("guitiendo", NHOM, "Gửi tiến độ vào nhóm", ADMIN_PRIVATE, "115|gửi"),
            of("lsnhom", NHOM, "Lịch sử thay đổi", ADMIN_PRIVATE, "116|{0}", ask(HISTORY, "Xem mục nào?")),

            of("gio68", null, "🕒 Đổi giờ hẹn", SHARED, "sửa|1|{0} {1}", DAY_FIELD, TIME_FIELD),
            of("gio72", null, "🕒 Đổi giờ hẹn", SHARED, "sửa|2|{0} {1}", DAY_FIELD, TIME_FIELD),
            of("gio74", null, "🕒 Đổi giờ hẹn", SHARED, "sửa|2|{0}", TIME_FIELD));

    private PlannerActions() {
    }

    public static Optional<PlannerAction> find(String key) {
        return ALL.stream().filter(a -> a.key().equals(key)).findFirst();
    }

    /** Việc đổi giờ của bản xem trước, rỗng nếu chức năng đó không có giờ để đổi. */
    public static Optional<PlannerAction> retime(int feature) {
        return find("gio" + feature);
    }

    public static List<PlannerAction> in(PlannerArea area) {
        return ALL.stream().filter(a -> a.area() == area).toList();
    }

    private static PlannerAction of(String key, PlannerArea area, String label, String command, PlannerField... fields) {
        return of(key, area, label, MINE, command, fields);
    }

    private static PlannerAction of(String key, PlannerArea area, String label, Access access, String command, PlannerField... fields) {
        return new PlannerAction(key, area, label, command, access, List.of(fields));
    }

    private static PlannerField ask(PlannerAsk ask, String question) {
        return new PlannerField(ask, question, false, List.of());
    }

    private static PlannerField maybe(PlannerAsk ask, String question) {
        return new PlannerField(ask, question, true, List.of());
    }

    private static PlannerField choose(String question, String... pairs) {
        return choose(CHOICE, question, pairs);
    }

    private static PlannerField choose(PlannerAsk ask, String question, String... pairs) {
        return new PlannerField(ask, question, false, options(pairs));
    }

    private static List<PlannerOption> options(String... pairs) {
        return IntStream.range(0, pairs.length / 2).mapToObj(i -> new PlannerOption(pairs[2 * i], pairs[2 * i + 1])).toList();
    }
}
