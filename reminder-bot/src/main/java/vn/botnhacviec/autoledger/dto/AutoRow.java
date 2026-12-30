package vn.botnhacviec.autoledger.dto;

import vn.botnhacviec.autoledger.constants.AutoSource;
import vn.botnhacviec.ledger.constants.ExpenseCategory;

import java.time.LocalDate;

/**
 * Một khoản bot tự ghi, đọc cùng khoản tương ứng trong sổ.
 *
 * @param byBot  false là người dùng tự gõ, bot chỉ nhận ra cùng một việc
 * @param onBank đã có tin ngân hàng ứng với khoản này
 * @param itemId hóa đơn hằng tháng, null nếu không phải khoản cố định
 * @param twin   khoản có thể trùng, null nếu không có
 * @param toldOn bảng buổi tối đã nhắc tới, null là chưa
 */
public record AutoRow(long entryId, AutoSource source, String bank, boolean byBot, boolean onBank, LocalDate day, long amount, boolean income,
                      String label, String category, Long itemId, LedgerMatch twin, LocalDate toldOn) {

    /** Nhóm chi hiện cho người dùng xem. */
    public String group() {
        return ExpenseCategory.classify(label, category).group();
    }
}
