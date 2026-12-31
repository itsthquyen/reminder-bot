package vn.botnhacviec.feature.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.user.dto.UserContext;

import java.util.Optional;

/** Nơi muốn nói thêm một câu sau khi người dùng vừa ghi xong một khoản thu chi. Mỗi lần ghi chỉ nơi đầu tiên có lời được nói. */
public interface EntrySavedListener {

    Optional<OutgoingMessage> afterSaved(UserContext context);
}
