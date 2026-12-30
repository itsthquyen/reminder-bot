package vn.botnhacviec.bankfeed.service;

/** Đọc tin báo của ngân hàng do điện thoại của người dùng chuyển tới. */
public interface PhoneInbox {

    enum Outcome {
        /** Đã nhận, kể cả khi tin không phải giao dịch. */
        ACCEPTED,
        /** Địa chỉ không đúng hoặc đã bị đổi. */
        REFUSED,
        TOO_LONG,
        TOO_MANY
    }

    Outcome receive(String token, String contentType, byte[] body);
}
