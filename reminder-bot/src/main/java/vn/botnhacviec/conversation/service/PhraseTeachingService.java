package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.user.domain.AppUser;

import java.util.Optional;

/** Học ví dụ riêng tư, không thực thi lệnh, không thay thế đệ quy. */
public interface PhraseTeachingService {

    /** Khớp cả câu trước, rồi khớp mẫu có tiền tố dài nhất. */
    Optional<String> expand(Long uid, String text);

    OutgoingMessage offer(Long uid, Long account, String text, OutgoingMessage fallback);

    /** Câu vừa không hiểu, chỉ lấy được một lần bằng đúng nút của người gửi. */
    Optional<String> unclear(Long uid, Long account, String data);

    String start(Long uid, Long account, String data);

    Optional<OutgoingMessage> control(AppUser user, Long account, String text);

    /** Người dùng gõ chữ đồng ý hoặc hủy thay vì bấm nút. */
    Optional<String> answer(Long uid, Long account, String text);

    String press(Long uid, Long account, String data);

    void clear(Long account);

    void expire();
}
