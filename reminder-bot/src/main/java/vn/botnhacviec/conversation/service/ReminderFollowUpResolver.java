package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.service.EverydayPhraseService.*;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.time.*;
import java.util.*;

public interface ReminderFollowUpResolver {

    PhraseStep fired(AppUser user, long account, RecentItem recent, String s, String g, String f, LocalDateTime now, boolean chosen);

    PhraseStep reminder(UserContext ctx, long account, RecentItem recent, String s, String g, String raw, LocalDateTime now, boolean talking);
}
