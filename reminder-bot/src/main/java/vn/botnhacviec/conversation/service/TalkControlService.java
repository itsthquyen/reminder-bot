package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.ReadingTurn;

/** Câu điều khiển bot: rút lại câu đã góp, quên ngữ cảnh, gọi lại ảnh, dạy cách nói. */
public interface TalkControlService {

    boolean control(ReadingTurn t, String text, String intent);
}
