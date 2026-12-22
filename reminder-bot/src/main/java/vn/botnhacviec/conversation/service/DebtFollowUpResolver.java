package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.service.EverydayPhraseService.*;

import java.time.*;
import java.util.*;

public interface DebtFollowUpResolver {

    PhraseStep debt(long uid, long account, RecentItem recent, String s, String g, LocalDateTime now);
}
