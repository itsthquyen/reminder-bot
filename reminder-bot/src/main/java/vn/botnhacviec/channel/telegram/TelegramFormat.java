package vn.botnhacviec.channel.telegram;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.channel.OutgoingMessage.Link;
import vn.botnhacviec.channel.OutgoingMessage.Moment;
import vn.botnhacviec.channel.OutgoingMessage.Table;
import vn.botnhacviec.channel.telegram.constants.TelegramFormatConstants;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Đổi bảng, mốc giờ, liên kết và nút sang dạng riêng của Telegram. */
public final class TelegramFormat {

    private TelegramFormat() {
    }

    /** Bảng dạng HTML của tin nhắn định dạng: dòng đầu là tên cột, cột số căn phải. */
    public static String html(String text, Table table) {
        var out = new StringBuilder();
        text.lines().forEach(line -> out.append("<p>").append(escape(line)).append("</p>"));
        out.append("<table striped>");
        row(out, "th", table.header());
        table.rows().forEach(r -> row(out, "td", r));
        return out.append("</table>").toString();
    }

    private static void row(StringBuilder out, String tag, List<String> cells) {
        out.append("<tr>");
        for (int i = 0; i < cells.size(); i++) {
            out.append('<').append(tag).append(i == 0 ? ">" : " align=\"right\">").append(escape(cells.get(i))).append("</").append(tag).append('>');
        }
        out.append("</tr>");
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    /** Mốc giờ và liên kết nằm trong chữ. Vị trí tính theo UTF-16, đúng như chuỗi của Java. */
    public static List<Map<String, Object>> entities(String text, OutgoingMessage message) {
        List<Map<String, Object>> out = new ArrayList<>(moments(text, message.moments()));
        int from = 0;
        for (Link link : message.links()) {
            int at = text.indexOf(link.shown(), from);
            if (at < 0 || link.shown().isEmpty()) continue;
            out.add(Map.of("type", "text_link", "offset", at, "length", link.shown().length(), "url", link.url()));
            from = at + link.shown().length();
        }
        return out;
    }

    /** Mốc giờ bấm vào thì hiện theo giờ máy người xem. */
    private static List<Map<String, Object>> moments(String text, List<Moment> moments) {
        List<Map<String, Object>> out = new ArrayList<>();
        int from = 0;
        for (Moment moment : moments) {
            int at = text.indexOf(moment.shown(), from);
            if (at < 0 || moment.shown().isEmpty()) continue;
            out.add(Map.of("type", "date_time", "offset", at, "length", moment.shown().length(), "unix_time", moment.at().getEpochSecond(),
                    "date_time_format", ""));
            from = at + moment.shown().length();
        }
        return out;
    }

    /** Các hàng nút. Nút mở web chỉ có khi trang chạy trên https; không có thì bỏ nút đó. */
    public static List<List<Map<String, Object>>> rows(OutgoingMessage message, String webBase) {
        return message.buttons().stream()
                .map(row -> row.stream().filter(b -> webBase != null || !b.data().startsWith(Button.WEB)).map(b -> button(b, webBase)).toList())
                .filter(row -> !row.isEmpty()).toList();
    }

    private static Map<String, Object> button(Button button, String webBase) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("text", button.label());
        if (button.data().startsWith(Button.WEB)) {
            String page = URLEncoder.encode(button.data().substring(Button.WEB.length()), StandardCharsets.UTF_8);
            out.put("web_app", Map.of("url", webBase + "/app/?go=" + page));
            return out;
        }
        if (button.data().startsWith(Button.COPY)) {
            out.put("copy_text", Map.of("text", button.data().substring(Button.COPY.length())));
            return out;
        }
        out.put("callback_data", button.data());
        if (TelegramFormatConstants.SAVE.matcher(button.label()).find()) out.put("style", TelegramFormatConstants.SUCCESS);
        else if (TelegramFormatConstants.DESTROY.matcher(button.label()).find()) out.put("style", TelegramFormatConstants.DANGER);
        return out;
    }
}
