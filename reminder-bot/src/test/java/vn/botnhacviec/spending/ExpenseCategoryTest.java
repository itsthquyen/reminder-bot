package vn.botnhacviec.spending;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import vn.botnhacviec.expense.constants.ExpenseCategory;
import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.expense.utils.SpendingText;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ExpenseCategoryTest {
    private static final LocalDate TODAY = LocalDate.of(2026,12,31);

    @ParameterizedTest(name="{1} → {0}")
    @CsvFileSource(resources="/expense-stories.psv", delimiter='|')
    void everydayPhrases(String detail, String raw, long amount) {
        String text = SpendingText.normalizeMoney(raw);
        assertThat(MoneyIntent.detect(text,TODAY,LocalTime.NOON,false)).as(raw).isEqualTo(MoneyIntent.EXPENSE);
        var entry = SpendingText.parse(MoneyIntent.prepare(text),TODAY);
        assertThat(entry.amount()).as(raw).isEqualTo(amount);
        assertThat(ExpenseCategory.classify(entry.label(),null).detail()).as(raw).isEqualTo(detail);
    }

    static Stream<Arguments> phrases() throws Exception {
        try (var reader = new BufferedReader(new InputStreamReader(
                ExpenseCategoryTest.class.getResourceAsStream("/expense-dialogues.psv"), StandardCharsets.UTF_8))) {
            return reader.lines().filter(line -> !line.startsWith("#")).toList().stream()
                    .map(line -> line.split("\\|"))
                    .flatMap(row -> Stream.of(row[2],row[3]).map(s -> Arguments.of(row[0],row[1],s)));
        }
    }

    static Stream<Arguments> receipts() throws Exception {
        return phrases().flatMap(args -> Stream.of("%s 125k", "hôm qua %s 125 nghìn", "vừa %s hết 125k",
                "15/11 %s 125.000đ", "chi 125k %s", "hôm nay mình %s 125k nhé")
                .map(pattern -> Arguments.of(args.get()[0],args.get()[1],pattern.formatted(args.get()[2]))));
    }

    @ParameterizedTest(name="{2} → {0} / {1}")
    @MethodSource("receipts")
    void classifies(String group, String detail, String text) {
        assertThat(MoneyIntent.detect(text,TODAY,LocalTime.NOON,false)).as(text).isEqualTo(MoneyIntent.EXPENSE);
        var entry=SpendingText.parse(MoneyIntent.prepare(text),TODAY);
        assertThat(entry.amount()).isEqualTo(125000L);
        assertThat(ExpenseCategory.classify(entry.label(),null)).as(text).isEqualTo(new ExpenseCategory(group,detail));
    }

    @ParameterizedTest
    @MethodSource("phrases")
    void lookupAndFollowUp(String group, String detail, String label) {
        String query = ChatLanguage.fold("tháng trước "+label+" hết bao nhiêu");
        assertThat(ExpenseCategory.query(query)).as(query).isTrue();
        assertThat(ExpenseCategory.find(query)).isEqualTo(new ExpenseCategory(group,detail));
        assertThat(ExpenseCategory.followUp(ChatLanguage.fold("còn "+detail+" thì sao"))).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings={"mai nộp học phí 1tr","nhắc đi chợ 150k","chưa đóng tiền trọ 3tr","dự định mua laptop 14tr",
            "ước tính tiền điện 900k","giá niêm yết laptop 15tr","trung bình tiền ăn trưa 50k","cơm 35k/suất",
            "gia hạn Netflix 70k/tháng","tập gym 700k/tháng","định mua áo 160k","không mua vé phim 90k",
            "được hoàn tiền vé xe 50k","nhận lương 12tr","chạy Grab 480k","thu ShopeeFood 380k"})
    void doesNotBookAsExpense(String text) {
        assertThat(MoneyIntent.detect(text,TODAY,LocalTime.NOON,false)).isNotEqualTo(MoneyIntent.EXPENSE);
    }
}
