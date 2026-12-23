package vn.botnhacviec.marketprice.constants;

import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.regex.Pattern;

/** Những thứ hỏi được giá. Vàng tính theo lượng, ngoại tệ theo một đơn vị, xăng theo lít. */
public enum PriceItem {
    SJC(PriceKind.GOLD, "vàng SJC", "vang (?:sjc|mieng)|sjc"),
    DOJI(PriceKind.GOLD, "vàng DOJI", "vang doji|doji"),
    RING(PriceKind.GOLD, "vàng nhẫn", "vang (?:nhan|9999|ta)|nhan tron"),
    USD(PriceKind.FX, "đô la Mỹ", "do la my|do la(?! uc| ca| sing| new)|usd|u\\. ?s\\. ?d|dollar|do my|do(?! la| uc| sing| ca| new| c\\b)"),
    EUR(PriceKind.FX, "euro", "euros?|eur|o ro"),
    JPY(PriceKind.FX, "yên Nhật", "yen nhat|yen|yan|jpy"),
    KRW(PriceKind.FX, "won", "won|krw"),
    GBP(PriceKind.FX, "bảng Anh", "bang anh|gbp|g\\. ?b\\. ?p|tien cua anh|tien te o anh"),
    CNY(PriceKind.FX, "nhân dân tệ", "nhan dan te|te|cny|rmb"),
    AUD(PriceKind.FX, "đô Úc", "do (?:la )?uc|aud"),
    SGD(PriceKind.FX, "đô Sing", "do (?:la )?sing(?:apore)?|sgd"),
    CAD(PriceKind.FX, "đô Canada", "do (?:la )?ca ?na ?da|cad"),
    INR(PriceKind.FX, "rupee Ấn Độ", "rupee|rupi|rupe|inr"),
    THB(PriceKind.FX, "baht Thái", "baht(?: thai)?|thb|bat thai"),
    A95(PriceKind.FUEL, "xăng A95", "xang a?95|ron ?95|a95"),
    E5(PriceKind.FUEL, "xăng E5", "xang e5|e5"),
    DIESEL(PriceKind.FUEL, "dầu diesel", "dau (?:diesel|do)|diesel");

    private static final Pattern DO_NOT_CONFUSE = Pattern.compile("(?iu)(?<!\\p{L})(?:đó|độ|do|đỏ|đo|đồ|đổ)(?!\\p{L})");

    private final PriceKind kind;
    private final String label;
    private final Pattern names;

    PriceItem(PriceKind kind, String label, String names) {
        this.kind = kind;
        this.label = label;
        this.names = Pattern.compile("(?<![a-z\\d])(?:" + names + ")(?![a-z\\d])");
    }

    public PriceKind kind() {
        return kind;
    }

    public String label() {
        return label;
    }

    /** Các ngoại tệ được nhắc tới, theo thứ tự xuất hiện. */
    public static List<PriceItem> currencies(String text) {
        String folded = ChatLanguage.fold(text);
        String dollars = dollars(text, folded);
        var found = new TreeMap<Integer, PriceItem>();
        for (var item : values()) {
            if (item.kind != PriceKind.FX) continue;
            var match = item.names.matcher(item == USD ? dollars : folded);
            if (match.find()) found.putIfAbsent(match.start(), item);
        }
        return List.copyOf(found.values());
    }

    /** “đó”, “độ” bỏ dấu cũng thành “do”; gõ có dấu thì phải đúng là “đô”. Độ dài không đổi. */
    private static String dollars(String text, String folded) {
        String lower = TextNormalizer.lower(TextNormalizer.nfc(text)).strip();
        if (lower.equals(folded)) return folded;
        return ChatLanguage.fold(DO_NOT_CONFUSE.matcher(lower).replaceAll("..")) .length() == folded.length() ? ChatLanguage.fold(DO_NOT_CONFUSE.matcher(lower).replaceAll("..")) : folded;
    }

    /** Ngoại tệ có dấu riêng được xét trước “đô” chung. */
    public static Optional<PriceItem> in(String text) {
        String folded = ChatLanguage.fold(text);
        String dollars = dollars(text, folded);
        return Arrays.stream(values()).filter(i -> i != USD && i.names.matcher(folded).find()).findFirst()
                .or(() -> USD.names.matcher(dollars).find() ? Optional.of(USD) : Optional.empty());
    }
}
