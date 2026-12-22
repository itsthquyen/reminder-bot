package vn.botnhacviec.conversation;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.botnhacviec.conversation.utils.PhraseMasker;

import static org.assertj.core.api.Assertions.assertThat;

class SharedPhrasesTest {
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "trả tiền cho Nguyễn Văn An 200k mai 8h | trả tiền cho [tên] 200k mai 8h",
            "gọi 0912 345 678 lúc 9h30 | gọi [số] lúc 9h30",
            "stk 0123456789012 của mẹ | stk [số] của mẹ",
            "gửi mail cho lan.nguyen@example.com nha | gửi mail cho [email] nha",
            "xem https://example.com/a?b=1 giúp | xem [đường dẫn] giúp",
            "nhờ @nam123 xử lý | nhờ [tên] xử lý",
            "Nam nợ tôi 500k | [tên] nợ tôi 500k",
            "Mai họp 20/12/2026 lúc 14:30 | Mai họp 20/12/2026 lúc 14:30",
            "lương 15.000.000 đ tháng 12 | lương 15.000.000 đ tháng 12",
    })
    void hidesContactsAndNamesButKeepsMoneyAndTime(String raw, String masked) {
        assertThat(PhraseMasker.mask(raw)).isEqualTo(masked);
    }
}
