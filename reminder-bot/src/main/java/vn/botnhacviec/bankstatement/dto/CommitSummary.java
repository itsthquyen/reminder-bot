package vn.botnhacviec.bankstatement.dto;

/** Kết quả ghi một bản nháp. waiting là số dòng chưa rõ nhóm để lại. */
public record CommitSummary(int entries, long spent, long received, int skipped, int waiting) {
}
