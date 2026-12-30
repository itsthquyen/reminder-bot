package vn.botnhacviec.autoledger.dto;

/**
 * Khoản cố định đọc được từ một câu nói.
 *
 * @param day  ngày trong tháng, 0 khi câu xin tự ghi mà chưa nói ngày nào
 * @param auto người dùng đã nói rõ là muốn bot tự ghi
 */
public record FixedWish(String title, long amount, int day, boolean auto) {

    private static final String BAR = "\\|";
    private static final int PARTS = 3;

    public FixedWish on(int chosen) {
        return new FixedWish(title, amount, chosen, auto);
    }

    /** Ghi thành một chuỗi để nhớ trong lúc chờ người dùng chọn. */
    public String pack() {
        return amount + "|" + day + "|" + title;
    }

    public static FixedWish unpack(String packed) {
        String[] parts = packed.split(BAR, PARTS);
        return new FixedWish(parts[2], Long.parseLong(parts[0]), Integer.parseInt(parts[1]), false);
    }
}
