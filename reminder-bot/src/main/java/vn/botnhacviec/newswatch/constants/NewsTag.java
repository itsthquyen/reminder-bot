package vn.botnhacviec.newswatch.constants;

/** Kiểu tin. Người đọc bớt được từng kiểu. Tên nằm trong dữ liệu đã lưu nên không được đổi. */
public enum NewsTag {
    RELEASE("ra mắt"),
    MODEL("model mới"),
    DEAL("thâu tóm, gọi vốn"),
    SECURITY("rò rỉ, tấn công mạng"),
    INCIDENT("sự cố dịch vụ"),
    GUIDE("hướng dẫn, câu chuyện khách hàng"),
    CONFLICT("chiến sự, quân sự"),
    POWER("nhân sự, bầu cử, kỷ luật"),
    DIPLOMACY("ngoại giao, trừng phạt, thuế quan"),
    LAW("luật, chính sách, kiện tụng"),
    UNREST("biểu tình, tình trạng khẩn cấp"),
    CEREMONY("hội nghị, nghi lễ"),
    SOFT("phân tích, bài bên lề"),
    OTHER("tin khác");

    private final String shown;

    NewsTag(String shown) {
        this.shown = shown;
    }

    public String shown() {
        return shown;
    }
}
