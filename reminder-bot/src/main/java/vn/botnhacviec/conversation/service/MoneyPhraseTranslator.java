package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.user.domain.AppUser;

import java.time.*;
import java.util.*;

public interface MoneyPhraseTranslator {

    /** Chữ nhận từ giọng nói: bỏ tiếng ngập ngừng, lấy số nói lại sau cùng, rồi dịch sang câu bot quen đọc. Nhiều khoản tiền thì mỗi khoản một dòng. */
    String heardAs(String raw, LocalDate today);

    PhraseStep questions(AppUser user, long account, String s, String f, String low, LocalDate today);

    PhraseStep biggest(long uid, long account, String when, LocalDate today);

    // ------------------------------------------------------------------ sửa khoản vừa ghi
    PhraseStep moneyEdits(AppUser user, long account, String s, String f, LocalDate today, boolean question);

    /** "mình cũng mua luôn cái áo đó rồi" sau khi vừa nói giá: hỏi lại đúng giá đó, chỉ ghi khi người dùng xác nhận. */
    PhraseStep bought(long account, String s, String f);

    PhraseStep money(long uid, long account, String s, String f, String low, boolean question, LocalDate today);
}
