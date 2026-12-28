package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;
import vn.botnhacviec.language.utils.ChatLanguage;


/** Đọc xong mà câu vẫn còn giờ hoặc chu kỳ chưa hiểu thì báo sai, không đoán bừa. */
public final class LeftoverTimeRule implements TimeRule {

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        boolean leftover = sentence.find(VietnameseTimeParserPatterns.TIME_HM, x -> true) != null
                || sentence.find(VietnameseTimeParserPatterns.TIME_COLON, x -> true) != null
                || sentence.find(VietnameseTimeParserPatterns.INTERVAL, x -> true) != null
                || draft.freq != null && VietnameseTimeParserPatterns.TRU_THU_CHU_NHAT.matcher(ChatLanguage.fold(sentence.content())).matches();
        if (leftover) draft.reject();
    }
}
