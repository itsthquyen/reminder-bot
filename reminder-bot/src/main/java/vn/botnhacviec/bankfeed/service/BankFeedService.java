package vn.botnhacviec.bankfeed.service;

import vn.botnhacviec.bankfeed.domain.BankFeedConnection;
import vn.botnhacviec.bankfeed.domain.BankFeedEvent;
import vn.botnhacviec.bankfeed.dto.NewConnection;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Nhận giao dịch ngân hàng thành khoản chờ duyệt. Không bao giờ tự ghi vào sổ. */
public interface BankFeedService {

    boolean enabled();

    NewConnection connect(long userId, String bank);

    List<BankFeedConnection> connections(long userId);

    void change(BankFeedConnection connection, Consumer<BankFeedConnection> change);

    /** Nối nào ứng với địa chỉ nhận tin này. */
    Optional<BankFeedConnection> byToken(String token);

    /** Trả về true nếu là giao dịch mới; tin gửi lại lần hai thì bỏ qua. */
    boolean receive(BankFeedConnection connection, String providerEventId, long amount, boolean outgoing, String content, LocalDate day);

    Optional<BankFeedEvent> event(long userId, long id);

    /** Chờ duyệt, mới nhất trước. */
    List<BankFeedEvent> pending(long userId);

    BankFeedConnection connection(BankFeedEvent event);

    /** Nhóm chi gợi ý, null nếu chưa rõ. */
    String category(long userId, BankFeedEvent event);

    /** Ghi vào sổ thu chi. amount có thể nhỏ hơn giao dịch khi chia đôi. */
    void accept(long userId, BankFeedEvent event, long amount, String label, String category);

    void changeEvent(BankFeedEvent event, Consumer<BankFeedEvent> change);

    /** Sáng ra báo gộp các giao dịch ban đêm. */
    int tellNight();
}
