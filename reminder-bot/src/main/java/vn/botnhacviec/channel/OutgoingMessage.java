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
 * @param links   các đoạn trong {@code text} bấm vào thì mở một trang, theo thứ tự xuất hiện
 */
public record OutgoingMessage(String text, List<List<Button>> buttons, String dashboardLink, Table table, List<Moment> moments, List<Link> links) {

    public OutgoingMessage(String text, List<List<Button>> buttons, String dashboardLink) {
        this(text, buttons, dashboardLink, null, List.of(), List.of());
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
        /** Tiền tố của nút bấm vào thì chép phần chữ đi sau, để dán sang ứng dụng khác. */
        public static final String COPY = "copy:";

        /** Nút chạy ngay trên máy người dùng, bấm vào bot không nhận được gì. */
        public boolean local() {
            return data.startsWith(WEB) || data.startsWith(COPY);
        }
    }

    /** rows: cột đầu là tên, các cột sau là số. */
    public record Table(List<String> header, List<List<String>> rows) {
    }

    /** shown là đoạn chữ trong tin đang ghi mốc giờ này. */
    public record Moment(String shown, Instant at) {
    }

    /** shown là đoạn chữ trong tin bấm vào thì mở trang này. */
    public record Link(String shown, String url) {
    }

    public OutgoingMessage withTable(Table shown) {
        return new OutgoingMessage(text, buttons, dashboardLink, shown, moments, links);
    }

    public OutgoingMessage withMoments(List<Moment> marked) {
        return new OutgoingMessage(text, buttons, dashboardLink, table, marked, links);
    }

    public OutgoingMessage withLinks(List<Link> marked) {
        return new OutgoingMessage(text, buttons, dashboardLink, table, moments, marked);
    }

    /** Nội dung cho kênh chỉ có chữ thuần: địa chỉ trang nằm ngay dưới dòng có liên kết. */
    public String plainText() {
        var out = new StringBuilder(text);
        int from = 0;
        for (Link link : links) {
            int at = out.indexOf(link.shown(), from);
            if (at < 0) continue;
            int end = out.indexOf("\n", at + link.shown().length());
            if (end < 0) end = out.length();
            out.insert(end, "\n" + link.url());
            from = end + 1 + link.url().length();
        }
        return out.toString();
    }

    public OutgoingMessage {
        buttons = buttons == null ? List.of() : List.copyOf(buttons.stream().map(List::copyOf).toList());
        moments = moments == null ? List.of() : List.copyOf(moments);
        links = links == null ? List.of() : List.copyOf(links);
    }

    public static OutgoingMessage of(String text) {
        return new OutgoingMessage(text, List.of());
    }
}
