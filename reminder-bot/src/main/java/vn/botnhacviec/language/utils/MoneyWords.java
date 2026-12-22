package vn.botnhacviec.language.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Đọc số tiền viết bằng chữ, viết rời và tiếng lóng: "ba lăm nghìn", "1 triệu 2 trăm 35 nghìn", "củ hai", "trăm rưỡi".
 * Kết quả thay bằng số đồng đầy đủ để biên nhận luôn hiện con số cụ thể. Từ còn tranh cãi (xị, cành) không tự đổi.
 */
public final class MoneyWords {
    private MoneyWords() {}
    private static final List<String> DIGITS = List.of("không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín");
    private static final Pattern WORD = Pattern.compile("\\S+");
    private static final Pattern CONTEXT = Pattern.compile("\\b(?:an|uong|mua|ban|chi|thu|tra|vay|muon|thieu|no|luong|thuong|nhan|taxi|ca phe|cf|xang|grab|tieu|xai|phi|com|bun|pho|banh|doi|sua|nham|het|ton|mat|gia"
            + "|dong|tien|cho|nhau|di cho|coc|chuyen khoan|ck|lai|hoan|sieu thi|bim|thuoc|ung|gop|nap|bieu|mung|duoc|khach)\\b");

    private record Token(int start, int end, String word) {}
    private record Read(long value, int next, boolean plain) {}

    public static String expand(String text) {
        String f = ChatLanguage.fold(text);
        // Phép tính và câu "chỉ cho tôi…" không phải tiền
        // Cả câu chỉ là một số tiền: "5 củ rưỡi", "năm triệu rưỡi nhé"
        if (!CONTEXT.matcher(f).find()) {
            String alone = expand("chi " + text).replaceFirst("^chi ", "");
            if (alone.matches("(?iuU)\\d+đ(?: (?:nhé|nha|thôi|cơ|chứ|ạ|đi))*")) return alone;
        }
        if (!CONTEXT.matcher(f).find() || TextNormalizer.lower(text).matches("(?U)^chỉ (?!tiêu|chi).*|.*\\b(?:cộng với|trừ đi|nhân với|chia cho|bằng mấy)\\b.*")) return text;
        var tokens = new ArrayList<Token>();
        var m = WORD.matcher(text);
        while (m.find()) {
            String raw = m.group();
            int cut = raw.length();
            while (cut > 1 && ",.;:!?)".indexOf(raw.charAt(cut - 1)) >= 0) cut--;
            tokens.add(new Token(m.start(), m.start() + cut, TextNormalizer.lower(raw.substring(0, cut))));
        }
        boolean hasAmount = Pattern.compile("\\d(?:k|tr|đ|₫)|\\d (?:k|đ|đồng|nghìn|ngàn|triệu)\\b").matcher(text).find();
        var out = new StringBuilder();
        int from = 0, i = 0;
        while (i < tokens.size()) {
            Read read = amount(tokens, i, hasAmount);
            if (read == null) { i++; continue; }
            var first = tokens.get(i);
            var last = tokens.get(read.next() - 1);
            int next = read.next();
            int end = last.end();
            if (next < tokens.size() && tokens.get(next).word().matches("đồng|đ")) { end = tokens.get(next).end(); next++; }
            if (!read.plain()) {
                out.append(text, from, first.start()).append(read.value()).append("đ");
                from = end;
            }
            i = next;
        }
        return out.append(text.substring(from)).toString();
    }

    private static String word(List<Token> t, int i) { return i < t.size() ? t.get(i).word() : ""; }

    private static long scale(String unit) {
        return switch (unit) {
            case "nghìn", "ngàn", "ngìn", "nghin", "ngan", "k" -> 1_000L;
            case "triệu", "trieu", "tr", "củ", "chẹo" -> 1_000_000L;
            case "tỷ", "tỉ", "tỏi" -> 1_000_000_000L;
            case "lít", "lốp", "sọi" -> 100_000L;
            default -> 0L;
        };
    }

    private static boolean half(String word) { return word.equals("rưỡi") || word.equals("rưởi") || word.equals("ruoi"); }

    /** Số 1–999, trả về {giá trị, vị trí kế, có chữ trăm không}. */
    private static int[] small(List<Token> t, int i) {
        String w = word(t, i);
        int hundreds = 0, at = i;
        boolean sawHundred = false;
        int lead = w.matches("\\d{1,3}") ? Integer.parseInt(w) : DIGITS.indexOf(w);
        if (word(t, i + 1).matches("trăm|tram") && lead >= 0 && (lead <= 9 || w.matches("\\d{2}") && !half(w))) {
            hundreds = lead;
            at = i + 2;
            sawHundred = true;
            w = word(t, at);
            if (w.matches("linh|lẻ")) {
                int d = digit(word(t, at + 1));
                return d > 0 ? new int[]{hundreds * 100 + d, at + 2, 1} : new int[]{hundreds * 100, at, 1};
            }
        } else if (lead < 0 && !w.equals("mười")) return null;
        int rest = 0, next = at;
        String second = word(t, at + 1);
        if (w.matches("\\d{1,3}")) { rest = Integer.parseInt(w); next = at + 1; if (second.matches("chục|chuc|mươi")) { rest *= 10; next++; } }
        else if (w.equals("mười")) {
            int d = digit(second);
            rest = 10 + Math.max(d, 0);
            next = at + (d > 0 ? 2 : 1);
        } else if (DIGITS.indexOf(w) >= 0) {
            int d = DIGITS.indexOf(w);
            if (second.matches("mươi|chục")) {
                int unit = second.equals("mươi") ? digit(word(t, at + 2)) : 0;
                rest = d * 10 + Math.max(unit, 0);
                next = at + (unit > 0 ? 3 : 2);
            } else if (second.matches("mốt|tư|lăm|nhăm")) { rest = d * 10 + digit(second); next = at + 2; }
            else { rest = d; next = at + 1; }
        }
        if (sawHundred && rest > 0 && rest < 10 && next == at + 1) {
            // "một trăm hai" không đơn vị = 120; có đơn vị phía sau vẫn đọc là 120 nghìn
            rest *= 10;
        }
        int value = hundreds * 100 + rest;
        return value > 0 && (value < 1000 || sawHundred) ? new int[]{value, next, sawHundred ? 1 : 0} : value == 0 && w.equals("không") ? new int[]{0, next, 0} : null;
    }

