package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.ButtonPress;
import vn.botnhacviec.channel.IncomingMessage;

import java.util.Optional;
/** Đưa lượt bấm nút tới đúng nhóm xử lý. */
public interface ButtonRouterService {

    /** @return câu lệnh cần chạy lại từ đầu như người dùng tự gõ (nút menu), rỗng nếu đã xử lý xong */
    Optional<IncomingMessage> press(ButtonPress press);
}
