package vn.botnhacviec.teamfund.constants;

public enum FundEntryKind {
    /** Tiền có sẵn lúc lập quỹ. */
    OPENING(1),
    PAYMENT(1),
    EXPENSE(-1),
    /** Trả lại cho một người. */
    REFUND(-1),
    /** Có người ứng tiền túi trước; tiền quỹ chưa đổi cho tới khi hoàn. */
    ADVANCE(0);

    private final int sign;

    FundEntryKind(int sign) {
        this.sign = sign;
    }

    /** Tác động lên số dư của quỹ. */
    public int sign() {
        return sign;
    }
}
