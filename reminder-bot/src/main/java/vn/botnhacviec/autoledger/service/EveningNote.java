package vn.botnhacviec.autoledger.service;

import java.util.Optional;

/** Phần nói thêm ở cuối bảng buổi tối, ví dụ các lần rút tiền mặt không tính là chi. */
public interface EveningNote {

    /** Trả về và coi như đã nói, để tối sau không nói lại. Rỗng khi không có gì. */
    Optional<String> take(long userId);
}
