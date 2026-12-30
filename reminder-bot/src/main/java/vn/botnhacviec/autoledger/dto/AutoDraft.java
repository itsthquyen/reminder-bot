package vn.botnhacviec.autoledger.dto;

import java.time.LocalDate;

/**
 * Một khoản bot muốn ghi từ tin ngân hàng.
 *
 * @param category nhóm chi, null nếu chưa rõ
 * @param bank     tên ngân hàng để nói lại với người dùng, null nếu không rõ
 */
public record AutoDraft(LocalDate day, long amount, boolean income, String label, String category, String bank) {
}
