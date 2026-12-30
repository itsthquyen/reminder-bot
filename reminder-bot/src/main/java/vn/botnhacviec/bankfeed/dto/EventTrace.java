package vn.botnhacviec.bankfeed.dto;

import vn.botnhacviec.bankfeed.constants.BankFeedConstants;

/**
 * Dấu vết của một tin báo. Chỉ dùng để nhận ra tin trùng và tiền chuyển giữa hai tài khoản của cùng một người.
 *
 * @param bank    ngân hàng đọc được trong tin, null nếu không rõ
 * @param account mấy số cuối của tài khoản hoặc thẻ, null nếu tin không ghi
 * @param minute  phút trong ngày ghi trong tin, null nếu tin không ghi
 * @param balance số dư sau giao dịch, null nếu tin không ghi
 */
public record EventTrace(String bank, String account, Integer minute, Long balance) {

    public static final EventTrace NONE = new EventTrace(null, null, null, null);
    private static final String BAR = "\\|";
    private static final int PARTS = 4;

    public String pack() {
        return text(bank) + "|" + text(account) + "|" + text(minute) + "|" + text(balance);
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString();
    }

    public static EventTrace unpack(String packed) {
        if (packed == null) return NONE;
        String[] parts = packed.split(BAR, PARTS);
        return new EventTrace(orNull(parts[0]), orNull(parts[1]), parts[2].isEmpty() ? null : Integer.valueOf(parts[2]),
                parts[3].isEmpty() ? null : Long.valueOf(parts[3]));
    }

    private static String orNull(String part) {
        return part.isEmpty() ? null : part;
    }

    /** Cùng tiền, cùng chiều rồi, đây có phải là một giao dịch được báo hai lần không: SMS lẫn ứng dụng, hoặc Android đăng lại thông báo. */
    public boolean repeats(EventTrace earlier, long secondsApart) {
        // Hai giao dịch thật thì số dư sau mỗi lần khác nhau
        if (balance != null && earlier.balance != null && !balance.equals(earlier.balance)) return false;
        if (account != null && earlier.account != null && !account.equals(earlier.account)) return false;
        if (minute != null && earlier.minute != null) return Math.abs(minute - earlier.minute) <= 1;
        return secondsApart <= BankFeedConstants.REPEAT_SECONDS;
    }

    /** Chắc chắn là hai tài khoản khác nhau. Không đủ thông tin thì trả về false. */
    public boolean otherAccount(EventTrace other) {
        if (account != null && other.account != null && !account.equals(other.account)) return true;
        return bank != null && other.bank != null && !bank.equals(other.bank);
    }
}
