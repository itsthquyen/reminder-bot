package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.service.OpenDraftService;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.personalitem.service.PersonalItemConversationService;

@Service
public class OpenDraftServiceImpl implements OpenDraftService {

    private final PersonalItemConversationService organizer;
    private final ReminderDraftService plans;

    public OpenDraftServiceImpl(PersonalItemConversationService organizer, ReminderDraftService plans) {
        this.organizer = organizer;
        this.plans = plans;
    }

    @Override
    public void clear(long account) {
        organizer.clear(account);
        plans.clear(account);
    }
}
