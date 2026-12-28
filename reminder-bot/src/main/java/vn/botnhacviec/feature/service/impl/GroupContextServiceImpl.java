package vn.botnhacviec.feature.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.domain.GroupTalk;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.repository.GroupTalkRepository;
import vn.botnhacviec.feature.service.GroupContextService;

import java.util.Optional;

@Service
@Transactional
public class GroupContextServiceImpl implements GroupContextService {

    private final GroupTalkRepository talks;
    private final TimeProvider time;

    public GroupContextServiceImpl(GroupTalkRepository talks, TimeProvider time) {
        this.talks = talks;
        this.time = time;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FeatureContext> current(long workspaceId) {
        return talks.findById(workspaceId).filter(t -> t.getExpiresAt() > time.now().getEpochSecond())
                .map(t -> new FeatureContext(t.getKind(), t.getStep(), t.getTalkValue()));
    }

    @Override
    public void open(long workspaceId, FeatureKind kind, String step, String value) {
        long until = time.now().getEpochSecond() + TalkTimeouts.CONTEXT_SECONDS;
        var talk = talks.findById(workspaceId).orElseGet(() -> new GroupTalk(workspaceId, kind, step, value, until));
        talk.setKind(kind);
        talk.setStep(step);
        talk.setTalkValue(value);
        talk.setExpiresAt(until);
        talks.save(talk);
    }

    @Override
    public void close(long workspaceId) {
        talks.findById(workspaceId).ifPresent(talks::delete);
    }
}
