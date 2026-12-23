package vn.botnhacviec.spending;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import vn.botnhacviec.expense.constants.IncomeSource;
import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.expense.utils.SpendingText;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class IncomeSourceTest {
    @ParameterizedTest
    @CsvFileSource(resources="/income-dialogues.psv", delimiter='|')
    void everydayPhrases(String expected, String raw) {
        String text = SpendingText.normalizeMoney(raw);
        switch (expected) {
            case "SKIP" -> nonReceipts(text);
            case "EXPENSE" -> assertThat(MoneyIntent.detect(text,TODAY,LocalTime.NOON,false)).isEqualTo(MoneyIntent.EXPENSE);
            default -> recognizesIncome(text, expected);
        }
    }

    private static final Map<String,String> APPS = Map.ofEntries(
            Map.entry("Shopee", "Shopee"), Map.entry("Shoppe", "Shopee"), Map.entry("Shopee Food", "Shopee"),
            Map.entry("SPX", "Shopee"), Map.entry("ShopeeFood", "Shopee"), Map.entry("sóp pi", "Shopee"),
            Map.entry("Grab", "Grab"), Map.entry("GrabBike", "Grab"), Map.entry("Grab Food", "Grab"),
            Map.entry("GrabExpress", "Grab"), Map.entry("Grap", "Grab"), Map.entry("BeBike", "Be"),
            Map.entry("Xanh SM", "Xanh SM"), Map.entry("AhaMove", "Ahamove"));

    static Stream<Arguments> drivers() {
        return APPS.entrySet().stream().flatMap(app -> Stream.of(
                "chạy %s được 420k", "hôm qua chạy %s 12 cuốc bỏ túi 420k",
                "nay chạy %s 420k nè", "chay %s 8 don dc 420k", "kết ca %s cầm về 420k",
                "chốt ca %s 420k", "tiền cuốc %s 420k", "thực thu %s 420k", "tiền vào từ %s 420k",
                "chạy %s 6 tiếng 420k", "thu %s 420.000đ", "đối soát %s 420 nghìn",
                "đã nhận thưởng %s 420k", "chạy %s sau phí về tay 420k", "hết ca %s 420k",
                "vừa chạy %s xong 420k", "chạy %s 420k hôm qua", "tui chạy %s 420k nha")
                .map(template -> Arguments.of(template.formatted(app.getKey()),app.getValue())));
    }

    @ParameterizedTest
    @MethodSource("drivers")
    void driverReceipts(String text, String category) {
        recognizesIncome(text, category);
        assertThat(SpendingText.parse(MoneyIntent.prepare(text),TODAY).amount()).isEqualTo(420000L);
    }

    static Stream<Arguments> inquiries() {
        return APPS.entrySet().stream().flatMap(app -> Stream.of(
                "thu %s tháng này", "tiền vào khi chạy %s tháng 11 12", "tổng thu %s hôm qua",
                "hôm nay chạy %s kiếm được bn", "tháng trước chạy %s bỏ túi bao nhiêu",
                "chi tiết thu %s tháng 10/2026", "tiền cuốc %s tuần này", "thực thu %s ngày 10/12",
                "chốt ca %s hôm nay được nhiêu", "xem doanh thu %s tháng này")
                .map(template -> Arguments.of(template.formatted(app.getKey()),app.getValue())));
    }

    @ParameterizedTest
    @MethodSource("inquiries")
    void sourceQueries(String text, String category) {
        String f = ChatLanguage.fold(text);
        assertThat(IncomeSource.query(f)).isTrue();
        assertThat(IncomeSource.find(f).title).isEqualTo(category);
        assertThat(MoneyIntent.money(f)).isFalse();
    }

    static Stream<String> unposted() {
        return APPS.keySet().stream().flatMap(app -> Stream.of(
                "thu hộ %s 420k", "ứng tiền hàng %s 420k", "tiền COD %s 420k", "thưởng %s dự kiến 420k",
                "chạy %s trung bình 420k", "mục tiêu chạy %s 420k", "%s hẹn trả 420k",
                "thưởng %s đang treo 420k", "mai chạy %s 420k", "chưa nhận %s 420k", "chạy %s được 420k/ngày",
                "chạy %s tầm 420k", "chạy %s 420k được không", "chạy %s 420k chưa trừ xăng")
                .map(template -> template.formatted(app)));
    }

    @ParameterizedTest
    @MethodSource("unposted")
    void nonReceipts(String text) {
        assertThat(MoneyIntent.detect(text,TODAY,LocalTime.NOON,false))
                .isNotIn(MoneyIntent.INCOME, MoneyIntent.EXPENSE);
    }
    private static final LocalDate TODAY = LocalDate.of(2026,12,31);

    @ParameterizedTest
    @CsvSource({
        "chạy shoppe được 350k, Shopee", "thu ShopeeFood 200k, Shopee", "SPX đối soát 250k, Shopee",
        "tien vao khi chay grab 500k, Grab", "chạy GrabBike 320k, Grab", "chạy Be 90k, Be",
        "chạy xanh sm 700k, Xanh SM", "chạy AhaMove 500k, Ahamove",
        "thu TikTok Shop 120k, TikTok", "doanh thu Lazada 750k, Lazada",
        "nhận lương 12tr, Lương", "thưởng tết 5tr, Thưởng", "bonus 150k, Thưởng",
        "hoa hồng 800k, Hoa hồng", "affiliate 220k, Hoa hồng", "làm thêm 180k, Freelance",
        "freelance 2tr, Freelance", "tiền công 500k, Freelance", "gia sư 350k, Freelance",
        "cho thuê nhà 6tr, Cho thuê", "lãi tiết kiệm 70k, Đầu tư", "cổ tức 2tr, Đầu tư",
        "bán hàng 900k, Bán hàng", "chạy ship 550k, Giao hàng", "khách tip 30k, Tiền tip",
        "học bổng 3tr, Trợ cấp", "mẹ cho 1tr, Quà tặng", "hoàn tiền 40k, Hoàn tiền"
    })
    void recognizesIncome(String text, String category) {
        assertThat(MoneyIntent.detect(text,TODAY,LocalTime.NOON,false)).isEqualTo(MoneyIntent.INCOME);
        var entry = SpendingText.parse(MoneyIntent.prepare(text), TODAY);
        assertThat(MoneyIntent.category(entry.label(),true)).isEqualTo(category);
    }

    @ParameterizedTest
    @ValueSource(strings={"Grab 50k", "đi Grab 45k", "đổ xăng chạy Grab 90k", "mua áo Shopee 240k",
        "phí chạy Grab 30k", "mai chạy Grab 400k", "chưa nhận lương 10tr", "nhắc nhận thưởng 2tr",
        "trả lương cho nhân viên 8tr", "mua đồ cho mẹ 100k"})
    void avoidsFalseIncome(String text) {
        assertThat(MoneyIntent.detect(text,TODAY,LocalTime.NOON,false)).isNotEqualTo(MoneyIntent.INCOME);
    }
}
