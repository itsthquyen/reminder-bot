package vn.botnhacviec.language.utils;

import vn.botnhacviec.language.constants.NumberWords;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.language.constants.MoneyWordsMessages;
import vn.botnhacviec.language.constants.MoneyWordsPatterns;

import java.util.ArrayList;
import java.util.List;

/**
 * Đọc số tiền viết bằng chữ, viết rời và tiếng lóng: "ba lăm nghìn", "1 triệu 2 trăm 35 nghìn", "củ hai", "trăm rưỡi".
 * Kết quả thay bằng số đồng đầy đủ để biên nhận luôn hiện con số cụ thể. Từ còn tranh cãi (xị, cành) không tự đổi.
 */
public final class MoneyWords {
    private MoneyWords() {}
    private static final List<String> DIGITS = List.of(MoneyWordsMessages.KHONG, MoneyWordsMessages.MOT, "hai", "ba",
            MoneyWordsMessages.BON, MoneyWordsMessages.NAM, MoneyWordsMessages.SAU, MoneyWordsMessages.BAY, MoneyWordsMessages.TAM,
            MoneyWordsMessages.CHIN);

    private record Token(int start, int end, String word) {}
    private record Read(long value, int next, boolean plain) {}

    public static String expand(String text) {
        String f = ChatLanguage.fold(text);
        // Phép tính và câu "chỉ cho tôi…" không phải tiền
        // Cả câu chỉ là một số tiền: "5 củ rưỡi", "năm triệu rưỡi nhé"
        if (!MoneyWordsPatterns.CONTEXT.matcher(f).find()) {
            String alone = MoneyWordsPatterns.CHI.matcher(expand("chi " + text)).replaceFirst("");
            if (MoneyWordsPatterns.NHE_NHA_THOI_CO.matcher(alone).matches()) return alone;
        }
        if (!MoneyWordsPatterns.CONTEXT.matcher(f).find() || MoneyWordsPatterns.CHI_TIEU_CONG_VOI.matcher(TextNormalizer.lower(text)).matches()) return text;
        var tokens = new ArrayList<Token>();
        var m = MoneyWordsPatterns.WORD.matcher(text);
        while (m.find()) {
            String raw = m.group();
            int cut = raw.length();
            while (cut > 1 && ",.;:!?)".indexOf(raw.charAt(cut - 1)) >= 0) cut--;
            tokens.add(new Token(m.start(), m.start() + cut, TextNormalizer.lower(raw.substring(0, cut))));
        }
        boolean hasAmount = MoneyWordsPatterns.TR_DONG_NGHIN_NGAN.matcher(text).find();
        var out = new StringBuilder();
        int from = 0, i = 0;
        while (i < tokens.size()) {
            Read read = amount(tokens, i, hasAmount);
            if (read == null) { i++; continue; }
            var first = tokens.get(i);
            var last = tokens.get(read.next() - 1);
            int next = read.next();
            int end = last.end();
            if (next < tokens.size() && MoneyWordsPatterns.DONG.matcher(tokens.get(next).word()).matches()) { end = tokens.get(next).end(); next++; }
            if (!read.plain()) {
                out.append(text, from, first.start()).append(read.value()).append(MoneyWordsMessages.CURRENCY);
                from = end;
            }
            i = next;
        }
        return out.append(text.substring(from)).toString();
    }

    private static String word(List<Token> t, int i) { return i < t.size() ? t.get(i).word() : ""; }

    private static long scale(String unit) {
        return NumberWords.scale(unit);
    }

    private static boolean half(String word) { return word.equals(MoneyWordsMessages.RUOI) || word.equals(MoneyWordsMessages.RUOI_2) || word.equals("ruoi"); }

