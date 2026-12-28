package vn.botnhacviec.feature.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.constants.FeatureConstants;
import vn.botnhacviec.feature.dto.FeatureActed;
import vn.botnhacviec.feature.dto.FeatureFailed;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.dto.GroupMessage;
import vn.botnhacviec.feature.service.GroupContextService;
import vn.botnhacviec.feature.service.GroupFeatureHandler;
import vn.botnhacviec.feature.service.GroupFeatureRouter;
import vn.botnhacviec.team.service.GroupMemberService;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.service.UserService;

import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

@Service
public class GroupFeatureRouterImpl implements GroupFeatureRouter {

    private static final Logger log = LoggerFactory.getLogger(GroupFeatureRouterImpl.class);
    private static final int PARTS = 3;

    private final List<GroupFeatureHandler> handlers;
    private final GroupContextService contexts;
    private final GroupMemberService members;
    private final UserService users;
    private final TeamService team;
    private final TimeProvider time;
    private final ApplicationEventPublisher events;
    private final ZoneId zone;

    public GroupFeatureRouterImpl(List<GroupFeatureHandler> handlers, GroupContextService contexts, GroupMemberService members,
            UserService users, TeamService team, TimeProvider time,
                                  ApplicationEventPublisher events, @Value("${app.default-timezone:Asia/Ho_Chi_Minh}") String timezone,
                                          @Value("${app.features.disabled:}") Set<String> disabled) {
        this.handlers = handlers.stream().filter(h -> !disabled.contains(h.kind().key())).sorted(Comparator.comparing(GroupFeatureHandler::kind)).toList();
        this.contexts = contexts;
        this.members = members;
        this.users = users;
        this.team = team;
        this.time = time;
        this.events = events;
        this.zone = ZoneId.of(timezone);
    }

    /** Chỉ tạo người dùng và nhóm khi có tính năng gọi tới. */
    private GroupMessage read(IncomingMessage source, String text, boolean addressed) {
        var speaker = once(() -> users.resolve(source));
        Supplier<Workspace> group = once(() -> team.ensureGroup(source.channel(), source.externalChatId(), source.chatTitle(), speaker.get().user()));
        return new GroupMessage(FeatureMessage.of(null, text, time.nowIn(zone)), source, addressed, speaker, group);
    }

    private static <T> Supplier<T> once(Supplier<T> work) {
        return new Supplier<>() {
            private T value;

            @Override
            public T get() {
                if (value == null) value = work.get();
                return value;
            }
        };
    }

    @Override
    public Optional<FeatureResult> route(IncomingMessage source, String text, boolean addressed) {
        if (text == null || text.isBlank() || text.length() > FeatureConstants.MAX_COMMAND_LENGTH) return Optional.empty();
        var message = read(source, text, addressed);
        if (message.text().isEmpty()) return Optional.empty();
        var talk = members.group(source.channel(), source.externalChatId()).flatMap(contexts::current);
        if (talk.isPresent()) for (var handler : handlers) {
            if (handler.kind() != talk.get().kind()) continue;
            var result = attempt(handler, () -> handler.followUp(message, talk.get()));
            if (result.isPresent()) return announce(message, result.get());
        }
        for (var handler : handlers) {
            var result = attempt(handler, () -> handler.handle(message));
            if (result.isPresent()) return announce(message, result.get());
        }
        return Optional.empty();
    }

    @Override
    public Optional<FeatureResult> press(IncomingMessage callback) {
        String[] parts = callback.callbackData().split(":", PARTS);
        if (parts.length < PARTS) return Optional.empty();
        var message = read(callback, parts[2], true);
        return handlers.stream().filter(h -> h.kind().key().equals(parts[1])).findFirst()
                .flatMap(h -> attempt(h, () -> h.press(message, parts[2]))).flatMap(r -> announce(message, r));
    }

    private Optional<FeatureResult> attempt(GroupFeatureHandler handler, Supplier<Optional<FeatureResult>> work) {
        try {
            return work.get();
        } catch (RuntimeException e) {
            log.error("Tính năng nhóm {} lỗi khi đọc câu", handler.kind().key(), e);
            events.publishEvent(new FeatureFailed(handler.kind(), e));
            return Optional.empty();
        }
    }

    private Optional<FeatureResult> announce(GroupMessage message, FeatureResult result) {
        UserContext speaker = message.speaker().get();
        events.publishEvent(new FeatureActed(speaker.account().getId(), result));
        return Optional.of(result);
    }
}
