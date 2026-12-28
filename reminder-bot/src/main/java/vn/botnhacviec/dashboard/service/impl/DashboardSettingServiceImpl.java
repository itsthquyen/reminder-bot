package vn.botnhacviec.dashboard.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.dashboard.service.DashboardSettingService;
import vn.botnhacviec.dashboard.service.WebUserService;
import vn.botnhacviec.channel.telegram.TelegramProperties;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.dashboard.constants.DashboardMessages;
import vn.botnhacviec.dashboard.dto.ChannelAccountDto;
import vn.botnhacviec.dashboard.dto.MeDto;
import vn.botnhacviec.dashboard.dto.SettingsDto;
import vn.botnhacviec.note.config.AiProperties;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.service.UserService;
import java.time.LocalTime;
import java.util.List;

@Service
public class DashboardSettingServiceImpl implements DashboardSettingService {

    private final UserService users;
    private final AssistantService assistant;
    private final TimeProvider time;
    private final TelegramProperties telegram;
    private final AiProperties aiSettings;
    private final WebUserService webUsers;

    public DashboardSettingServiceImpl(UserService users, AssistantService assistant, TimeProvider time,
            TelegramProperties telegram, AiProperties aiSettings, WebUserService webUsers) {
        this.users = users;
        this.assistant = assistant;
        this.time = time;
        this.telegram = telegram;
        this.aiSettings = aiSettings;
        this.webUsers = webUsers;
    }

    @Override
    public MeDto me(long uid) {
        AppUser u = webUsers.user(uid);
        return new MeDto(u.getId(), u.getDisplayName() == null ? DashboardMessages.BAN : u.getDisplayName(), u.getTimezone(),
                assistant.aiEnabled(), telegram.username());
    }

    @Override
    public SettingsDto settings(long uid) {
        AppUser u = webUsers.user(uid);
        UserContext ctx = users.contextOf(uid);
        List<ChannelAccountDto> accs = users.accountsOf(uid).stream()
                .map(a -> new ChannelAccountDto(a.getChannel().name(), a.getUsername(), a.isDmOpen(), a.isPrimary())).toList();
        return new SettingsDto(u.getDisplayName(), u.getTimezone(), t(u.getDigestTime()), t(u.getQuietFrom()),
                t(u.getQuietTo()), ctx.personal().effectivePlan(time.now()).name(), assistant.aiEnabled(),
                assistant.aiEnabled() ? aiSettings.model() : null, accs);
    }

    @Override
    public SettingsDto updateSettings(long uid, String digest, String quietFrom, String quietTo) {
        users.updateDigest(uid, time(digest));
        LocalTime qf = time(quietFrom);
        LocalTime qt = time(quietTo);
        if ((qf == null) != (qt == null) || qf != null && qf.equals(qt)) {
            throw ApiException.badRequest(DashboardMessages.GIO_YEN_LANG_CAN_DU);
        }
        users.updateQuiet(uid, qf, qt);
        return settings(uid);
    }

    private static String t(LocalTime t) {
        return t == null ? null : VnFormat.time(t);
    }

    private static LocalTime time(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        // Dùng lại bộ đọc giờ "7h", "07:30" của phần chat
        return ChatInputParser.parseClock(s)
                .orElseThrow(() -> ApiException.badRequest(DashboardMessages.GIO_KHONG_HOP_LE.formatted(s)));
    }
}
