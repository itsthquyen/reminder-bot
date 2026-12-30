package vn.botnhacviec.feature.service;

import vn.botnhacviec.feature.constants.NoticeTopic;

/** Một loại tin bot tự gửi. Câu “bật tự động” và bảng bật tắt đọc danh sách này, nên thêm loại mới chỉ cần thêm một lớp. */
public interface AutoNotice {

    NoticeTopic topic();

    /** Chủ bot có tắt hẳn phần này không. */
    default boolean available() {
        return true;
    }

    boolean on(long userId);

    void turn(long userId, boolean on);

    /** Gửi khi nào, ví dụ “20:00 Chủ nhật”. */
    String when(long userId);
}
