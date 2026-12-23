package vn.botnhacviec.aihelp.utils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static vn.botnhacviec.aihelp.constants.HardPhrasePatterns.*;

/** Che tên, số điện thoại, số tài khoản, link trước khi gửi ra ngoài; nhận về thì điền lại. */
public final class OutboundMasker {

    /**
     * @param hidden ký hiệu → chữ gốc
     */
    public record Masked(String text, Map<String, String> hidden) {

        /** Điền lại chữ gốc. Rỗng nếu còn ký hiệu lạ, tức là AI tự bịa thêm. */
        public String restore(String answer) {
            String out = answer;
            for (var e : hidden.entrySet()) out = out.replace(e.getKey(), e.getValue());
            return PLACEHOLDER.matcher(out).find() ? "" : out;
        }
    }

    private static final String NAME = "TEN";
    private static final String NUMBER = "SO";
    private static final String URL = "LINK";
    private static final String MAIL = "MAIL";

    private OutboundMasker() {
    }

    /** known là tên người bot đã biết, để che cả khi gõ chữ thường. */
    public static Masked mask(String text, List<String> known) {
        var hidden = new LinkedHashMap<String, String>();
        String s = hide(text, LINK, URL, hidden);
        s = hide(s, EMAIL, MAIL, hidden);
        s = hide(s, LONG_NUMBER, NUMBER, hidden);
        for (String name : known) if (!name.isBlank()) s = hide(s, named(name), NAME, hidden);
        return new Masked(hideNames(s, hidden), hidden);
    }

    private static String hide(String text, Pattern what, String kind, Map<String, String> hidden) {
        return what.matcher(text).replaceAll(m -> Matcher.quoteReplacement(token(m.group(), kind, hidden)));
    }

    /** Chữ đầu câu viết hoa chưa chắc là tên, nhưng che thừa thì an toàn hơn che thiếu. */
    private static String hideNames(String text, Map<String, String> hidden) {
        var out = new StringBuilder();
        Matcher name = CAPITAL_NAME.matcher(text);
        int from = 0;
        while (name.find()) {
            boolean inside = name.start() > 0 && text.charAt(name.start() - 1) == '[';
            out.append(text, from, name.start()).append(inside ? name.group() : token(name.group(), NAME, hidden));
            from = name.end();
        }
        return out.append(text.substring(from)).toString();
    }

    private static String token(String value, String kind, Map<String, String> hidden) {
        for (var e : hidden.entrySet()) if (e.getValue().equals(value)) return e.getKey();
        String token = "[" + kind + (hidden.keySet().stream().filter(k -> k.startsWith("[" + kind)).count() + 1) + "]";
        hidden.put(token, value);
        return token;
    }
}