    private static int digit(String w) {
        return switch (w) { case "mốt" -> 1; case "tư" -> 4; case "lăm", "nhăm" -> 5; default -> DIGITS.indexOf(w); };
    }

    private static Read amount(List<Token> t, int i, boolean hasAmount) {
        String w = word(t, i);
        String prev = i > 0 ? word(t, i - 1) : "";
        boolean end;
        // "nửa triệu"
        if (w.equals("nửa") && scale(word(t, i + 1)) >= 1_000_000L) return new Read(scale(word(t, i + 1)) / 2, i + 2, false);
        // "củ hai", "củ rưỡi", "trăm hai", "trăm rưỡi" = một đơn vị cộng thêm
        if (w.matches("củ|triệu") && !prev.matches(".*\\d") && DIGITS.indexOf(prev) < 0) {
            String n = word(t, i + 1);
            if (half(n)) return new Read(1_500_000, i + 2, false);
            if (digit(n) > 0 && last(t, i + 2)) return new Read(1_000_000 + digit(n) * 100_000L, i + 2, false);
            return null;
        }
        if (w.equals("trăm") && !hasAmount) {
            String n = word(t, i + 1);
            int next = i + 2;
            long add = half(n) ? 50 : digit(n) > 0 ? digit(n) * 10L : -1;
            if (add < 0) return null;
            if (scale(word(t, next)) == 1_000) return new Read((100 + add) * 1_000, next + 1, false);
            return last(t, next) ? new Read((100 + add) * 1_000, next, false) : null;
        }
        // "1tr rưỡi"
        if (w.matches("\\d{1,3}(?:tr|triệu)") && half(word(t, i + 1))) return new Read(Long.parseLong(w.replaceAll("\\D", "")) * 1_000_000 + 500_000, i + 2, false);
        int[] group = small(t, i);
        if (group == null) return null;
        long total = 0;
        int at = group[1];
        boolean words = !w.matches("\\d{1,3}"), split = group[2] == 1;
        String unit = word(t, at);
        long size = scale(unit);
        if (size == 100_000L) {
            // "2 lít sữa" là dung tích. Chỉ hiểu là tiền khi có rưỡi, hoặc đứng cuối sau từ chỉ chi tiêu.
            if (hasAmount) return null;
            if (half(word(t, at + 1))) return new Read(group[0] * size + size / 2, at + 2, false);
            return last(t, at + 1) && prev.matches("hết|tốn|mất|toi|giá|tầm|khoảng") ? new Read(group[0] * size, at + 1, false) : null;
        }
        if (size == 0) {
            if (hasAmount || !last(t, half(unit) ? at + 1 : at)) return null;
            boolean tens = word(t, i + 1).equals("chục");
            // "hai trăm", "ba trăm rưỡi", "tám chục" ở cuối câu tiền
            if (group[2] == 1) return new Read(group[0] * 1_000L + (half(unit) ? 50_000 : 0), half(unit) ? at + 1 : at, false);
            return tens ? new Read(group[0] * 1_000L, at, false) : null;
        }
        while (true) {
            total += group[0] * size;
            at++;
            String after = word(t, at);
            if (half(after)) { total += size == 1_000 ? 500 : size / 2; at++; split = true; break; }
            int[] more = size > 1_000 ? small(t, at) : null;
            if (more == null) break;
            long smaller = scale(word(t, more[1]));
            if (smaller > 0 && smaller < size && smaller != 100_000L) { group = more; at = more[1]; size = smaller; split = true; continue; }
            // "7 triệu 490", "1 củ 2", "một triệu hai"
            if (!last(t, more[1]) && !unit.equals("củ")) break;
            boolean oneDigit = more[0] < 10;
            if (size == 1_000_000L) total += more[0] * (oneDigit ? 100_000L : more[0] < 100 ? 10_000L : 1_000L);
            else if (size == 1_000_000_000L) total += more[0] * (oneDigit ? 100_000_000L : more[0] < 100 ? 10_000_000L : 1_000_000L);
            at = more[1];
            split = true;
            break;
        }
        boolean slang = unit.matches("củ|chẹo|tỏi");
        return total <= 0 ? null : new Read(total, at, !words && !split && !slang);
    }

    /** Hết câu, hoặc chỉ còn tiếng đệm. */
    private static boolean last(List<Token> t, int i) {
        for (int k = i; k < t.size(); k++)
            if (!t.get(k).word().matches("nhé|nha|nhe|nghen|hà|ạ|thôi|rồi|r|đồng|đó|luôn|nè|chứ|cơ|hen|đấy|mới|đúng|tiền")) return false;
        return true;
    }
}
