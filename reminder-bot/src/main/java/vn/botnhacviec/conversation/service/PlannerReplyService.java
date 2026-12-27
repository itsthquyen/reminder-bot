package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.user.dto.UserContext;

/** Nối menu /plan với cuộc trò chuyện. */
public interface PlannerReplyService {

    /** Chat riêng: trả lời nếu câu này thuộc kế hoạch. */
    boolean said(UserContext user, IncomingMessage message, ChannelAdapter adapter);

    void press(UserContext user, IncomingMessage callback, ChannelAdapter adapter);
}
