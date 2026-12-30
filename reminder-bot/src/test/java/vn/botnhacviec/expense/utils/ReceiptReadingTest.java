package vn.botnhacviec.expense.utils;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Lấy tổng tiền, ngày và tên nơi bán từ chữ đọc được trên hóa đơn. */
class ReceiptReadingTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 30);

    @Test
    void readsShopDayAndTotal() {
        var rows = MediaMoney.receipt("QUÁN CƠM BÀ HOA\n12 Lê Lợi, Hà Nội\nNgày 28/12/2026 12:05\nTổng cộng: 50.000", TODAY, "");
        assertThat(rows).containsExactly(new MediaMoney.Row("QUÁN CƠM BÀ HOA", 50_000, false, LocalDate.of(2026, 12, 28)));
    }

    @Test
    void itemsKeepTheReceiptDay() {
        var rows = MediaMoney.receipt("WinMart\n28-12-26\nCơm sườn 45.000\nTrà đá 5.000\nTổng cộng: 50.000", TODAY, "");
        assertThat(rows).extracting(MediaMoney.Row::day).containsOnly(LocalDate.of(2026, 12, 28));
        assertThat(rows).extracting(MediaMoney.Row::label).containsExactly("Cơm sườn", "Trà đá");
    }

    @Test
    void wrongOrFutureDayFallsBackToToday() {
        for (String day : new String[]{"31/12/2026", "45/13/2026", "28/12/2016", "--"})
            assertThat(MediaMoney.receipt("HÓA ĐƠN BÁN HÀNG\n" + day + "\nTổng cộng: 50.000", TODAY, ""))
                    .containsExactly(new MediaMoney.Row("Hóa đơn", 50_000, false, TODAY));
    }

    @Test
    void twoDifferentTotalsAreNotGuessed() {
        assertThat(MediaMoney.receipt("Quán A\nTổng cộng: 50.000\nThành tiền: 60.000", TODAY, "")).isEmpty();
    }
}
