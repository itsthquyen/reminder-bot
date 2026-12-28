package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.IncomingMessage.Mention;
import vn.botnhacviec.channel.telegram.TelegramProperties;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.service.GroupFactsService;
import vn.botnhacviec.user.domain.Workspace;
import java.time.LocalDate;

@Service
public class GroupFactsServiceImpl implements GroupFactsService {

    private final TimeProvider time;
    private final TelegramProperties telegram;

    public GroupFactsServiceImpl(TimeProvider time, TelegramProperties telegram) {
        this.time = time;
        this.telegram = telegram;
    }

    @Override
    public boolean isBot(Mention m) {
        String me = telegram.username();
        return me != null && !me.isBlank() && me.equalsIgnoreCase(m.username());
    }

    @Override
    public LocalDate today(Workspace ws) {
        return time.nowIn(ws.zone()).toLocalDate();
    }

    @Override
    public String botName() {
        return telegram.username();
    }
}
