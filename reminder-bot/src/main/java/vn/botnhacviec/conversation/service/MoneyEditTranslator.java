package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.user.domain.AppUser;
import java.time.LocalDate;

/** Hiểu câu sửa khoản đã ghi: đổi tiền, ngày, danh mục, tên. */
public interface MoneyEditTranslator {

    PhraseStep moneyEdits(AppUser user, long account, String s, String f, LocalDate today, boolean question);
}
