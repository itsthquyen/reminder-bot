package vn.botnhacviec.bankstatement.constants;

public enum StatementRowKind {
    NORMAL,
    /** Chuyển giữa hai tài khoản của mình, rút tiền mặt, gửi tiết kiệm: không phải chi. */
    OWN_TRANSFER,
    /** Người bán trả lại tiền. */
    REFUND,
    /** Trả nợ hoặc người khác trả nợ mình. */
    DEBT_PAYMENT
}
