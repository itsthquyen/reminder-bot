package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.ReminderFollowUpResolverPatterns;
import vn.botnhacviec.conversation.dto.PointedReminder;
import vn.botnhacviec.conversation.service.ReminderPointingService;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.focus.dto.RecentItem;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.user.domain.AppUser;
import java.util.regex.Matcher;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

@Service
public class ReminderPointingServiceImpl implements ReminderPointingService {

    @Override
    public PointedReminder refer(AppUser user, RecentItem recent, List<Reminder> items, String s) {
        return Decision.firstOf(new PointingTurn(user, recent, items, s), null,
                this::byOrder, this::byOther, this::byPartOfDay);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class PointingTurn {
        private final AppUser user;
        private final RecentItem recent;
        private final List<Reminder> items;
        private final String s;
        private String f;
        private Matcher m;

        private PointingTurn(AppUser user, RecentItem recent, List<Reminder> items, String s) {
            this.user = user;
            this.recent = recent;
            this.items = items;
            this.s = s;
        }
    }

    /** "cái đầu", "cái thứ hai", "cái cuối". */
    private Decision<PointedReminder> byOrder(PointingTurn turn) {
        turn.f = ChatLanguage.fold(turn.s);
        turn.m = ReminderFollowUpResolverPatterns.CAI_LICH_VIEC_MUC.matcher(turn.f);
        if (turn.items.size() > 1 && turn.m.find() && !(ReminderFollowUpResolverPatterns.HAI_BA_SAU.matcher(turn.m.group()).matches()
                && !turn.m.group().contains(ConversationWords.THU) && !turn.m.group(1).equals(ConversationWords.SAU))) {
            int i = switch (turn.m.group(1)) { case ConversationWords.DAU_TIEN, ConversationWords.DAU,
                    ConversationWords.NHAT -> 1;
                    case ConversationWords.HAI -> 2;
                    case ConversationWords.BA -> 3;
                    case ConversationWords.BON -> 4;
                    case ConversationWords.SAU, ConversationWords.CUOI, ConversationWords.SAU_CUNG, ConversationWords.CUOI_CUNG -> turn.items.size();
                    default -> Integer.parseInt(turn.m.group(1)); };
            if (i <= turn.items.size()) {
                // Đặt trước chưa chắc tới trước: “cái đầu” có thể là hai lịch khác nhau. Gọi bằng số thì theo danh sách đã xem
                var said = turn.items.stream().sorted(Comparator.comparing(Reminder::getId)).toList().get(i - 1);
                boolean unclear = !said.getId().equals(turn.items.get(i - 1).getId())
                        && !ReminderFollowUpResolverPatterns.BY_NUMBER.matcher(turn.m.group()).matches();
                return Decision.of(new PointedReminder(turn.items.get(i - 1), cut(turn.s, turn.m.start(), turn.m.end()), unclear
                        ? List.of(said, turn.items.get(i - 1)) : null));
            }
        }
        return Decision.next();
    }

    /** "cái kia" khi chỉ có hai lịch, "cái lúc 9h". */
    private Decision<PointedReminder> byOther(PointingTurn turn) {
        turn.m = ReminderFollowUpResolverPatterns.CAI_LICH_KIA_CON.matcher(turn.f);
        if (turn.m.find() && turn.items.size() == 2 && turn.recent.reminder() != null)
            return Decision.of(new PointedReminder(turn.items.get(turn.items.get(0).getId().equals(turn.recent.reminder()) ? 1 : 0),
                    cut(turn.s, turn.m.start(), turn.m.end()), null));
        turn.m = ReminderFollowUpResolverPatterns.CAI_LICH_LUC_GIO.matcher(turn.f);
        if (turn.items.size() > 1 && turn.m.find() && (turn.m.end() < turn.f.length()
                || ReminderFollowUpResolverPatterns.THOI_HUY_XOA_BO.matcher(turn.f).matches())) {
            var at = LocalTime.of(Math.min(23, Integer.parseInt(turn.m.group(1))), turn.m.group(2) == null ? 0
                    : Math.min(59, Integer.parseInt(turn.m.group(2))));
            var hits = turn.items.stream().filter(r -> EverydayText.eventTime(r, turn.user).equals(at)
                    || EverydayText.eventTime(r, turn.user).equals(at.plusHours(12))).toList();
            if (hits.size() == 1) return Decision.of(new PointedReminder(hits.getFirst(), cut(turn.s, turn.m.start(), turn.m.end()), null));
        }
        return Decision.next();
    }

    /** "cái buổi sáng". */
    private Decision<PointedReminder> byPartOfDay(PointingTurn turn) {
        turn.m = ReminderFollowUpResolverPatterns.CAI_LICH_BUOI_SANG.matcher(turn.f);
        if (turn.items.size() > 1 && turn.m.find()) {
            String part = turn.m.group(1);
            var hits = turn.items.stream().filter(r ->
                    { int h = EverydayText.eventTime(r, turn.user)
                    .getHour();
                    return switch (part) { case ConversationWords.SANG -> h < 11; case ConversationWords.TRUA -> h >= 11
                            && h < 14; case ConversationWords.CHIEU -> h >= 12 && h < 18; default -> h >= 18; };
                    }).toList();
            if (hits.size() == 1) return Decision.of(new PointedReminder(hits.getFirst(), cut(turn.s, turn.m.start(), turn.m.end()), null));
        }
        return Decision.of(new PointedReminder(null, turn.s, null));
    }

    private static String cut(String s, int a, int b) { return (s.substring(0, a) + " " + s.substring(b)).replaceAll("\\s+", " ").strip(); }
}
