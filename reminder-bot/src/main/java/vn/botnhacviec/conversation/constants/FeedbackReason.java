package vn.botnhacviec.conversation.constants;

public enum FeedbackReason {
    UNIT("Thiếu đơn vị tiền"), DIRECTION("Chưa rõ thu hay chi"), WHO("Chưa rõ trả cho ai"),
    UNCLEAR("Chưa hiểu yêu cầu"), DUPLICATE("Cần kiểm tra khoản lặp");
    private final String label;
    FeedbackReason(String label) { this.label=label; }

    public String label() { return label; }
}
