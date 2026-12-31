package vn.botnhacviec.bankfeed;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import vn.botnhacviec.bankfeed.constants.PhoneFeedConstants;
import vn.botnhacviec.bankfeed.dto.EventTrace;
import vn.botnhacviec.bankfeed.utils.AlertTraceReader;
import vn.botnhacviec.bankfeed.utils.BankAlertParser;
import vn.botnhacviec.bankfeed.utils.PhoneNoticeReader;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Đọc tin do điện thoại chuyển tới. Các mẫu tin dựng theo kiểu viết của từng ngân hàng, số liệu là giả. */
class PhoneNoticeTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 30);
    private static final ObjectMapper JSON = JsonMapper.builder().build();

    @ParameterizedTest
    @CsvSource(delimiter = '~', value = {
            "VCB Digibank Thông báo VCB Số dư TK VCB 0123456789 -52,000 VND lúc 30-12-2026 12:31:10. Số dư 1,948,000 VND. Ref MBVCB.123.GRAB ~ 52000 ~ true ~ GRAB ~ Vietcombank ~ 789 ~ 751 ~ 1948000",
            "MB Bank TK 09xxx678|GD: -52,000VND 30/12/26 12:31|SD: 1,948,000VND|ND: chuyen tien den Vietcombank ~ 52000 ~ true ~ chuyen tien den Vietcombank ~ MB ~ 678 ~ 751 ~ 1948000",
            "TPBank (TPBank): 30/12/26;12:31 TK: xxxx1234567 PS:-52.000VND SD: 1.948.000VND ND: SHOPEE ~ 52000 ~ true ~ SHOPEE ~ TPBank ~ 567 ~ 751 ~ 1948000",
            "ACB ONE ACB: TK 1234567(VND) - 52,000 luc 12:31 30/12/2026. So du 1,948,000. GD: HIGHLANDS COFFEE ~ 52000 ~ true ~ HIGHLANDS COFFEE ~ ACB ~ 567 ~ 751 ~ 1948000",
            "BIDV SmartBanking Tài khoản 1230009876 thay đổi: +500,000VND; Số dư cuối: 2,448,000VND; Nội dung: LE THI BINH chuyen tien ~ 500000 ~ false ~ LE THI BINH chuyen tien ~ BIDV ~ 876 ~  ~ 2448000",
            "Agribank Plus Agribank: 12h31 30/12 TK 1500205555234: -52,000VND (CIRCLE K). SD: 1,948,000VND. ~ 52000 ~ true ~ CIRCLE K ~ Agribank ~ 234 ~ 751 ~ 1948000",
            "My Bank Account 0123456789: -52,000 VND at 12:31 30/12/2026. Available balance: 1,948,000 VND. Ref SHOPEE ~ 52000 ~ true ~ SHOPEE ~  ~ 789 ~ 751 ~ 1948000",
            "Vietcombank The VCB Visa 4123xxxx1234 chi tieu 52,000 VND tai WINMART luc 12:31 30/12/2026 ~ 52000 ~ true ~ WINMART ~ Vietcombank ~ 234 ~ 751 ~ "})
    void readsWhatEachBankWrites(String raw, long amount, boolean outgoing, String content, String bank, String account, Integer minute, Long balance) {
        var alert = BankAlertParser.readNotice(raw, TODAY).orElseThrow(() -> new AssertionError("không đọc được: " + raw));
        assertThat(alert.amount()).isEqualTo(amount);
        assertThat(alert.outgoing()).isEqualTo(outgoing);
        assertThat(alert.content()).isEqualToIgnoringCase(content);
        assertThat(alert.day()).isEqualTo(TODAY);
        assertThat(AlertTraceReader.read(raw)).isEqualTo(new EventTrace(bank, account, minute, balance));
    }

    @Test
    void readsTechcombankWhereTheSignStandsBeforeTheCurrency() {
        String raw = "Techcombank\n- VND 45,000\nTài khoản: 19033334444555\nSố dư: VND 3,000,000\nHIGHLANDS COFFEE";
        var alert = BankAlertParser.readNotice(raw, TODAY).orElseThrow();
        assertThat(alert.amount()).isEqualTo(45_000);
        assertThat(alert.outgoing()).isTrue();
        assertThat(alert.content()).isEqualTo("HIGHLANDS COFFEE");
        assertThat(AlertTraceReader.read(raw)).isEqualTo(new EventTrace("Techcombank", "555", null, 3_000_000L));
    }

    @Test
    void advertsAndCodesAreNotTransactions() {
        for (String raw : new String[]{"VCB: Ma OTP 123456 cho giao dich 500,000 VND TK 0123456789", "Uu dai the Visa 1234: giam gia khi thanh toan 500,000 VND tai SHOPEE",
                "MoMo: Tang ban 50.000d khi nap tien dien thoai", "Cap nhat ung dung de tiep tuc su dung dich vu", ""})
            assertThat(BankAlertParser.readNotice(raw, TODAY)).as(raw).isEmpty();
    }

    @Test
    void repeatsAreToldApartByTimeAndBalance() {
        var first = new EventTrace("VCB", "789", 751, 1_948_000L);
        assertThat(new EventTrace(null, "789", 752, 1_948_000L).repeats(first, 5)).as("SMS lẫn ứng dụng").isTrue();
        assertThat(new EventTrace("VCB", "789", 751, 1_896_000L).repeats(first, 5)).as("số dư khác").isFalse();
        assertThat(new EventTrace("VCB", "789", 900, null).repeats(first, 5)).as("giờ khác").isFalse();
        assertThat(new EventTrace("VCB", "111", null, null).repeats(first, 5)).as("tài khoản khác").isFalse();
        assertThat(EventTrace.NONE.repeats(first, 60)).as("không rõ gì mà sát nhau").isTrue();
        assertThat(EventTrace.NONE.repeats(first, 3_600)).as("không rõ gì mà cách xa").isFalse();
        assertThat(EventTrace.unpack(first.pack())).isEqualTo(first);
        assertThat(EventTrace.unpack(EventTrace.NONE.pack())).isEqualTo(EventTrace.NONE);
    }

    private static String text(String body, String type) {
        return PhoneNoticeReader.read(body.getBytes(StandardCharsets.UTF_8), type, JSON).text();
    }

    @Test
    void acceptsPlainTextJsonAndForms() {
        assertThat(text("VCB Số dư TK", "text/plain; charset=utf-8")).isEqualTo("VCB Số dư TK");
        assertThat(text("{\"text\":\"VCB\\nSố dư TK\"}", "application/json")).isEqualTo("VCB\nSố dư TK");
        assertThat(text("{\"title\":\"VCB\",\"data\":{\"body\":\"-52,000 VND\"}}", null)).isEqualTo("VCB\n-52,000 VND");
        assertThat(text("title=VCB&text=S%E1%BB%91+d%C6%B0+-52%2C000", "application/x-www-form-urlencoded")).isEqualTo("VCB\nSố dư -52,000");
        assertThat(text("{\"text\":\"VCB \"hỏng\" JSON\"}", "application/json")).contains("VCB");
        var tapped = PhoneNoticeReader.read("{\"amount\":\"52.000 ₫\",\"merchant\":\"Highlands\"}".getBytes(StandardCharsets.UTF_8), "application/json", JSON);
        assertThat(tapped.amount()).isEqualTo("52.000 ₫");
        assertThat(tapped.merchant()).isEqualTo("Highlands");
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {"52.000 ₫; 52.000", "₫52,000; 52,000", "52000; 52000", "52.000,00 ₫; 52.000", "1.250.000 VND; 1.250.000"})
    void readsVietnameseMoneyFromIphone(String shown, String digits) {
        var match = PhoneFeedConstants.VND.matcher(shown);
        assertThat(match.matches()).isTrue();
        assertThat(match.group(1)).isEqualTo(digits);
    }

    @Test
    void foreignMoneyIsNotReadAsVietnamese() {
        for (String shown : new String[]{"$12.50", "12.50 US$", "€9", "0"}) assertThat(PhoneFeedConstants.VND.matcher(shown).matches()).as(shown).isFalse();
    }

    /** Tin do tệp macro cài sẵn gửi: ngân hàng để số tiền ở phần mở rộng, ở phần ngắn, hoặc cả hai nơi. */
    @Test
    void theReadyMadeMacroSendsBothTheShortAndTheExpandedText() {
        String full = "TK 0123456789 -52,000 VND lúc 30-12-2026 12:31. Số dư 1,948,000 VND. Ref GRAB";
        assertThat(text("bnv1\nVCB Digibank\nThông báo VCB\nBạn có thông báo mới\n[[[\n" + full, "text/plain")).isEqualTo("VCB Digibank\nThông báo VCB\n" + full);
        assertThat(text("bnv1\nVCB Digibank\nThông báo VCB\n" + full + "\n[[[\n", "text/plain")).isEqualTo("VCB Digibank\nThông báo VCB\n" + full);
        assertThat(text("bnv1\nVCB Digibank\nThông báo VCB\n" + full + "\n[[[\n" + full, "text/plain")).as("hai bản giống nhau thì chỉ lấy một").containsOnlyOnce("GRAB");
        assertThat(BankAlertParser.readNotice(text("bnv1\nVCB Digibank\nThông báo VCB\nBạn có thông báo mới\n[[[\n" + full, "text/plain"), TODAY).orElseThrow().amount()).isEqualTo(52_000);
    }

    @Test
    void aTrialRunWithNothingToFillInIsJustEmpty() {
        assertThat(text("bnv1\n{not_app_name}\n{not_title}\n{notification}\n[[[\n{not_text_big}", "text/plain")).isEmpty();
        assertThat(text("bnv1\n\n\n\n[[[\n", "text/plain")).isEmpty();
    }
}
