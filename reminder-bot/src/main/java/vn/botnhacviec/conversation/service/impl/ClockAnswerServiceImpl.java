package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.PlainQuestionMessages;
import vn.botnhacviec.conversation.constants.WorldClockPlaces;
import vn.botnhacviec.conversation.service.ClockAnswerService;
import vn.botnhacviec.feature.dto.FeatureMessage;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.conversation.constants.PlainQuestionPatterns.*;

@Service
public class ClockAnswerServiceImpl implements ClockAnswerService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final TimeProvider time;

    public ClockAnswerServiceImpl(TimeProvider time) {
        this.time = time;
    }

    @Override
    public Optional<String> answer(FeatureMessage message) {
        String said = message.folded();
        if (NOT_A_CLOCK_QUESTION.matcher(said).matches()) return Optional.empty();
        if (TODAY_DATE.matcher(said).matches()) return Optional.of(PlainQuestionMessages.TODAY.formatted(VnFormat.dayName(message.today()
                .getDayOfWeek()), DAY.format(message.today())));
        if (!ASK_TIME.matcher(said).matches()) return Optional.empty();
        for (var place : WorldClockPlaces.ZONES.entrySet()) {
            Matcher name = place.getKey().matcher(said);
            if (!name.find()) continue;
            LocalDateTime there = time.nowIn(place.getValue());
            String where = PLACE_PREFIX.matcher(message.text().substring(name.start(), name.end())).replaceFirst("");
            return Optional.of(PlainQuestionMessages.TIME_THERE.formatted(where, VnFormat.time(there.toLocalTime()),
                    VnFormat.dayName(there.getDayOfWeek()), DAY.format(there.toLocalDate()), difference(message.now(), there)));
        }
        if (SOMEWHERE_ELSE.matcher(said).matches()) return Optional.of(PlainQuestionMessages.UNKNOWN_PLACE);
        return Optional.of(PlainQuestionMessages.TIME_HERE.formatted(VnFormat.time(message.now().toLocalTime()),
                VnFormat.dayName(message.today().getDayOfWeek()), DAY.format(message.today())));
    }

    private static String difference(LocalDateTime here, LocalDateTime there) {
        long minutes = Math.round(Duration.between(here, there)
                .toMinutes() / (double) ConversationLimits.ZONE_STEP_MINUTES) * ConversationLimits.ZONE_STEP_MINUTES;
        return minutes == 0 ? "" : (minutes > 0 ? PlainQuestionMessages.AHEAD : PlainQuestionMessages.BEHIND).formatted(VnFormat.duration(Math.abs(minutes)));
    }
}
