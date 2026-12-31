package vn.botnhacviec.aihelp.service;

import vn.botnhacviec.aihelp.dto.PhraseLesson;

import java.util.List;

/** Nơi cất các câu lạ mà người dùng đã bấm Đúng, để lần sau không phải hỏi AI nữa. */
public interface PhraseMemory {

    /** Câu quá dài hoặc có mật khẩu thì không nhớ. Đã đủ số câu thì bỏ câu cũ nhất. */
    void remember(long userId, PhraseLesson lesson);

    /** Mới nhất trước. */
    List<PhraseLesson> lessons(long userId);
}
