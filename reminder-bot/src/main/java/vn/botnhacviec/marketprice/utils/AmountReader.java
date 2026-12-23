package vn.botnhacviec.marketprice.utils;

import java.math.BigDecimal;
import java.util.Optional;

/** Đọc số lượng ngoại tệ: 100, 1.000, 2 nghìn, “một trăm”. */
public final class AmountReader {

    private AmountReader() {
    }

    public static Optional<BigDecimal> read(String folded) {
        String said = folded.strip();
        BigDecimal word = switch (said) {
            case "mot" -> BigDecimal.ONE;
            case "hai" -> BigDecimal.TWO;
            case "ba" -> new BigDecimal(3);
            case "nam" -> new BigDecimal(5);
            case "nua" -> new BigDecimal("0.5");
            case "muoi" -> BigDecimal.TEN;
            case "mot tram" -> new BigDecimal(100);
            default -> null;
        };
        if (word != null) return Optional.of(word);
        int split = 0;
        while (split < said.length() && (Character.isDigit(said.charAt(split)) || said.charAt(split) == '.' || said.charAt(split) == ',')) split++;
        if (split == 0) return Optional.empty();
        String digits = said.substring(0, split).replaceAll("[.,]$", "");
        // 1.000 là một nghìn; 1,5 hoặc 99.95 là số lẻ
        BigDecimal n = new BigDecimal(digits.matches("\\d{1,3}(?:[.,]\\d{3})+") ? digits.replaceAll("[.,]", "") : digits.replace(',', '.'));
        return Optional.of(n.multiply(switch (said.substring(split).strip()) {
            case "nghin", "ngan", "k" -> new BigDecimal(1000);
            case "trieu", "tr" -> new BigDecimal(1_000_000);
            default -> BigDecimal.ONE;
        }));
    }
}
