package vn.botnhacviec.autoledger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import vn.botnhacviec.autoledger.dto.FixedWish;
import vn.botnhacviec.autoledger.utils.FixedCostReader;
import vn.botnhacviec.feature.dto.FeatureMessage;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Đọc câu nói về khoản trả đều hằng tháng. Ngày 0 là câu chưa nói ngày nào. */
class FixedCostReaderTest {

    private static FeatureMessage said(String text) {
        return FeatureMessage.of(null, text, LocalDateTime.of(2026, 12, 30, 12, 0));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "tiền nhà 3tr mỗi tháng ngày 5 tự ghi giúp mình | Tiền nhà | 3000000 | 5 | true",
            "internet 200k mỗi tháng ngày 10 | Internet | 200000 | 10 | false",
            "tự ghi tiền gửi xe 120k hằng tháng | Tiền gửi xe | 120000 | 0 | true",
            "tien nha 3tr ngay 5 hang thang tu ghi | Tien nha | 3000000 | 5 | true",
            "trả góp xe máy 2tr1 mùng 10 hàng tháng tự ghi luôn nhé | Trả góp xe máy | 2100000 | 10 | true",
            "gửi bố mẹ 2tr ngày 1 hằng tháng tự ghi | Gửi bố mẹ | 2000000 | 1 | true",
            "phí sử dụng phần mềm 200k ngày 3 hằng tháng tự ghi | Phí sử dụng phần mềm | 200000 | 3 | true",
            "trả lương giúp việc 4 triệu ngày 30 hằng tháng tự ghi | Lương giúp việc | 4000000 | 30 | true",
            "mình muốn bot tự ghi tiền phòng 2 3tr ngày 5 hằng tháng | Tiền phòng 2 | 3000000 | 5 | true",
            "học phí của con 1tr5 cuối tháng hằng tháng | Học phí của con | 1500000 | 31 | false",
            "đầu tháng nào cũng đóng quỹ lớp 100.000đ mỗi tháng | Quỹ lớp | 100000 | 1 | false"})
    void readsNameAmountAndDay(String text, String title, long amount, int day, boolean auto) {
        assertThat(FixedCostReader.read(said(text))).contains(new FixedWish(title, amount, day, auto));
    }

    @ParameterizedTest
    @ValueSource(strings = {"nhắc mình đóng tiền nhà 3tr ngày 5 hằng tháng", "lương 15tr ngày 5 hằng tháng", "mỗi tháng chỉ tiêu 8tr thôi", "họp phụ huynh ngày 5 hằng tháng",
            "đã đóng tiền nhà 3tr ngày 5 hằng tháng", "trả nợ Lan 1tr ngày 5 hằng tháng", "tiết kiệm 2tr ngày 5 hằng tháng", "tiền nhà 3tr ngày 5 hằng tháng đúng không?",
            "đừng tự ghi tiền nhà 3tr ngày 5 hằng tháng", "mỗi tháng ngày 15 đóng tiền mạng 250k", "ăn trưa 52k", "tiền nhà 3tr hằng tháng", "điện 300k nước 100k ngày 5 hằng tháng"})
    void leavesOtherSentencesAlone(String text) {
        assertThat(FixedCostReader.read(said(text))).isEmpty();
    }

    @Test
    void understandsAShortAnswerAboutTheDay() {
        assertThat(FixedCostReader.answeredDay("5")).isEqualTo(5);
        assertThat(FixedCostReader.answeredDay("ngay 5")).isEqualTo(5);
        assertThat(FixedCostReader.answeredDay("mung 1 hang thang")).isEqualTo(1);
        assertThat(FixedCostReader.answeredDay("cuoi thang")).isEqualTo(31);
        assertThat(FixedCostReader.answeredDay("45")).isZero();
        assertThat(FixedCostReader.answeredDay("thoi khong can nua")).isZero();
    }
}
