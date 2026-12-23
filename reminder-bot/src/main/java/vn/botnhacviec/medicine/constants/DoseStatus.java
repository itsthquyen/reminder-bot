package vn.botnhacviec.medicine.constants;

public enum DoseStatus {
    /** Đã nhắc, chưa biết uống chưa. */
    DUE,
    TAKEN,
    /** Người dùng bảo bỏ liều. */
    SKIPPED,
    /** Người dùng báo đã quên. */
    MISSED
}
