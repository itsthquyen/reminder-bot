package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.dto.ReadingTurn;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.DailyQuestionService;
import vn.botnhacviec.daily.service.DailyInfoService;

@Service
public class DailyQuestionServiceImpl implements DailyQuestionService {

    private final DailyInfoService dailyInfo;
    private final ConversationMemoryService conversationMemoryService;

    public DailyQuestionServiceImpl(DailyInfoService dailyInfo, ConversationMemoryService conversationMemoryService) {
        this.dailyInfo = dailyInfo;
        this.conversationMemoryService = conversationMemoryService;
    }

    @Override
    public boolean dailyInfo(ReadingTurn t, String text) {
        var daily = dailyInfo.reply(t.uid(), t.user().zone(), text);
        if (daily.isEmpty()) return false;
        conversationMemoryService.touchedDaily(t.account(), text, daily.get());
        t.say(daily.get());
        return true;
    }
}
