package vn.botnhacviec.bankstatement.constants;

public enum StatementRowState {
    /** Sẽ ghi khi người dùng đồng ý. */
    READY,
    /** Có thể đã ghi tay, hoặc đã nhập từ tệp trước. */
    DUPLICATE,
    EXCLUDED,
    DONE
}
