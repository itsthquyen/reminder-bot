package vn.botnhacviec.bankfeed.utils;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.bankfeed.dto.PhoneNotice;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static vn.botnhacviec.bankfeed.constants.PhoneFeedConstants.*;

/** Mỗi ứng dụng chuyển tin gửi một kiểu: chữ thuần, JSON hoặc biểu mẫu web. Đọc được cả ba. */
public final class PhoneNoticeReader {

    private PhoneNoticeReader() {
    }

    public static PhoneNotice read(byte[] body, String contentType, ObjectMapper json) {
        String raw = new String(body, StandardCharsets.UTF_8).strip();
        if (raw.startsWith(MACRO_MARK)) return text(fromMacro(raw.substring(MACRO_MARK.length())));
        String type = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT);
        if (type.contains(FORM)) return text(form(raw));
        if (!raw.startsWith("{") && !raw.startsWith("[")) return text(raw);
        try {
            JsonNode root = json.readTree(raw);
            String amount = first(root, AMOUNT_FIELDS);
            List<String> values = new ArrayList<>();
            collect(root, values);
            return new PhoneNotice(String.join("\n", values), amount, first(root, MERCHANT_FIELDS));
        } catch (JacksonException e) {
            // Thông báo có dấu ngoặc kép hoặc xuống dòng làm hỏng JSON do ứng dụng ghép tay: đọc như chữ thuần
            return text(raw);
        }
    }

    /** Có ngân hàng để số tiền ở phần mở rộng của thông báo, có nơi thì không có phần đó: lấy bản đủ hơn, không ghép cả hai. */
    private static String fromMacro(String raw) {
        String filled = UNFILLED.matcher(raw).replaceAll("");
        int cut = filled.indexOf(EXPANDED_MARK);
        String head = (cut < 0 ? filled : filled.substring(0, cut)).strip();
        String expanded = cut < 0 ? "" : filled.substring(cut + EXPANDED_MARK.length()).strip();
        if (expanded.isEmpty()) return head;
        // Hai dòng đầu là tên ứng dụng và tiêu đề, còn lại là phần chữ ngắn
        var lines = head.lines().toList();
        String names = String.join("\n", lines.subList(0, Math.min(2, lines.size())));
        String brief = String.join("\n", lines.subList(Math.min(2, lines.size()), lines.size()));
        return expanded.length() > brief.length() ? names + "\n" + expanded : head;
    }

    private static PhoneNotice text(String text) {
        return new PhoneNotice(text, null, null);
    }

    private static String form(String raw) {
        List<String> values = new ArrayList<>();
        for (String pair : raw.split("&")) {
            String value = pair.substring(pair.indexOf('=') + 1);
            try {
                values.add(URLDecoder.decode(value, StandardCharsets.UTF_8));
            } catch (IllegalArgumentException e) {
                values.add(value);
            }
        }
        return String.join("\n", values);
    }

    private static String first(JsonNode root, List<String> names) {
        return names.stream().map(root::get).filter(n -> n != null && n.isValueNode() && !n.asString().isBlank())
                .map(JsonNode::asString).findFirst().orElse(null);
    }

    private static void collect(JsonNode node, List<String> out) {
        if (node.isValueNode()) {
            if (!node.isNull() && !node.asString().isBlank()) out.add(node.asString());
        } else node.forEach(child -> collect(child, out));
    }
}
