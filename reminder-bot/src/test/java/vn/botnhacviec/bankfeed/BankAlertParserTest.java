package vn.botnhacviec.bankfeed;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import vn.botnhacviec.bankfeed.utils.BankAlertParser;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Tin báo số dư viết theo dạng của nhiều ngân hàng, số đều giả. */
class BankAlertParserTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 16);

    @ParameterizedTest
    @ValueSource(strings = {
            "TK 0123 GD: -50,000VND 16/12 09:15 SD 1,200,000VND ND: TT CA PHE",
            "SD TK 0123456789 -50,000VND luc 16-12-2026 09:15:12. SD 1,200,000VND. Ref MBVCB.1234.TT CA PHE",
            "TK 01xxx234|GD: -50,000VND 16/12/26 09:15 |SD: 1,200,000VND|ND: TT CA PHE",
            "BIDV 16/12/2026 09:15 TK 123xxx -50,000VND; So du:1,200,000VND; ND: TT CA PHE",
            "ACB: TK 1234567(VND) - 50,000 luc 09:15 16/12/2026. So du 1,200,000. GD: TT CA PHE",
            "VietinBank:16/12/2026 09:15|TK:10xxx|GD:-50,000VND|SDC:1,200,000VND|ND:TT CA PHE",
            "Agribank: 09h15p 16/12 TK 1234: -50,000VND (TT CA PHE). SD: 1,200,000VND.",
            "(TPBank): 16/12/26;09:15 TK: xx1234 PS:-50.000VND SD: 1.200.000VND ND: TT CA PHE",
            "TK 1903xxx\nSo tien GD: -50,000\nSo du: 1,200,000\nND: TT CA PHE"})
    void readsTheTransactionNotTheBalance(String text) {
        assertThat(BankAlertParser.read(text, TODAY)).hasValueSatisfying(a -> {
            assertThat(a.amount()).isEqualTo(50_000);
            assertThat(a.outgoing()).isTrue();
            assertThat(a.content()).isEqualToIgnoringCase("TT CA PHE");
            assertThat(a.day()).isEqualTo(TODAY);
        });
    }

    @Test
    void readsMoneyComingIn() {
        assertThat(BankAlertParser.read("TK 01xxx234|GD: +2,000,000VND 15/12/26 09:15 |SD: 3,200,000VND|ND: LAN CHUYEN TIEN", TODAY)).hasValueSatisfying(a -> {
            assertThat(a.amount()).isEqualTo(2_000_000);
            assertThat(a.outgoing()).isFalse();
            assertThat(a.day()).isEqualTo(TODAY.minusDays(1));
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Ma OTP giao dich 500,000VND tu TK 01xxx234 la 123456. Khong cung cap cho bat ky ai",
            "TK 0123 so du 1,200,000VND",
            "ăn trưa 50k", "-50k", "+200k", "lưu số tài khoản 0123456789 Vietcombank", "chuyển Nam 200k",
            "TK 0123 nhan khuyen mai tru 50% goi 100,000VND"})
    void leavesEverythingElseAlone(String text) {
        assertThat(BankAlertParser.read(text, TODAY)).isEmpty();
    }
}
