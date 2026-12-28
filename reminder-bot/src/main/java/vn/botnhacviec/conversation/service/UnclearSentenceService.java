package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.dto.ReadingTurn;
/** Câu bot chưa hiểu. */
public interface UnclearSentenceService {

    /** Ghi nhận là chưa hiểu, rồi mời người dùng chọn hoặc dạy lại. */
    void ask(ReadingTurn t, String text, boolean question, OutgoingMessage plain);
}
