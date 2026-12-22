package vn.botnhacviec.note.constants;

/** Mẫu câu AnthropicClaudeClient dùng để nhận ý. Biên dịch sẵn một lần. */
public final class AnthropicClaudeClientPatterns {

    public static final String IMAGE_PROMPT = """
            Đây là ảnh người dùng lưu làm ghi chú cá nhân để sau này tìm lại.%s
            Hãy viết bằng tiếng Việt, chữ thuần (không Markdown), tối đa khoảng 1200 ký tự:
            - Dòng đầu: tiêu đề ngắn cho biết ảnh là gì (vd "Hóa đơn tiền điện tháng 11/2026", "Căn cước công dân").
            - Sau đó: chép lại các chữ, số, ngày tháng, số tiền, tên, địa chỉ quan trọng đọc được trong ảnh.
            - Cuối cùng: một câu mô tả nội dung ảnh nếu ảnh không có chữ.
            Chỉ ghi những gì thấy trong ảnh, không đoán.""";

    private AnthropicClaudeClientPatterns() {
    }
}
