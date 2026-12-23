package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.TalkTopic;
import vn.botnhacviec.conversation.service.EverydayPhraseService.*;
import vn.botnhacviec.user.domain.AppUser;

import java.time.*;
import java.util.*;

public interface TopicFollowUpResolver {

    // ------------------------------------------------------------------ hỏi nối: "còn hôm qua?"
    PhraseStep topic(AppUser user, long account, TalkTopic topic, String s, String g, LocalDateTime now);
}
