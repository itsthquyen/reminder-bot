package vn.botnhacviec.expense.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.user.domain.AppUser;
import java.util.Optional;

/** Xem trước các khoản đọc được từ ảnh hoặc giọng nói. */
public interface ReceiptPreviewService {

    Optional<OutgoingMessage> mediaPreview(AppUser user, long account, String text, boolean voice, String direction);
}
