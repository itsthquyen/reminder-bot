package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.conversation.service.SharedPhraseService;
import vn.botnhacviec.conversation.service.TeachingButtonService;
import vn.botnhacviec.user.dto.UserContext;

import java.util.Optional;

@Service
public class TeachingButtonServiceImpl implements TeachingButtonService {

    private static final String TEACH = "teach:";
    private static final String LEARN = "learn:";
    private static final String SHARE = "share:";

    private final PhraseTeachingService coach;
    private final SharedPhraseService shared;

    public TeachingButtonServiceImpl(PhraseTeachingService coach, SharedPhraseService shared) {
        this.coach = coach;
        this.shared = shared;
    }

    @Override
    public Optional<String> press(UserContext context, boolean privateChat, String data) {
        long user = context.user().getId();
        long account = context.account().getId();
        if (data.startsWith(TEACH)) return Optional.of(privateChat ? coach.start(user, account, data) : ConversationMessages.CHI_DAY_BOT_TRONG_CHAT);
        if (data.startsWith(LEARN)) return Optional.of(privateChat ? coach.press(user, account, data) : ConversationMessages.CHI_DAY_BOT_TRONG_CHAT);
        if (!data.startsWith(SHARE)) return Optional.empty();
        if (!privateChat) return Optional.of(ConversationMessages.CHI_GUI_CAU_TRONG_CHAT);
        return Optional.of(coach.unclear(user, account, data).map(p -> shared.send(user, p)).orElse(ConversationMessages.NUT_DA_HET_HAN_NHAN));
    }
}
