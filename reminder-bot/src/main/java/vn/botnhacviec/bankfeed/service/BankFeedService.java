package vn.botnhacviec.bankfeed.service;

import vn.botnhacviec.bankfeed.constants.FeedChannel;
import vn.botnhacviec.bankfeed.domain.BankFeedConnection;
import vn.botnhacviec.bankfeed.domain.BankFeedEvent;
import vn.botnhacviec.bankfeed.dto.NewConnection;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Các nơi báo giao dịch ngân hàng đang nối, và việc duyệt từng giao dịch. Việc nhận tin nằm ở BankIntakeService. */
public interface BankFeedService {

    /** Chủ bot có bật đường SePay không. */
    boolean enabled();

    /** Chủ bot có cho nhận tin từ điện thoại không. */
    boolean phoneEnabled();

    /** Tạo địa chỉ nhận tin. Địa chỉ cũ chưa từng nhận tin nào thì bỏ. */
    NewConnection connect(long userId, String bank, FeedChannel channel);

    /** Địa chỉ điện thoại cũ ngừng dùng được. Trả về số địa chỉ đã bỏ. */
    int revokePhones(long userId);

    List<BankFeedConnection> connections(long userId);

    void change(BankFeedConnection connection, Consumer<BankFeedConnection> change);

    /** Địa chỉ đầy đủ mà điện thoại gửi tin tới. */
    String phoneAddress(String token);

    /** Nối nào ứng với địa chỉ nhận tin này. */
    Optional<BankFeedConnection> byToken(String token);

    Optional<BankFeedEvent> event(long userId, long id);

    /** Chờ duyệt, mới nhất trước. */
    List<BankFeedEvent> pending(long userId);

    BankFeedConnection connection(BankFeedEvent event);

    /** Nhóm chi gợi ý, null nếu chưa rõ. */
    String category(long userId, BankFeedEvent event);

    /** Ghi vào sổ thu chi. amount có thể nhỏ hơn giao dịch khi chia đôi. */
    void accept(long userId, BankFeedEvent event, long amount, String label, String category);

    void changeEvent(BankFeedEvent event, Consumer<BankFeedEvent> change);
}
