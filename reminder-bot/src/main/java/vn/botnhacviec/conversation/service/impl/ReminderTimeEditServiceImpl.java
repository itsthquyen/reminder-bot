package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.ItemActions;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.ItemEditMessages;
import vn.botnhacviec.conversation.constants.ItemEditPatterns;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.service.ReminderTimeEditService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.utils.FollowUpText;
import vn.botnhacviec.conversation.utils.ItemEditText;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TalkWords;
import vn.botnhacviec.messaging.utils.ReplyBuilder;
import vn.botnhacviec.reminder.constants.ReminderConstants;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class ReminderTimeEditServiceImpl implements ReminderTimeEditService {

    private final ReminderService reminders;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;
    private final ReminderDraftService plans;
    private final ShownItemMemoryService shownItemMemoryService;

    public ReminderTimeEditServiceImpl(ReminderService reminders, VietnameseTimeParser parser, TimeProvider time,
            ReminderDraftService plans, ShownItemMemoryService shownItemMemoryService) {
        this.reminders = reminders;
        this.parser = parser;
        this.time = time;
        this.plans = plans;
        this.shownItemMemoryService = shownItemMemoryService;
    }

    @Override
    public Optional<OutgoingMessage> changeTime(AppUser user, Long account, long id, String value,Instant shown) {
        var target = reminders.upcoming(user.getId()).stream().filter(r -> r.getId() == id).findFirst();
        if (target.isEmpty()) {
            shownItemMemoryService.clear(account);
            return ItemEditText.say(ItemEditMessages.LICH_NAY_KHONG_CON_CHO_2);
        }
        var now = time.nowIn(user.zone());
        var old = LocalDateTime.ofInstant(target.get().getEventAt(), user.zone());
        // “Dịch sang thứ 2” có dấu thì “sang” không phải buổi sáng
        String input = ChatLanguage.reminder(FollowUpText.plain(value) ? value : ItemEditPatterns.MOVE_TO.matcher(value).replaceAll(" "));
        ParseResult parsed = parser.parse(input, now);
        if (parsed.error() == ParseResult.Error.PAST) return Optional.of(ReplyBuilder.past());
        if (parsed.error() == ParseResult.Error.INVALID) return Optional.of(ReplyBuilder.invalidTime());
        if (!parsed.ok()) {
            if (value.length() > ReminderConstants.MAX_CONTENT || !old.isAfter(now)) return ItemEditText.say(ItemEditMessages.BAN_GUI_LAI_NOI_DUNG);
            parsed = new ParseResult(old, null, null, value, false, null);
        }
        LocalDateTime event = parsed.eventAt();
        // “Đổi lại thành ấy 16h đi”: chữ thừa không phải tên việc mới, và chỉ nêu giờ thì giữ nguyên ngày
        boolean nameless = parsed.content() != null && TalkWords.namesNoTask(parsed.content());
        var said = nameless ? FollowUpText.timed(input) : null;
        if (ItemEditPatterns.CLOCK.matcher(ChatLanguage.fold(input)).matches() || said != null && said.clock() && !said.date()) event =
                old.with(event.toLocalTime());
        else if (parsed.timeDefaulted()) event = event.with(old.toLocalTime());
        if (!event.isAfter(now) && !target.get().isRecurring()) return Optional.of(ReplyBuilder.past());
        var update = new ParseResult(event, parsed.recurrence(), parsed.remindBefore(), nameless ? target.get().getContent() : parsed.content(), false, null);
        var changed = reminders.editUnchanged(user, id, update,shown);
        if (changed.isEmpty()) return ItemEditText.say(ItemEditMessages.LICH_DA_THAY_DOI_HOAC);
        shownItemMemoryService.reminder(account, id);
        var r = changed.get();
        return Optional.of(ItemActions.reminder(ItemEditMessages.DA_SUA_LICH.formatted(r.getContent(),
                VnFormat.when(LocalDateTime.ofInstant(r.getEventAt(), user.zone()), now.toLocalDate()),
                plans.conflict(user,LocalDateTime.ofInstant(r.getEventAt(), user.zone()),id)), id));
    }
}
