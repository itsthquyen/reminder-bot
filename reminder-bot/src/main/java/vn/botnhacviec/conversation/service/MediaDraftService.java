package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.user.domain.AppUser;

/** Câu đọc được từ giọng nói hoặc ảnh: luôn làm bản nháp và chờ người dùng đồng ý. */
public interface MediaDraftService {

    OutgoingMessage recognized(AppUser user, long account, boolean voice, String raw, String direction);
}
