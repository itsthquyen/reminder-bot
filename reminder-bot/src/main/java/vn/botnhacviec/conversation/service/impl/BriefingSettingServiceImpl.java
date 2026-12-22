package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.dto.ChatReply;
import vn.botnhacviec.conversation.service.BriefingSettingService;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.conversation.utils.ReplyBuilder;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.service.UserService;

import java.time.LocalTime;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class BriefingSettingServiceImpl implements BriefingSettingService {

    private static final Pattern RANGE = Pattern.compile("^(.+?)\\s*(?:-|–|đến|toi|tới)\\s*(.+)$");

    private final UserService users;

    public BriefingSettingServiceImpl(UserService users) {
        this.users = users;
    }

    @Override
    public void briefing(AppUser user, String arg, ChatReply reply) {
        if (isOff(arg)) {
            users.updateBriefing(user.getId(), null, null);
            reply.send(ReplyBuilder.text("Đã tắt bản tin cá nhân. Áp dụng lại cài đặt /tomtat."));
            return;
        }
        String[] times = arg.strip().split("\\s+");
        if (times.length == 2) {
            LocalTime morning = ChatInputParser.clock(times[0]).orElse(null);
            LocalTime evening = times[1].equals("giu") ? Optional.ofNullable(user.getBriefingEvening()).orElse(LocalTime.of(21, 0))
                    : ChatInputParser.clock(times[1]).orElse(null);
            if (morning != null && morning.isBefore(LocalTime.NOON)
                    && evening != null && !evening.isBefore(LocalTime.NOON)) {
                users.updateBriefing(user.getId(), morning, evening);
                reply.send(ReplyBuilder.text("Đã bật bản tin cá nhân lúc " + morning + " và " + evening
                        + " thay cho /tomtat. Tắt bằng /bantin tat."));
                return;
            }
        }
        String state = user.getBriefingMorning() == null ? "đang tắt"
                : user.getBriefingMorning() + " và " + user.getBriefingEvening();
        reply.send(ReplyBuilder.text("Bản tin cá nhân " + state
                + ". Dùng /bantin 07:00 21:00 (sáng trước 12h, tối từ 12h) hoặc /bantin tat."));
    }

    @Override
    public void digest(AppUser user, String arg, ChatReply reply) {
        if (user.getBriefingMorning() != null) {
            reply.send(ReplyBuilder.text("Bạn đang dùng bản tin cá nhân. Gõ /bantin để xem giờ hoặc /bantin tat để dùng lại /tomtat."));
            return;
        }
        if (isOff(arg)) {
            users.updateDigest(user.getId(), null);
            reply.send(ReplyBuilder.text("🔕 Đã tắt tóm tắt buổi sáng."));
            return;
        }
        Optional<LocalTime> t = ChatInputParser.clock(arg);
        if (t.isEmpty()) {
            reply.send(ReplyBuilder.text("Gõ /tomtat kèm giờ, ví dụ: /tomtat 06:30 — hoặc /tomtat tat để tắt."));
            return;
        }
        users.updateDigest(user.getId(), t.get());
        reply.send(ReplyBuilder.text("☀️ Mỗi sáng lúc " + VnFormat.time(t.get()) + " mình sẽ gửi danh sách việc trong ngày."));
    }

    @Override
    public void quiet(AppUser user, String arg, ChatReply reply) {
        if (isOff(arg)) {
            users.updateQuiet(user.getId(), null, null);
            reply.send(ReplyBuilder.text("🔔 Đã tắt giờ yên lặng."));
            return;
        }
        Matcher m = RANGE.matcher(arg.toLowerCase(Locale.ROOT));
        Optional<LocalTime> from = m.matches() ? ChatInputParser.clock(m.group(1)) : Optional.empty();
        Optional<LocalTime> to = m.matches() ? ChatInputParser.clock(m.group(2)) : Optional.empty();
        if (from.isEmpty() || to.isEmpty() || from.get().equals(to.get())) {
            reply.send(ReplyBuilder.text("Gõ /yenlang <từ>-<đến>, ví dụ: /yenlang 23:00-06:00 — hoặc /yenlang tat để tắt."));
            return;
        }
        users.updateQuiet(user.getId(), from.get(), to.get());
        reply.send(ReplyBuilder.text("🌙 Từ " + VnFormat.time(from.get()) + " đến " + VnFormat.time(to.get())
                + " mình sẽ không nhắc; nhắc rơi vào giờ này sẽ được dời tới " + VnFormat.time(to.get()) + "."));
    }

    private static boolean isOff(String arg) {
        String a = arg.strip().toLowerCase(Locale.ROOT);
        return a.equals("tat") || a.equals("tắt") || a.equals("off");
    }
}
