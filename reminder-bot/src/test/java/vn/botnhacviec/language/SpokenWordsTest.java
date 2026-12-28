package vn.botnhacviec.language;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.LunarCalendar;
import vn.botnhacviec.language.utils.MoneyWords;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class SpokenWordsTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 16);
    private static final LocalDateTime NOW = TODAY.atTime(10, 0);

    /** Mùng 1 Tết. Năm 1985 và 2007 lịch Việt Nam khác lịch Trung Quốc. */
    @ParameterizedTest
    @CsvSource({"1985,1985-01-21", "2007,2007-02-17", "2020,2020-01-25", "2021,2021-02-12", "2022,2022-02-01", "2023,2023-01-22",
            "2024,2024-02-10", "2025,2025-01-29", "2026,2026-02-17", "2027,2027-02-06", "2028,2028-01-26", "2029,2029-02-13", "2030,2030-02-02"})
    void lunarNewYear(int year, LocalDate expected) {
        assertThat(LunarCalendar.toSolar(1, 1, year)).contains(expected);
    }

    @Test
    void lunarDatesNearToday() {
        assertThat(LunarCalendar.nextMonthly(15, TODAY)).isEqualTo("2026-12-23");
        assertThat(LunarCalendar.next(25, 12, TODAY)).contains(LocalDate.of(2027, 2, 1));
        assertThat(LunarCalendar.next(30, 12, TODAY)).as("tháng Chạp này chỉ có 29 ngày").isEmpty();
        assertThat(LunarCalendar.next(12, 3, TODAY)).contains(LocalDate.of(2027, 4, 18));
        // Trung thu 2025 nằm sau tháng 6 nhuận
        assertThat(LunarCalendar.toSolar(15, 8, 2025)).contains(LocalDate.of(2025, 10, 6));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "nhắc tôi hai mươi tháng mười hai lúc bảy giờ ba mươi đi khám bệnh|2026-12-20T07:30|đi khám bệnh",
            "chiều thứ sáu ba giờ kém mười nhắc đón con|2026-12-18T14:50|đón con",
            "nhắc tôi ngày 7 tháng ba đi thi lúc 7h30|2027-03-07T07:30|đi thi",
            "nhắc mình tám giờ tối nay à không chín giờ tối nay gọi cho khách|2026-12-16T21:00|gọi cho khách",
            "mồng 5 tết nhắc mình đi chúc tết cô giáo|2027-02-10T08:00|đi chúc tết cô giáo",
            "tí nữa tầm 15 phút nhắc mình tắt bếp|2026-12-16T10:15|tắt bếp",
            "nhắc mình cuối tháng 17h chốt sổ|2026-12-31T17:00|chốt sổ",
            "nhắc tôi mai 8h nộp báo cáo tháng 11|2026-12-17T08:00|nộp báo cáo tháng 11"})
    void spokenTimes(String text, LocalDateTime at, String content) {
        var result = new VietnameseTimeParser().parse(text, NOW);
        assertThat(result.ok()).as(text).isTrue();
        assertThat(result.eventAt()).isEqualTo(at);
        assertThat(result.content()).isEqualToIgnoringCase(content);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"cách tuần thứ 6 nhắc họp 14h|2026-12-18T14:00|INTERVAL", "cứ thứ 3 với thứ 5 hàng tuần 19h nhắc học đàn|2026-12-17T19:00|WEEKLY",
            "mỗi tiếng nhắc uống nước từ 9h đến 17h|2026-12-16T11:00|DAILY", "năm nào cũng 14/2 8h nhắc mua hoa|2027-02-14T08:00|YEARLY"})
    void repeatedTimes(String text, LocalDateTime first, String kind) {
        var result = new VietnameseTimeParser().parse(text, NOW);
        assertThat(result.ok()).as(text).isTrue();
        assertThat(result.eventAt()).isEqualTo(first);
        assertThat(result.recurrence().encode()).startsWith(kind);
    }

    /** Giỗ, rằm, mùng 1 lặp theo âm lịch: lần sau phải tính lại ngày dương, không cộng 30 ngày hay 1 năm dương. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "rằm hàng tháng 7h nhắc thắp hương|LUNAR|15|0|2026-12-23T07:00|2027-01-22T07:00",
            "mùng 1 âm hàng tháng nhắc mua hoa|LUNAR|1|0|2027-01-08T08:00|2027-02-06T08:00",
            "nhắc mình mùng 1 và rằm hàng tháng 6h đi chùa|LUNAR|1,15|0|2026-12-23T06:00|2027-01-08T06:00",
            "giỗ ông nội 12 tháng 3 âm hàng năm nhắc trước 3 ngày|LUNAR|12|3|2027-04-18T08:00|2028-04-06T08:00",
            "năm nào cũng 23 tháng chạp 9h nhắc cúng ông Công ông Táo|LUNAR|23|12|2027-01-30T09:00|2028-01-19T09:00"})
    void lunarRepeats(String text, String kind, String day, int month, LocalDateTime first, LocalDateTime second) {
        var result = new VietnameseTimeParser().parse(text, NOW);
        assertThat(result.ok()).as(text).isTrue();
        assertThat(result.eventAt()).isEqualTo(first);
        assertThat(result.recurrence().encode()).startsWith(kind + "|" + day + "|" + month + "|");
        var saved = Recurrence.decode(result.recurrence().encode());
        assertThat(saved).isEqualTo(result.recurrence());
        assertThat(saved.nextAfter(first)).isEqualTo(second);
        assertThat(saved.afterOccurrence(first)).isEqualTo(second);
    }

    /** Ngày 30 của tháng thiếu dồn về ngày 29, và đổi hai chiều phải khớp nhau. */
    @Test
    void lunarMonthsKeepTheirLength() {
        assertThat(LunarCalendar.onOrAfter(30, 12, TODAY)).isEqualTo("2027-02-05");
        for (LocalDate d = LocalDate.of(2024, 1, 1); d.isBefore(LocalDate.of(2030, 1, 1)); d = d.plusDays(1)) {
            var moon = LunarCalendar.fromSolar(d);
            assertThat(moon.day()).isBetween(1, 30);
            assertThat(moon.month()).isBetween(1, 12);
            if (!moon.leap()) assertThat(LunarCalendar.onOrAfter(moon.day(), moon.month(), d)).as(d.toString()).isEqualTo(d);
        }
        assertThat(LunarCalendar.fromSolar(LocalDate.of(2025, 8, 1))).isEqualTo(new LunarCalendar.Day(8, 6, true));
        assertThat(LunarCalendar.fromSolar(LocalDate.of(2027, 2, 6))).isEqualTo(new LunarCalendar.Day(1, 1, false));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "chi ăn sáng ba lăm nghìn|chi ăn sáng 35000đ", "đổ xăng tám chục ngàn|đổ xăng 80000đ",
            "hôm qua đi siêu thị hết một triệu không trăm năm mươi nghìn|hôm qua đi siêu thị hết 1050000đ",
            "tiền điện tháng này 1 triệu 2 trăm 35 nghìn|tiền điện tháng này 1235000đ", "mua điện thoại 7 triệu 490|mua điện thoại 7490000đ",
            "tối qua nhậu với anh em hết củ hai|tối qua nhậu với anh em hết 1200000đ", "tiêu 1 củ 2 cho quần áo|tiêu 1200000đ cho quần áo",
            "đi chợ hết 1 trăm rưởi|đi chợ hết 150000đ", "nay tiêu linh tinh hết tầm hai trăm|nay tiêu linh tinh hết tầm 200000đ",
            "ăn tối nửa triệu|ăn tối 500000đ", "vừa quẹt thẻ mua cái áo 3 lít rưỡi|vừa quẹt thẻ mua cái áo 350000đ",
            "mua thuốc cho mẹ sáu mươi tư nghìn|mua thuốc cho mẹ 64000đ", "lương về mười hai triệu rưỡi|lương về 12500000đ",
            "mua sữa bốn mươi lăm nghìn và bỉm hai trăm mười nghìn|mua sữa 45000đ và bỉm 210000đ",
            // Không phải tiền, hoặc đã rõ thì giữ nguyên
            "mua 2 lít sữa 40k|mua 2 lít sữa 40k", "t thiếu bà Năm 1tr2 tiền gạo|t thiếu bà Năm 1tr2 tiền gạo", "ăn trưa 50k với ba người bạn|ăn trưa 50k với ba người bạn",
            "bán đồ cũ 350k|bán đồ cũ 350k", "mua hai hộp sữa 90k|mua hai hộp sữa 90k", "ba cho 500k|ba cho 500k"})
    void spokenMoney(String text, String expected) {
        assertThat(MoneyWords.expand(text)).isEqualTo(expected);
    }
}
