package vn.botnhacviec.conversation.dto;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;
import java.time.LocalDateTime;

/** Câu đang đọc ở lớp hiểu câu thường ngày, và những gì các bước trước đã biết. */
public final class EarlySentence {
    public final UserContext ctx;
    public final String raw;
    public final boolean quoted;
    public AppUser user;
    public long account;
    public String text;
    public String s;
    public String f;
    public String low;
    public boolean question;
    public long uid;
    public LocalDateTime now;
    public PhraseStep step;

    public EarlySentence(UserContext ctx, String raw, boolean quoted) {
        this.ctx = ctx;
        this.raw = raw;
        this.quoted = quoted;
    }
}
