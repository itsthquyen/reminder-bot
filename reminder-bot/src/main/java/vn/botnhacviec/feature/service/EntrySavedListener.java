package vn.botnhacviec.feature.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.user.domain.AppUser;

import java.util.Optional;

/** Nơi muốn nói thêm một câu sau khi người dùng vừa ghi xong một khoản thu chi. */
public interface EntrySavedListener {

    Optional<OutgoingMessage> afterSaved(AppUser user);
}
