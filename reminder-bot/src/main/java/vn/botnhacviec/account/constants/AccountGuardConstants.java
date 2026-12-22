package vn.botnhacviec.account.constants;

public final class AccountGuardConstants {

    /** Mở khóa bằng PIN thì dùng được trong bao lâu, và khóa lại bao lâu khi nhập sai nhiều lần. */
    public static final long UNLOCK_SECONDS = 15 * 60;

    private AccountGuardConstants() {
    }
}
