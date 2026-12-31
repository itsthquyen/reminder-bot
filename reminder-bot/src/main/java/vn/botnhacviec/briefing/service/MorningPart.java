package vn.botnhacviec.briefing.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.user.domain.AppUser;

import java.time.Instant;
import java.util.Optional;

/** Nơi góp một phần vào tin buổi sáng thay vì gửi một tin riêng cùng giờ. */
public interface MorningPart {

    /** Người này đã tự chọn theo dõi tin, nên bỏ mục tin nóng chung. */
    boolean replacesNews(long userId);

    /** Phần của sáng nay, đã giữ chỗ để không nơi nào gửi lần nữa. Rỗng khi không có gì. */
    Optional<Held> hold(AppUser user, Instant now);

    /**
     * Phần đang giữ chỗ. Người gửi phải gọi một trong hai việc sau.
     *
     * @param onSent   đã gửi được
     * @param onFailed không gửi được: trả lại để nơi góp tự gửi sau
     */
    record Held(OutgoingMessage message, Runnable onSent, Runnable onFailed) {
    }
}
