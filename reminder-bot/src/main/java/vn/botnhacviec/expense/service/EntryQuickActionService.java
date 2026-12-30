package vn.botnhacviec.expense.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.user.domain.AppUser;

import java.util.Optional;

/** Sửa nhanh khoản vừa ghi: nút dưới tin, hoặc sửa chính tin đã gửi. */
public interface EntryQuickActionService {

    /** Thêm nút Đổi nhóm và Hoàn tác vào tin báo đã ghi một khoản. Tin khác giữ nguyên. */
    OutgoingMessage withActions(OutgoingMessage reply, FinanceContext state);

    /** Người dùng bấm một nút entry:… . Trả về nội dung mới của tin đó. */
    OutgoingMessage press(long uid, String data);

    /** Người dùng sửa tin đã gửi. Rỗng khi không liên quan tới tiền hoặc không đổi gì. */
    Optional<OutgoingMessage> edited(AppUser user, long account, long nativeId, String text);
}
