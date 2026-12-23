package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.SharedPhrase;

import java.util.List;

/**
 * Câu bot chưa hiểu mà người dùng tự bấm "Gửi câu này để dạy bot". Không tự thu thập: không bấm thì không lưu.
 * Số dài, liên hệ và tên riêng được che trước khi lưu. Người quản trị xem được câu, không thấy ai gửi.
 */
public interface SharedPhraseService {


    String send(long uid, String raw);

    String withdraw(long uid);

    /** Danh sách cho người quản trị, không kèm người gửi. */
    List<SharedPhrase> all(int limit);

    void remove(long id);

    void expire();
}
