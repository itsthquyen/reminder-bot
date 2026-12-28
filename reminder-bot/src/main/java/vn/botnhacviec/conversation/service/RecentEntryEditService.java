package vn.botnhacviec.conversation.service;

import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.conversation.dto.MoneyFollowUp;
import vn.botnhacviec.conversation.dto.PhraseStep;

/** Đổi ngày, tên, danh mục của khoản vừa ghi, hoặc hỏi lại khi người dùng nói ghi sai. */
public interface RecentEntryEditService {

    /** Ngày khác: "khoản đó hôm qua". */
    Decision<PhraseStep> anotherDay(MoneyFollowUp turn);

    /** Đổi tên, ghi chú, danh mục. */
    Decision<PhraseStep> changeCurrent(MoneyFollowUp turn);

    /** "ghi sai rồi", hoặc hỏi tổng ngay sau khi ghi. */
    Decision<PhraseStep> askWhat(MoneyFollowUp turn);
}
