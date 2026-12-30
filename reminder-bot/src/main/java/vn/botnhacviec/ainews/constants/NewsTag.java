package vn.botnhacviec.ainews.constants;

/** Kiểu tin. Người đọc bớt được từng kiểu. Tên nằm trong dữ liệu đã lưu nên không được đổi. */
public enum NewsTag {
    RELEASE("ra mắt"),
    MODEL("model mới"),
    POLICY("luật, kiện tụng, an toàn"),
    DEAL("thâu tóm, gọi vốn"),
    INCIDENT("sự cố dịch vụ"),
    GUIDE("hướng dẫn, câu chuyện khách hàng"),
    OTHER("tin khác");

    private final String shown;

    NewsTag(String shown) {
        this.shown = shown;
    }

    public String shown() {
        return shown;
    }
}
