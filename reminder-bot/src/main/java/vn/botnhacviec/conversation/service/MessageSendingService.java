package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.OutgoingMessage;

import java.util.Optional;

/**
 * Gửi tin qua adapter. Nếu nền tảng không có nút bấm (Zalo), đổi nút thành danh sách số
 * "1 = Xong · 2 = +10 phút…" và lưu lại để hiểu khi người dùng trả lời số.
 */
public interface MessageSendingService {

    /**
     * @param accountId tài khoản nhận (cần để lưu lựa chọn số); null khi gửi vào nhóm
     */
    void send(ChannelAdapter adapter, String chatId, Long accountId, OutgoingMessage m);

    void clearChoices(Long accountId);

    Optional<String> resolveChoice(Long accountId, String text);
}
