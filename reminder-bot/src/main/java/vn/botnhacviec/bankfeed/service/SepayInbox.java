package vn.botnhacviec.bankfeed.service;

/** Kiểm chữ ký rồi đọc tin SePay gửi tới. */
public interface SepayInbox {

    enum Outcome {
        ACCEPTED,
        /** Sai địa chỉ, sai chữ ký hoặc tin quá cũ. */
        REFUSED,
        UNREADABLE
    }

    Outcome receive(String token, String signature, String timestamp, byte[] body);
}
