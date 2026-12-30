package vn.botnhacviec.expense.constants;

/** Chữ trên nút dưới khoản vừa ghi và câu trả lời khi bấm. Chỗ %s được điền bằng formatted(). */
public final class EntryQuickActionMessages {

    public static final String CHANGE_CATEGORY = "🏷️ Đổi nhóm";
    public static final String UNDO_LABEL = "↩️ Hoàn tác";
    public static final String MORE_CATEGORIES = "Nhóm khác…";
    public static final String BACK = "⬅️ Quay lại";

    public static final String PICK_CATEGORY = "🏷️ %s · %s\nChọn nhóm cho khoản này:";
    public static final String CATEGORY_CHANGED = "Đã chuyển %s · %s sang nhóm %s.";
    public static final String CATEGORY_REMEMBERED = "\nLần sau “%s” mình xếp vào %s luôn.";
    public static final String UNDONE = "↩️ Đã bỏ khoản %s · %s khỏi sổ.";
    public static final String GONE = "Khoản này đã thay đổi hoặc không còn. Mình chưa đổi gì.";
    public static final String LINKED = "Khoản này đã tách, hoàn tiền hoặc gắn với hóa đơn nên không sửa bằng cách này được. Mình chưa đổi gì.";

    // Sửa tin đã gửi
    public static final String EDITED = "✏️ Bạn vừa sửa tin, mình đã sửa khoản #%s theo:\n%s · %s\n→ %s · %s%s";
    public static final String EDITED_DAY = " · ngày %s";
    public static final String EDIT_NOT_FOUND = "Bạn vừa sửa một tin, nhưng tin đó chưa thành khoản nào trong sổ hoặc đã quá 7 ngày. "
            + "Mình chưa đổi gì. Muốn ghi thì nhắn lại câu đó.";
    public static final String EDIT_UNCLEAR = "Bạn vừa sửa tin của khoản #%s, nhưng mình chưa đọc được một số tiền rõ ràng cùng loại thu hoặc chi. "
            + "Khoản này vẫn là %s · %s.";

    private EntryQuickActionMessages() {
    }
}
