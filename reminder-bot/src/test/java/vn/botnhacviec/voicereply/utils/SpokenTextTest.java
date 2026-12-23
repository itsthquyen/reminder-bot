package vn.botnhacviec.voicereply.utils;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Số và ký hiệu đọc thành tiếng Việt. */
class SpokenTextTest {

    @Test
    void numbersAreReadTheVietnameseWay() {
        Map.ofEntries(Map.entry(0L, "không"), Map.entry(5L, "năm"), Map.entry(10L, "mười"), Map.entry(15L, "mười lăm"), Map.entry(21L, "hai mươi mốt"), Map.entry(45L, "bốn mươi lăm"),
                Map.entry(100L, "một trăm"), Map.entry(105L, "một trăm linh năm"), Map.entry(50_000L, "năm mươi nghìn"), Map.entry(1_250_000L, "một triệu hai trăm năm mươi nghìn"),
                Map.entry(1_000_005L, "một triệu không trăm linh năm"), Map.entry(2_000_000_000L, "hai tỷ"), Map.entry(3_545_000L, "ba triệu năm trăm bốn mươi lăm nghìn")).forEach((n, words) -> assertThat(VietnameseNumbers.words(n)).as("" + n).isEqualTo(words));
    }

    @Test
    void repliesBecomeSentences() {
        assertThat(SpokenTextFormatter.spoken("💸 Đã ghi khoản chi #5\n• ăn trưa · −50.000 đ", false, false)).isEqualTo("Đã ghi khoản chi năm. ăn trưa âm năm mươi nghìn đồng");
        assertThat(SpokenTextFormatter.spoken("⏰ 19:30 · 16/12/2026, 28°C, mưa 80%", false, false)).isEqualTo("mười chín giờ ba mươi ngày mười sáu tháng mười hai, hai mươi tám độ, mưa tám mươi phần trăm");
        assertThat(SpokenTextFormatter.spoken("Đã chi 50.000 đ. Xem https://a.vn/b", true, false)).isEqualTo("Đã chi số tiền đã nhắn. Xem");
        assertThat(SpokenTextFormatter.spoken("Câu một khá dài để thử nghiệm. ".repeat(40), false, true).length()).as("bản ngắn").isLessThanOrEqualTo(200);
    }
}
