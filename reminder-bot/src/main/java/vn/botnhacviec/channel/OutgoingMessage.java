package vn.botnhacviec.channel;

import vn.botnhacviec.channel.constants.OutgoingMessageMessages;

import java.time.Instant;
import java.util.List;

/**
 * Tin nhắn gửi đi, dạng chung. Mỗi adapter tự chuyển {@code buttons} sang kiểu nút của nền tảng
 * (Telegram: inline keyboard; Messenger: quick replies; nền tảng không có nút: gửi chữ hướng dẫn).
 *
 * @param text    nội dung (chữ thuần, không Markdown)
 * @param buttons các hàng nút; mỗi hàng là một danh sách nút
 * @param table   bảng để nền tảng nào hiện được thì hiện; {@code text} luôn đủ ý khi không có bảng
 * @param moments các mốc giờ nằm trong {@code text}, để người ở múi giờ khác bấm xem giờ của mình
 */
public record OutgoingMessage(String text, List<List<Button>> buttons, String dashboardLink, Table table, List<Moment> moments) {

    public OutgoingMessage(String text, List<List<Button>> buttons, String dashboardLink) {
        this(text, buttons, dashboardLink, null, List.of());
    }

    public OutgoingMessage(String text, List<List<Button>> buttons) {
        this(text, buttons, null);
    }

    public static OutgoingMessage login(String link) {
        return new OutgoingMessage(OutgoingMessageMessages.MO_DASHBOARD_LINK_DUNG_1.formatted(link), List.of(), link);
    }

    public record Button(String label, String data) {
        /** Tiền tố của nút mở một trang web của bot, ví dụ web:/finance. */
        public static final String WEB = "web:";
    }

    /** rows: cột đầu là tên, các cột sau là số. */
    public record Table(List<String> header, List<List<String>> rows) {
    }

    /** shown là đoạn chữ trong tin đang ghi mốc giờ này. */
    public record Moment(String shown, Instant at) {
    }

    public OutgoingMessage withTable(Table shown) {
        return new OutgoingMessage(text, buttons, dashboardLink, shown, moments);
    }

    public OutgoingMessage withMoments(List<Moment> marked) {
        return new OutgoingMessage(text, buttons, dashboardLink, table, marked);
    }

    public OutgoingMessage {
        buttons = buttons == null ? List.of() : List.copyOf(buttons.stream().map(List::copyOf).toList());
        moments = moments == null ? List.of() : List.copyOf(moments);
    }

    public static OutgoingMessage of(String text) {
        return new OutgoingMessage(text, List.of());
    }
}
