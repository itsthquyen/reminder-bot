package vn.botnhacviec.conversation.service;

import java.time.LocalDate;

/** Aggregate reasons only. No message content, amount, prompt or display name. */
public interface ConversationFeedbackService {

    enum Reason {
        UNIT("Thiếu đơn vị tiền"), DIRECTION("Chưa rõ thu hay chi"), WHO("Chưa rõ trả cho ai"),
        UNCLEAR("Chưa hiểu yêu cầu"), DUPLICATE("Cần kiểm tra khoản lặp");
        private final String label;
        Reason(String label) { this.label=label; }

        public String label() { return label; }
    }

    record Count(String label,long total) {}

    void record(long uid,LocalDate date,Reason reason);

    String describe(long uid,LocalDate date);
}
