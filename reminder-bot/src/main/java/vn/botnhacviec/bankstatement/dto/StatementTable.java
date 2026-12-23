package vn.botnhacviec.bankstatement.dto;

import java.util.List;

/**
 * Kết quả đọc tệp.
 *
 * @param titles các tiêu đề thấy được khi không nhận ra cột, để người dùng chỉ giúp
 */
public record StatementTable(List<StatementLine> lines, boolean recognized, List<String> titles) {
}
