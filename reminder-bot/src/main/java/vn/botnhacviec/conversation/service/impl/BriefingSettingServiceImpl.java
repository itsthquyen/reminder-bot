package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.BriefingSettingMessages;
import vn.botnhacviec.conversation.constants.BriefingSettingPatterns;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.service.BriefingSettingService;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.messaging.dto.ChatReply;
import vn.botnhacviec.messaging.utils.ReplyBuilder;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.service.UserService;

import java.time.LocalTime;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;

@Service
public class BriefingSettingServiceImpl implements BriefingSettingService {

    private final UserService users;

    public BriefingSettingServiceImpl(UserService users) {
        this.users = users;
    }

    @Override
    public void briefing(AppUser user, String arg, ChatReply reply) {
        if (isOff(arg)) {
            users.updateBriefing(user.getId(), null, null);
            reply.send(ReplyBuilder.text(BriefingSettingMessages.DA_TAT_BAN_TIN_CA));
            return;
        }
        String[] times = arg.strip().split("\\s+");
        if (times.length == 2) {
            LocalTime morning = ChatInputParser.clock(times[0]).orElse(null);
            LocalTime evening = times[1].equals(ConversationWords.GIU) ? Optional.ofNullable(user.getBriefingEvening()).orElse(LocalTime.of(21, 0))
                    : ChatInputParser.clock(times[1]).orElse(null);
            if (morning != null && morning.isBefore(LocalTime.NOON)
                    && evening != null && !evening.isBefore(LocalTime.NOON)) {
                users.updateBriefing(user.getId(), morning, evening);
                reply.send(ReplyBuilder.text(BriefingSettingMessages.DA_BAT_BAN_TIN_CA.formatted(morning, evening)));
                return;
            }
        }
        String state = user.getBriefingMorning() == null ? BriefingSettingMessages.DANG_TAT
                : BriefingSettingMessages.VA.formatted(user.getBriefingMorning(), user.getBriefingEvening());
        reply.send(ReplyBuilder.text(BriefingSettingMessages.BAN_TIN_CA_NHAN_DUNG.formatted(state)));
    }

    @Override
    public void digest(AppUser user, String arg, ChatReply reply) {
        if (user.getBriefingMorning() != null) {
            reply.send(ReplyBuilder.text(BriefingSettingMessages.BAN_DANG_DUNG_TIN_CA));
            return;
        }
        if (isOff(arg)) {
            users.updateDigest(user.getId(), null);
            reply.send(ReplyBuilder.text(BriefingSettingMessages.DA_TAT_TOM_BUOI_SANG));
            return;
        }
        Optional<LocalTime> t = ChatInputParser.clock(arg);
        if (t.isEmpty()) {
            reply.send(ReplyBuilder.text(BriefingSettingMessages.GO_TOMTAT_KEM_GIO_VI));
            return;
        }
        users.updateDigest(user.getId(), t.get());
        reply.send(ReplyBuilder.text(BriefingSettingMessages.MOI_SANG_LUC_MINH_SE.formatted(VnFormat.time(t.get()))));
    }

    @Override
    public void quiet(AppUser user, String arg, ChatReply reply) {
        if (isOff(arg)) {
            users.updateQuiet(user.getId(), null, null);
            reply.send(ReplyBuilder.text(BriefingSettingMessages.DA_TAT_GIO_YEN_LANG));
            return;
        }
        Matcher m = BriefingSettingPatterns.RANGE.matcher(arg.toLowerCase(Locale.ROOT));
        Optional<LocalTime> from = m.matches() ? ChatInputParser.clock(m.group(1)) : Optional.empty();
        Optional<LocalTime> to = m.matches() ? ChatInputParser.clock(m.group(2)) : Optional.empty();
        if (from.isEmpty() || to.isEmpty() || from.get().equals(to.get())) {
            reply.send(ReplyBuilder.text(BriefingSettingMessages.GO_YENLANG_TU_DEN_VI));
            return;
        }
        users.updateQuiet(user.getId(), from.get(), to.get());
        reply.send(ReplyBuilder.text(BriefingSettingMessages.TU_DEN_MINH_SE_KHONG.formatted(VnFormat.time(from.get()),
                VnFormat.time(to.get()), VnFormat.time(to.get()))));
    }

    private static boolean isOff(String arg) {
        String a = arg.strip().toLowerCase(Locale.ROOT);
        return a.equals(ConversationWords.TAT) || a.equals(BriefingSettingMessages.TAT) || a.equals(ConversationWords.OFF);
    }
}
