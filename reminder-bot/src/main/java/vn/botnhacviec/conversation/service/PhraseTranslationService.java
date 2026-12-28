package vn.botnhacviec.conversation.service;

import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.conversation.dto.EarlySentence;
import vn.botnhacviec.conversation.dto.PhraseStep;

/** Hỏi lần lượt từng bộ hiểu câu: tiền, cài đặt, lời nhắc, lịch, câu hỏi, sổ tay. */
public interface PhraseTranslationService {

    Decision<PhraseStep> translate(EarlySentence turn);
}
