package vn.botnhacviec.channel;

import vn.botnhacviec.channel.constants.OutgoingMessageMessages;

import java.util.List;

/**
 * Tin nhắn gửi đi, dạng chung. Mỗi adapter tự chuyển {@code buttons} sang kiểu nút của nền tảng
 * (Telegram: inline keyboard; Messenger: quick replies; nền tảng không có nút: gửi chữ hướng dẫn).
 *
 * @param text    nội dung (chữ thuần, không Markdown)
 * @param buttons các hàng nút; mỗi hàng là một danh sách nút
 */
public record OutgoingMessage(String text, List<List<Button>> buttons, String dashboardLink) {

    public OutgoingMessage(String text, List<List<Button>> buttons) {
        this(text, buttons, null);
    }

    public static OutgoingMessage login(String link) {
        return new OutgoingMessage(OutgoingMessageMessages.MO_DASHBOARD_LINK_DUNG_1.formatted(link), List.of(), link);
    }

    public record Button(String label, String data) {
    }

    public OutgoingMessage {
        buttons = buttons == null ? List.of() : List.copyOf(buttons.stream().map(List::copyOf).toList());
    }

    public static OutgoingMessage of(String text) {
        return new OutgoingMessage(text, List.of());
    }
}
