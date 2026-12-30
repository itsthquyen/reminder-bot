package vn.botnhacviec.bankfeed.service;

import vn.botnhacviec.bankfeed.domain.BankFeedConnection;
import vn.botnhacviec.bankfeed.dto.BankTransaction;

/**
 * Nhận từng giao dịch vừa được báo. Mặc định hỏi trước khi ghi; người nào bật tự ghi thì bot ghi luôn những khoản đã rõ
 * và chỉ hỏi về khoản chưa rõ.
 */
public interface BankIntakeService {

    /** Trả về true nếu là giao dịch mới; tin báo lần hai thì bỏ qua. */
    boolean receive(BankFeedConnection connection, BankTransaction transaction);

    /** Hỏi về các giao dịch đang chờ, trừ ban đêm. Trả về số tin đã gửi. */
    int tellWaiting();
}
