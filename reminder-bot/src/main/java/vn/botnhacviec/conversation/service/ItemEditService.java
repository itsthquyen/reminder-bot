package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.user.domain.AppUser;

import java.util.Optional;

/** Chỉ nhớ ID theo tài khoản chat riêng. Không lưu nội dung hay giá trị đang sửa. */
public interface ItemEditService {

    Optional<OutgoingMessage> handle(AppUser user, Long account, String raw);

    OutgoingMessage selectItem(AppUser user, Long account, boolean isReminder, long id, boolean delete);
}
