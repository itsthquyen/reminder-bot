package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.ChatReply;
import vn.botnhacviec.user.domain.AppUser;

public interface BriefingSettingService {

    void briefing(AppUser user, String arg, ChatReply reply);

    void digest(AppUser user, String arg, ChatReply reply);

    void quiet(AppUser user, String arg, ChatReply reply);
}