    /** Số 1–999, trả về {giá trị, vị trí kế, có chữ trăm không}. */
    private static int[] small(List<Token> t, int i) {
        return Decision.firstOf(new SmallNumber(t, i), null,
                MoneyWords::hundreds, MoneyWords::tens, MoneyWords::total);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class SmallNumber {
        private final List<Token> t;
        private final int i;
        private String w;
        private int hundreds;
        private int at;
        private boolean sawHundred;
        private int rest;
        private int next;

        private SmallNumber(List<Token> t, int i) {
            this.t = t;
            this.i = i;
        }
    }

    /** "hai trăm", "ba trăm linh năm". */
    private static Decision<int[]> hundreds(SmallNumber n) {
        n.w = word(n.t, n.i);
        n.hundreds = 0;
        n.at = n.i;
        n.sawHundred = false;
        int lead = MoneyWordsPatterns.SMALL_PATTERN.matcher(n.w).matches() ? Integer.parseInt(n.w) : DIGITS.indexOf(n.w);
        if (MoneyWordsPatterns.TRAM.matcher(word(n.t, n.i + 1)).matches() && lead >= 0
                && (lead <= 9 || MoneyWordsPatterns.SMALL_PATTERN_2.matcher(n.w).matches() && !half(n.w))) {
            n.hundreds = lead;
            n.at = n.i + 2;
            n.sawHundred = true;
            n.w = word(n.t, n.at);
            if (MoneyWordsPatterns.LINH_LE.matcher(n.w).matches()) {
                int d = digit(word(n.t, n.at + 1));
                return Decision.of(d > 0 ? new int[]{n.hundreds * 100 + d, n.at + 2, 1} : new int[]{n.hundreds * 100, n.at, 1});
            }
        } else if (lead < 0 && !n.w.equals(MoneyWordsMessages.MUOI)) return Decision.of(null);
        return Decision.next();
    }

    /** "hai mươi lăm", "mười hai", "hai tư". */
    private static Decision<int[]> tens(SmallNumber n) {
        n.rest = 0;
        n.next = n.at;
        String second = word(n.t, n.at + 1);
        if (MoneyWordsPatterns.SMALL_PATTERN.matcher(n.w).matches()) {
            n.rest = Integer.parseInt(n.w);
            n.next = n.at + 1;
            if (MoneyWordsPatterns.CHUC_MUOI.matcher(second).matches()) { n.rest *= 10; n.next++; }
        }
        else if (n.w.equals(MoneyWordsMessages.MUOI)) {
            int d = digit(second);
            n.rest = 10 + Math.max(d, 0);
            n.next = n.at + (d > 0 ? 2 : 1);
        } else if (DIGITS.indexOf(n.w) >= 0) {
            int d = DIGITS.indexOf(n.w);
            if (MoneyWordsPatterns.MUOI_CHUC.matcher(second).matches()) {
                int unit = second.equals(MoneyWordsMessages.MUOI_2) ? digit(word(n.t, n.at + 2)) : 0;
                n.rest = d * 10 + Math.max(unit, 0);
                n.next = n.at + (unit > 0 ? 3 : 2);
            } else if (MoneyWordsPatterns.MOT_TU_LAM_NHAM.matcher(second).matches()) { n.rest = d * 10 + digit(second); n.next = n.at + 2; }
            else { n.rest = d; n.next = n.at + 1; }
        }
        return Decision.next();
    }

    /** Ghép lại thành số, vị trí kế tiếp và có hàng trăm hay không. */
    private static Decision<int[]> total(SmallNumber n) {
        if (n.sawHundred && n.rest > 0 && n.rest < 10 && n.next == n.at + 1) {
            // "một trăm hai" không đơn vị = 120; có đơn vị phía sau vẫn đọc là 120 nghìn
            n.rest *= 10;
        }
        int value = n.hundreds * 100 + n.rest;
        return Decision.of(value > 0 && (value < 1000 || n.sawHundred) ? new int[]{value, n.next, n.sawHundred ? 1 : 0} : value == 0
                && n.w.equals(MoneyWordsMessages.KHONG) ? new int[]{0, n.next, 0} : null);
    }

    private static int digit(String w) {
        return NumberWords.unit(w);
    }

    private static Read amount(List<Token> t, int i, boolean hasAmount) {
        return Decision.firstOf(new AmountTurn(t, i, hasAmount), null,
                MoneyWords::halfAndSlang, MoneyWords::readUnit, MoneyWords::addSmallerUnits);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class AmountTurn {
        private final List<Token> t;
        private final int i;
        private final boolean hasAmount;
        private String w;
        private String prev;
        private int[] group;
        private long total;
        private int at;
        private boolean words;
        private boolean split;
        private String unit;
        private long size;

        private AmountTurn(List<Token> t, int i, boolean hasAmount) {
            this.t = t;
            this.i = i;
            this.hasAmount = hasAmount;
        }
    }

    /** "nửa triệu", "củ rưỡi", "trăm hai", "1tr rưỡi". */
    private static Decision<Read> halfAndSlang(AmountTurn turn) {
        turn.w = word(turn.t, turn.i);
        turn.prev = turn.i > 0 ? word(turn.t, turn.i - 1) : "";
        boolean end;
        // "nửa triệu"
        if (turn.w.equals(MoneyWordsMessages.NUA) && scale(word(turn.t, turn.i
                + 1)) >= 1_000_000L) return Decision.of(new Read(scale(word(turn.t, turn.i + 1)) / 2, turn.i + 2, false));
        // "củ hai", "củ rưỡi", "trăm hai", "trăm rưỡi" = một đơn vị cộng thêm
        if (MoneyWordsPatterns.CU_TRIEU.matcher(turn.w).matches() && !MoneyWordsPatterns.AMOUNT_PATTERN.matcher(turn.prev).matches()
                && DIGITS.indexOf(turn.prev) < 0) {
            String n = word(turn.t, turn.i + 1);
            if (half(n)) return Decision.of(new Read(1_500_000, turn.i + 2, false));
            if (digit(n) > 0 && last(turn.t, turn.i + 2)) return Decision.of(new Read(1_000_000 + digit(n) * 100_000L, turn.i + 2, false));
            return Decision.of(null);
        }
        if (turn.w.equals(MoneyWordsMessages.TRAM) && !turn.hasAmount) {
            String n = word(turn.t, turn.i + 1);
            int next = turn.i + 2;
            long add = half(n) ? 50 : digit(n) > 0 ? digit(n) * 10L : -1;
            if (add < 0) return Decision.of(null);
            if (scale(word(turn.t, next)) == 1_000) return Decision.of(new Read((100 + add) * 1_000, next + 1, false));
            return Decision.of(last(turn.t, next) ? new Read((100 + add) * 1_000, next, false) : null);
        }
        // "1tr rưỡi"
        if (MoneyWordsPatterns.TR_TRIEU.matcher(turn.w).matches()
                && half(word(turn.t, turn.i + 1))) return Decision.of(new Read(Long.parseLong(turn.w.replaceAll("\\D", "")) * 1_000_000
                + 500_000, turn.i + 2, false));
        return Decision.next();
    }

    /** Số đứng đầu và đơn vị của nó. */
    private static Decision<Read> readUnit(AmountTurn turn) {
        turn.group = small(turn.t, turn.i);
        if (turn.group == null) return Decision.of(null);
        turn.total = 0;
        turn.at = turn.group[1];
        turn.words = !MoneyWordsPatterns.SMALL_PATTERN.matcher(turn.w).matches();
        turn.split = turn.group[2] == 1;
        turn.unit = word(turn.t, turn.at);
        turn.size = scale(turn.unit);
        if (turn.size == 100_000L) {
            // "2 lít sữa" là dung tích. Chỉ hiểu là tiền khi có rưỡi, hoặc đứng cuối sau từ chỉ chi tiêu.
            if (turn.hasAmount) return Decision.of(null);
            if (half(word(turn.t, turn.at + 1))) return Decision.of(new Read(turn.group[0] * turn.size + turn.size / 2, turn.at + 2, false));
            return Decision.of(last(turn.t, turn.at + 1) && MoneyWordsPatterns.HET_TON_MAT_TOI.matcher(turn.prev).matches()
                    ? new Read(turn.group[0] * turn.size, turn.at + 1, false) : null);
        }
        if (turn.size == 0) {
            if (turn.hasAmount || !last(turn.t, half(turn.unit) ? turn.at + 1 : turn.at)) return Decision.of(null);
            boolean tens = word(turn.t, turn.i + 1).equals(MoneyWordsMessages.CHUC);
            // "hai trăm", "ba trăm rưỡi", "tám chục" ở cuối câu tiền
            if (turn.group[2] == 1) return Decision.of(new Read(turn.group[0] * 1_000L + (half(turn.unit) ? 50_000 : 0), half(turn.unit)
                    ? turn.at + 1 : turn.at, false));
            return Decision.of(tens ? new Read(turn.group[0] * 1_000L, turn.at, false) : null);
        }
        return Decision.next();
    }

    /** Các đơn vị nhỏ hơn đứng sau: "7 triệu 490". */
    private static Decision<Read> addSmallerUnits(AmountTurn turn) {
        while (true) {
            turn.total += turn.group[0] * turn.size;
            turn.at++;
            String after = word(turn.t, turn.at);
            if (half(after)) { turn.total += turn.size == 1_000 ? 500 : turn.size / 2; turn.at++; turn.split = true; break; }
            int[] more = turn.size > 1_000 ? small(turn.t, turn.at) : null;
            if (more == null) break;
            long smaller = scale(word(turn.t, more[1]));
            if (smaller > 0 && smaller < turn.size && smaller != 100_000L) {
                turn.group = more;
                turn.at = more[1];
                turn.size = smaller;
                turn.split = true;
                continue;
            }
            // "7 triệu 490", "1 củ 2", "một triệu hai"
            if (!last(turn.t, more[1]) && !turn.unit.equals(MoneyWordsMessages.CU)) break;
            boolean oneDigit = more[0] < 10;
            if (turn.size == 1_000_000L) turn.total += more[0] * (oneDigit ? 100_000L : more[0] < 100 ? 10_000L : 1_000L);
            else if (turn.size == 1_000_000_000L) turn.total += more[0] * (oneDigit ? 100_000_000L : more[0] < 100 ? 10_000_000L : 1_000_000L);
            turn.at = more[1];
            turn.split = true;
            break;
        }
        boolean slang = MoneyWordsPatterns.CU_CHEO_TOI.matcher(turn.unit).matches();
        return Decision.of(turn.total <= 0 ? null : new Read(turn.total, turn.at, !turn.words && !turn.split && !slang));
    }

    /** Hết câu, hoặc chỉ còn tiếng đệm. */
    private static boolean last(List<Token> t, int i) {
        for (int k = i; k < t.size(); k++)
            if (!MoneyWordsPatterns.NHE_NHA_NGHEN_HA.matcher(t.get(k).word()).matches()) return false;
        return true;
    }
}
