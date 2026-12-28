package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.ReadingTurn;

/** Hỏi thời tiết và tin tức. */
public interface DailyQuestionService {

    boolean dailyInfo(ReadingTurn t, String text);
}
