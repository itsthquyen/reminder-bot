package vn.botnhacviec.usualentry.dto;

/**
 * Một khoản ghi lại được bằng một lần bấm.
 *
 * @param id   khoản mẫu trong sổ; nút chỉ mang mã này, không mang tên khoản
 * @param text câu sẽ ghi, cũng là chữ trên nút, ví dụ “cà phê 25k”
 */
public record QuickEntry(long id, String text) {
}
