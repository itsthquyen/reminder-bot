package vn.botnhacviec.usualentry.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.messaging.utils.ReplyBuilder;
import vn.botnhacviec.usualentry.constants.UsualEntryCodes;
import vn.botnhacviec.usualentry.constants.UsualEntryConstants;
import vn.botnhacviec.usualentry.constants.UsualEntryMessages;
import vn.botnhacviec.usualentry.constants.UsualEntryPatterns;
import vn.botnhacviec.usualentry.dto.DayEntries;
import vn.botnhacviec.usualentry.service.UsualEntryService;
import vn.botnhacviec.usualentry.utils.UsualEntryView;

import java.time.LocalDate;
import java.util.Optional;

/** “Khoản quen”, “ghi như hôm qua”, và các nút bấm là ghi. */
@Service
public class UsualEntryHandlerImpl implements FeatureHandler {

    private final UsualEntryService usual;

    public UsualEntryHandlerImpl(UsualEntryService usual) {
        this.usual = usual;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.USUAL_ENTRY;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        if (message.question()) return Optional.empty();
        String said = message.folded();
        if (UsualEntryPatterns.BUTTONS_OFF.matcher(said).matches()) return Optional.of(showButtons(message, false));
        if (UsualEntryPatterns.BUTTONS_ON.matcher(said).matches()) return Optional.of(showButtons(message, true));
        if (UsualEntryPatterns.YESTERDAY.matcher(said).matches()) {
            var day = usual.ofDay(message.userId(), message.today().minusDays(1), message.now());
            return Optional.of(FeatureResult.of(UsualEntryCodes.YESTERDAY).with(ResultFields.COUNT, day.count())
                    .say(UsualEntryView.ofDay(day, message.today(), false)));
        }
        if (!UsualEntryPatterns.LIST.matcher(said).matches()) return Optional.empty();
        var left = usual.left(message.userId(), message.now());
        return Optional.of(FeatureResult.of(UsualEntryCodes.LIST).with(ResultFields.COUNT, left.size())
                .say(UsualEntryView.usual(left, usual.any(message.userId(), message.now()))));
    }

    /** Câu trả lời mang theo bàn phím ghim, nên nút hiện ra hay mất đi ngay. */
    private FeatureResult showButtons(FeatureMessage message, boolean on) {
        usual.hideButtons(message.userId(), !on);
        String said = !on ? UsualEntryMessages.BUTTONS_OFF
                : usual.any(message.userId(), message.now()) ? UsualEntryMessages.BUTTONS_ON : UsualEntryMessages.BUTTONS_ON_NONE;
        return FeatureResult.of(on ? UsualEntryCodes.BUTTONS_ON : UsualEntryCodes.BUTTONS_OFF).say(ReplyBuilder.menu(said));
    }

    /** Ghi như người dùng vừa gõ câu đó, nên vẫn hỏi lại khi trùng và vẫn có nút Hoàn tác. */
    @Override
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        var asked = UsualEntryConstants.DATA.matcher(data);
        if (!asked.matches()) return Optional.empty();
        var entry = usual.find(message.userId(), Long.parseLong(asked.group(3)), message.now());
        if (entry.isEmpty()) return Optional.of(FeatureResult.of(UsualEntryCodes.RECORD).say(UsualEntryMessages.GONE));
        String text = entry.get().text();
        return Optional.of(FeatureResult.of(UsualEntryCodes.RECORD).say(rest(message, asked.group(2), text)).run(text));
    }

    /** Danh sách cũ, bỏ khoản vừa bấm. */
    private OutgoingMessage rest(FeatureMessage message, String day, String pressed) {
        long uid = message.userId();
        if (day == null) return UsualEntryView.usual(usual.left(uid, message.now()).stream().filter(e -> !e.text().equals(pressed)).toList(), true);
        var then = usual.ofDay(uid, LocalDate.parse(day), message.now());
        return UsualEntryView.ofDay(new DayEntries(then.day(), then.count(), then.left().stream().filter(e -> !e.text().equals(pressed)).toList(),
                then.unspoken()), message.today(), true);
    }
}
