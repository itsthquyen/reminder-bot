package vn.botnhacviec.voicereply.service;

import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.voicereply.domain.VoiceSetting;

import java.util.List;
import java.util.function.Consumer;

/** Gửi kèm bản đọc thành tiếng của câu trả lời, theo lựa chọn của từng người. */
public interface VoiceReplyService {

    VoiceSetting setting(long userId);

    void change(long userId, Consumer<VoiceSetting> change);

    /** Bot đã đọc được thành tiếng chưa; chưa thì vẫn nhắn chữ. */
    boolean ready();

    /** Sau khi trả lời xong. spoken: người dùng vừa nói bằng tin thoại. */
    void afterReply(UserContext context, ChannelAdapter adapter, String chatId, List<String> replies, boolean spoken);

    /** Câu trả lời gần nhất, rỗng nếu chưa có. */
    String last(long accountId);
}
