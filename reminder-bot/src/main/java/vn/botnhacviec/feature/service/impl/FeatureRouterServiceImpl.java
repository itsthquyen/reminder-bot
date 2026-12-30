package vn.botnhacviec.feature.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.constants.FeatureConstants;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.IntentBoundary;
import vn.botnhacviec.feature.dto.FeatureActed;
import vn.botnhacviec.feature.dto.FeatureFailed;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.dto.FeatureUsed;
import vn.botnhacviec.feature.service.AbsorbGuardService;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.user.dto.UserContext;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

@Service
public class FeatureRouterServiceImpl implements FeatureRouterService {

    private static final Logger log = LoggerFactory.getLogger(FeatureRouterServiceImpl.class);

    private final List<FeatureHandler> handlers;
    private final FeatureContextService contexts;
    private final TimeProvider time;
    private final ApplicationEventPublisher events;
    private final AbsorbGuardService guard;

    public FeatureRouterServiceImpl(List<FeatureHandler> handlers, FeatureContextService contexts, TimeProvider time,
                                    ApplicationEventPublisher events, AbsorbGuardService guard, @Value("${app.features.disabled:}") Set<String> disabled) {
        this.handlers = handlers.stream().filter(h -> !disabled.contains(h.kind().key()))
                .sorted(Comparator.comparing(FeatureHandler::kind)).toList();
        this.contexts = contexts;
        this.time = time;
        this.events = events;
        this.guard = guard;
    }

    @Override
    public Optional<FeatureResult> route(UserContext context, String text) {
        if (text.length() > FeatureConstants.MAX_COMMAND_LENGTH) return Optional.empty();
        var message = FeatureMessage.of(context, text, time.nowIn(context.user().zone()));
        if (message.text().isEmpty()) return Optional.empty();
        var talking = contexts.current(message.accountId());
        var clarification=IntentBoundary.clarify(text,
                talking.filter(c->c.kind()==FeatureKind.TRANSFER_QR).isPresent());
        if(clarification!=null) return announce(message,FeatureResult.ask(clarification));
        if (talking.isPresent()) for (var handler : handlers) {
            if (handler.kind() != talking.get().kind()) continue;
            var result = attempt(handler, () -> handler.followUp(message, talking.get()));
            if (result.isPresent()) return announce(message, handler, result.get());
        }
        for (var handler : handlers) {
            var result = attempt(handler, () -> handler.handle(message));
            if (result.isPresent()) return announce(message, handler, result.get());
        }
        if (talking.isPresent() && !guard.isOrder(talking.get().kind(), text)) for (var handler : handlers) {
            if (handler.kind() != talking.get().kind()) continue;
            var result = attempt(handler, () -> handler.absorb(message, talking.get()));
            if (result.isPresent()) return announce(message, result.get());
        }
        return Optional.empty();
    }

    @Override
    public Optional<FeatureResult> receive(UserContext context, String caption, String fileName, byte[] data) {
        var message = FeatureMessage.of(context, caption == null ? "" : caption, time.nowIn(context.user().zone()));
        for (var handler : handlers) {
            var result = attempt(handler, () -> handler.receive(message, fileName, data));
            if (result.isPresent()) return announce(message, result.get());
        }
        return Optional.empty();
    }

    @Override
    public Optional<FeatureResult> press(UserContext context, String data) {
        String[] parts = data.split(":", 3);
        if (parts.length < 3) return Optional.empty();
        var message = FeatureMessage.of(context, parts[2], time.nowIn(context.user().zone()));
        return handlers.stream().filter(h -> h.kind().key().equals(parts[1])).findFirst()
                .flatMap(h -> h.press(message, parts[2]).flatMap(result -> announce(message, h, result)));
    }

    /** Một tính năng lỗi thì bỏ qua nó, để người dùng vẫn được trả lời. */
    private Optional<FeatureResult> attempt(FeatureHandler handler, Supplier<Optional<FeatureResult>> work) {
        try {
            return work.get();
        } catch (RuntimeException e) {
            log.error("Tính năng {} lỗi khi đọc câu", handler.kind().key(), e);
            events.publishEvent(new FeatureFailed(handler.kind(), e));
            return Optional.empty();
        }
    }

    private Optional<FeatureResult> announce(FeatureMessage message, FeatureHandler used, FeatureResult result) {
        events.publishEvent(new FeatureUsed(message.userId(), used.kind()));
        return announce(message, result);
    }

    private Optional<FeatureResult> announce(FeatureMessage message, FeatureResult result) {
        events.publishEvent(new FeatureActed(message.accountId(), result));
        return Optional.of(result);
    }
}
