package vn.botnhacviec.usualentry.utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import vn.botnhacviec.usualentry.dto.PastEntry;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Chữ trên nút phải đọc lại ra đúng khoản cũ, và chỉ khoản lặp đủ mới thành khoản quen. */
class EntryTextTest {

    private static final LocalDateTime NOON = LocalDateTime.of(2026, 11, 12, 12, 0);

    private static PastEntry entry(long id, String label, long amount) {
        return new PastEntry(id, NOON.toLocalDate(), label, amount);
    }

    @ParameterizedTest
    @CsvSource({"cà phê,25000,cà phê 25k", "ăn trưa,1250000,ăn trưa 1250k", "tiền nhà,3500000,tiền nhà 3tr5", "tiền nhà,3000000,tiền nhà 3tr",
            "gửi xe,12500,gửi xe 12500đ", "sửa xe,12000000,sửa xe 12tr"})
    void amountsAreWrittenTheShortWay(String label, long amount, String expected) {
        assertThat(EntryText.of(entry(1, label, amount), NOON)).contains(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"cà phê", "Đổ xăng", "ăn sáng với An", "trà sữa size L", "vé xem phim", "mẹ đi chợ", "Lan"})
    void whateverIsOfferedReadsBackAsTheSameEntry(String label) {
        EntryText.of(entry(1, label, 45_000), NOON).ifPresent(text -> assertThat(text).endsWith(label + " 45k"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"lương tháng 12", "vay Lan", "mua 2 vé 50k", "tiền ngày 20/11"})
    void namesThatWouldReadDifferentlyGetNoButton(String label) {
        assertThat(EntryText.of(entry(1, label, 45_000), NOON)).isEmpty();
    }

    @Test
    void threeOfTheSameNameAndAmountMakeAUsualEntry() {
        var entries = List.of(entry(9, "Cà phê", 25_000), entry(8, "ăn trưa", 45_000), entry(7, "ca phe", 25_000), entry(6, "ăn trưa", 40_000),
                entry(5, "ăn trưa", 45_000), entry(4, "gửi xe", 5_000), entry(3, "cà phê", 25_000), entry(2, "gửi xe", 5_000), entry(1, "gửi xe", 5_000));
        assertThat(UsualEntryFinder.usual(entries)).as("lặp bằng nhau thì khoản ghi gần đây hơn đứng trước").extracting(PastEntry::id).containsExactly(9L, 4L);
    }

    @Test
    void anEntryAlreadyWrittenTodayIsTakenOffOnce() {
        var twoCoffees = List.of(entry(1, "cà phê", 25_000), entry(2, "cà phê", 25_000), entry(3, "gửi xe", 5_000));
        var left = UsualEntryFinder.missing(twoCoffees, List.of(entry(9, "Cà Phê", 25_000)));
        assertThat(left).extracting(PastEntry::id).containsExactly(2L, 3L);
        assertThat(UsualEntryFinder.distinct(twoCoffees)).extracting(PastEntry::id).containsExactly(1L, 3L);
    }
}
