package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.ReadingTurn;
/** Câu về tiền và các lệnh gõ bằng dấu /. */
public interface MoneyTurnService {

    /** Lệnh gõ bằng dấu / và yêu cầu nhờ AI tách nhiều khoản. False nếu câu không phải lệnh. */
    boolean command(ReadingTurn t, String text);

    boolean money(ReadingTurn t, String text);
}
