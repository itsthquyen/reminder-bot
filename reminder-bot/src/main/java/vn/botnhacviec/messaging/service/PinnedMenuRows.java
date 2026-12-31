package vn.botnhacviec.messaging.service;

import java.util.List;

/** Các nút riêng của từng người, thêm vào đầu bàn phím menu ghim ở cuối khung chat. */
public interface PinnedMenuRows {

    /** Mỗi hàng là chữ trên các nút; bấm nút nào là gửi đúng chữ đó. */
    List<List<String>> rows(long accountId);
}
