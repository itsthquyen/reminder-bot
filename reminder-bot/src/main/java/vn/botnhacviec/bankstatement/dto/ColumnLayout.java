package vn.botnhacviec.bankstatement.dto;

/**
 * Vị trí các cột, tính từ 0; -1 là không có.
 *
 * @param amount cột số tiền có dấu, dùng khi không tách tiền ra và tiền vào
 */
public record ColumnLayout(int date, int content, int out, int in, int amount) {

    public boolean usable() {
        return date >= 0 && content >= 0 && (out >= 0 || in >= 0 || amount >= 0);
    }
}
