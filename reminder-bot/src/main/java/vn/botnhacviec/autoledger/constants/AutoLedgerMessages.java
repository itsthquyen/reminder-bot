package vn.botnhacviec.autoledger.constants;

/** Câu chữ của bảng buổi tối và việc ghép khoản trùng. */
public final class AutoLedgerMessages {

    public static final String TITLE = "🧾 Hôm nay mình tự ghi %d khoản%s";
    public static final String TITLE_DAY = "🧾 Ngày %s mình tự ghi %d khoản%s";
    public static final String SPENT = " · chi %s";
    public static final String RECEIVED = " · thu %s";
    public static final String LINE = "\n%d. %s · %s%s · %s";
    public static final String PLUS = "+";
    public static final String INCOME = "Tiền vào";
    public static final String OF_FIXED = " · khoản cố định";
    public static final String OF_DAY = " · ngày %s";
    public static final String TWIN = "\n    ⚠️ có thể trùng với “%s” ngày %s";
    public static final String MORE = "\n… và %d khoản nữa, xem trên trang Thu chi.";
    public static final String MATCHED = "\n\n🔗 %d khoản bạn đã gõ khớp với tin ngân hàng, chỉ tính một lần.";
    public static final String HINT = "\n\nSai khoản nào thì bấm số khoản đó. Đúng hết thì không cần làm gì.";
    public static final String NOTHING = "🧾 Hôm nay mình chưa tự ghi khoản nào.";
    public static final String NOTHING_YET = "🧾 Mình chưa tự ghi khoản nào. Muốn bot tự ghi: nhắn “nối điện thoại” để nhận tin ngân hàng, hoặc “tiền nhà 3tr ngày 5 hằng tháng tự ghi”.";
    public static final String FINE_BUTTON = "✅ Đúng hết";
    public static final String FINE_DONE = "\n\n✅ Bạn đã xem.";

    public static final String DETAIL = "%s · %s%s\n%s · ngày %s%s";
    public static final String DETAIL_BANK = " · %s";
    public static final String CHANGE_BUTTON = "🏷️ Đổi nhóm";
    public static final String DROP_BUTTON = "🗑️ Bỏ khoản này";
    public static final String MOVED_BUTTON = "🔁 Chuyển giữa tài khoản của mình";
    public static final String MERGE_BUTTON = "🔗 Đúng là trùng, gộp lại";
    public static final String KEEP_BUTTON = "Không trùng";
    public static final String BACK_BUTTON = "⬅️ Quay lại";
    public static final String PICK = "🏷️ %s · %s\nChọn nhóm:";

    public static final String CHANGED = "Đã chuyển “%s” sang nhóm %s.";
    public static final String REMEMBERED = " Lần sau gặp lại mình xếp vào đó luôn.";
    public static final String DROPPED = "Đã bỏ “%s” · %s khỏi sổ.";
    public static final String MOVED = "Đã bỏ “%s” · %s khỏi sổ, vì chỉ là chuyển giữa hai tài khoản của bạn.";
    public static final String MERGED = "Đã gộp, giữ khoản “%s”.";
    public static final String KEPT = "Được, mình giữ cả hai khoản.";
    public static final String GONE = "Khoản này không còn trong sổ.";
    public static final String NO_NUMBER = "Bảng không có khoản số %d.";
    public static final String UNKNOWN_CATEGORY = "Mình chưa nhận ra nhóm “%s”. Các nhóm có sẵn: %s.";
    /** Gửi ngay sau khi người dùng gõ một khoản mà ngân hàng đã báo trước đó. */
    public static final String JOINED = "🔗 Khoản này trùng với %s · %s mình đã tự ghi từ tin %s, nên mình ghép lại, chỉ tính một lần.";
    public static final String SOME_BANK = "ngân hàng";
    public static final String NO_LABEL = "giao dịch %s";

    private AutoLedgerMessages() {
    }
}
