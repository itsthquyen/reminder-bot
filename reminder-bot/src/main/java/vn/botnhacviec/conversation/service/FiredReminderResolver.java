package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.focus.dto.RecentItem;
import vn.botnhacviec.user.domain.AppUser;
import java.time.LocalDateTime;

/** Trả lời ngay sau khi bot vừa nhắc: "xong rồi", "15 phút nữa nhắc lại". */
public interface FiredReminderResolver {

    PhraseStep fired(AppUser user, long account, RecentItem recent, String s, String g, String f, LocalDateTime now, boolean chosen);
}
