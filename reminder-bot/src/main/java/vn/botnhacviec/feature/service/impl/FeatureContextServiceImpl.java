package vn.botnhacviec.feature.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.conversation.constants.FocusSlot;
import vn.botnhacviec.conversation.service.ConversationFocusService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.service.FeatureContextService;

import java.util.Optional;

@Service
public class FeatureContextServiceImpl implements FeatureContextService {

    private final ConversationFocusService focus;
    private final TimeProvider time;

    public FeatureContextServiceImpl(ConversationFocusService focus, TimeProvider time) {
        this.focus = focus;
        this.time = time;
    }

    @Override
    public Optional<FeatureContext> current(long accountId) {
        return Optional.ofNullable(focus.get(accountId, FocusSlot.FEATURE, FeatureContext.class));
    }

    @Override
    public void open(long accountId, FeatureKind kind, String step, String value) {
        focus.put(accountId, FocusSlot.FEATURE, new FeatureContext(kind, step, value),
                time.now().getEpochSecond() + TalkTimeouts.CONTEXT_SECONDS);
    }

    @Override
    public void close(long accountId) {
        focus.clear(accountId, FocusSlot.FEATURE);
    }
}
