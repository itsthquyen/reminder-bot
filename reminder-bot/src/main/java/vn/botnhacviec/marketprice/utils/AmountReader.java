package vn.botnhacviec.marketprice.utils;

import vn.botnhacviec.marketprice.constants.PricePatterns;
import vn.botnhacviec.marketprice.constants.PriceWords;

import java.math.BigDecimal;
import java.util.Optional;

/** Đọc số lượng ngoại tệ: 100, 1.000, 2 nghìn, “một trăm”. */
public final class AmountReader {

    private AmountReader() {
    }

    public static Optional<BigDecimal> read(String folded) {
        String said = folded.strip();
        BigDecimal word = switch (said) {
            case PriceWords.MOT -> BigDecimal.ONE;
            case PriceWords.HAI -> BigDecimal.TWO;
            case PriceWords.BA -> new BigDecimal(3);
            case PriceWords.NAM -> new BigDecimal(5);
            case PriceWords.NUA -> new BigDecimal("0.5");
            case PriceWords.MUOI -> BigDecimal.TEN;
            case PriceWords.MOT_TRAM -> new BigDecimal(100);
            default -> null;
        };
        if (word != null) return Optional.of(word);
        int split = 0;
        while (split < said.length() && (Character.isDigit(said.charAt(split)) || said.charAt(split) == '.' || said.charAt(split) == ',')) split++;
        if (split == 0) return Optional.empty();
        String digits = said.substring(0, split).replaceAll("[.,]$", "");
        // 1.000 là một nghìn; 1,5 hoặc 99.95 là số lẻ
        BigDecimal n = new BigDecimal(PricePatterns.GROUPED_NUMBER.matcher(digits).matches() ? digits.replaceAll("[.,]", "") : digits.replace(',', '.'));
        return Optional.of(n.multiply(switch (said.substring(split).strip()) {
            case "nghin", "ngan", "k" -> new BigDecimal(1000);
            case PriceWords.TRIEU, PriceWords.TR -> new BigDecimal(1_000_000);
            default -> BigDecimal.ONE;
        }));
    }
}
