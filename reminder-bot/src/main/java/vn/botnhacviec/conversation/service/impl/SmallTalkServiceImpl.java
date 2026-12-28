package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.language.utils.Rewrite;
import vn.botnhacviec.conversation.service.SmallTalkService;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.EverydayPhraseCommands;
import vn.botnhacviec.conversation.constants.EverydayPhraseMessages;
import vn.botnhacviec.conversation.constants.EverydayPhrasePatterns;
import vn.botnhacviec.conversation.constants.EverydayTextPatterns;
import vn.botnhacviec.conversation.constants.RecentKind;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.LunarCalendar;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;
import java.util.Map;

@Service
public class SmallTalkServiceImpl implements SmallTalkService {

    private final ReminderService reminders;
    private final FinanceFocusService financeFocusService;
    private final TimeProvider time;
    private final ConversationMemoryService conversationMemoryService;

    public SmallTalkServiceImpl(ReminderService reminders, FinanceFocusService financeFocusService, TimeProvider time,
            ConversationMemoryService conversationMemoryService) {
        this.reminders = reminders;
        this.financeFocusService = financeFocusService;
        this.time = time;
        this.conversationMemoryService = conversationMemoryService;
    }

    private static final Map<String, String> ZONES =
            Map.ofEntries(Map.entry("nhat", "Asia/Tokyo"), Map.entry("nhat ban", "Asia/Tokyo"), Map.entry("tokyo", "Asia/Tokyo"),
            Map.entry("han quoc", "Asia/Seoul"), Map.entry("han", "Asia/Seoul"), Map.entry("seoul", "Asia/Seoul"),
                    Map.entry("trung quoc", "Asia/Shanghai"), Map.entry("bac kinh", "Asia/Shanghai"),
            Map.entry("dai loan", "Asia/Taipei"), Map.entry("singapore", "Asia/Singapore"), Map.entry("thai lan", "Asia/Bangkok"),
                    Map.entry("an do", "Asia/Kolkata"), Map.entry("dubai", "Asia/Dubai"),
            Map.entry("anh", "Europe/London"), Map.entry("london", "Europe/London"), Map.entry("luan don", "Europe/London"),
                    Map.entry("phap", "Europe/Paris"), Map.entry("paris", "Europe/Paris"),
            Map.entry("duc", "Europe/Berlin"), Map.entry("berlin", "Europe/Berlin"), Map.entry("nga", "Europe/Moscow"), Map.entry("moscow", "Europe/Moscow"),
            Map.entry("new york", "America/New_York"), Map.entry("los angeles", "America/Los_Angeles"), Map.entry("california", "America/Los_Angeles"),
            Map.entry("sydney", "Australia/Sydney"), Map.entry("melbourne", "Australia/Melbourne"));

    @Override
    public String clockQuestion(String f, LocalDateTime now, AppUser user) {
        String q = EverydayPhrasePatterns.VAY_THE_NHI_ROI.matcher(EverydayPhrasePatterns.NAY_BOT_BAN_OI.matcher(f).replaceFirst("")).replaceFirst("").strip();
        var time = EverydayPhrasePatterns.BAY_GIO_HIEN_TAI.matcher(q);
        if (time.matches() && !q.equals(ConversationWords.GIO) && !q.equals(ConversationWords.THOI_GIAN)) {
            String place = time.group(1) != null ? time.group(1) : time.group(2) != null ? time.group(2) : time.group(3);
            if (place == null || EverydayPhrasePatterns.VIETNAM.matcher(place)
                    .matches()) return EverydayPhraseMessages.BAY_GIO_LA.formatted(VnFormat.time(now.toLocalTime()),
                    (place == null ? "." : EverydayPhraseMessages.GIO_VIET_NAM));
            String zone = ZONES.get(place);
            if (zone == null) return EverydayPhraseMessages.MINH_CHUA_BIET_GIO_NOI.formatted(VnFormat.time(now.toLocalTime()));
            var there = now.atZone(user.zone()).withZoneSameInstant(ZoneId.of(zone));
            return EverydayPhraseMessages.DO_DANG_LA.formatted(VnFormat.time(there.toLocalTime()), VnFormat.dayName(there.getDayOfWeek()),
                    EverydayText.DAY.format(there));
        }
        LocalDate today = now.toLocalDate();
        if (EverydayPhrasePatterns.HOM_NAY_BUA_LA.matcher(q).matches()) {
            var moon = LunarCalendar.fromSolar(today);
            return EverydayPhraseMessages.HOM_NAY_LA_THANG_AM.formatted(EverydayText.DAY.format(today),
                    (moon.day() <= 10 ? EverydayPhraseMessages.MUNG : EverydayPhraseMessages.NGAY), moon.day(),
                    (moon.month() == 1 ? EverydayPhraseMessages.GIENG : moon.month() == 12 ? EverydayPhraseMessages.CHAP : moon.month()),
                    (moon.leap() ? EverydayPhraseMessages.NHUAN : ""));
        }
        if (EverydayPhrasePatterns.HOM_NAY_BUA_LA_2.matcher(q).matches())
            return EverydayPhraseMessages.HOM_NAY_LA.formatted(VnFormat.dayName(now.getDayOfWeek()), EverydayText.DAY.format(now));
        // "ngày 15/8 là thứ mấy", "còn bao nhiêu ngày nữa tới Tết"
        var which = EverydayPhrasePatterns.LA_ROI_VAO_THU.matcher(q);
        if (which.matches()) {
            LocalDate day = named(which.group(1), today);
            if (day != null) return VnFormat.dayName(day.getDayOfWeek()) + ", " + EverydayText.DAY.format(day) + ".";
        }
        var left = EverydayPhrasePatterns.CON_BAO_NHIEU_MAY.matcher(q);
        if (left.matches()) {
            LocalDate day = named(left.group(1) != null ? left.group(1) : left.group(2), today);
            if (day != null) return EverydayPhraseMessages.CON_NGAY_NUA_VAO.formatted(ChronoUnit.DAYS.between(today, day),
                    VnFormat.dayName(day.getDayOfWeek()), EverydayText.DAY.format(day));
        }
        return null;
    }

    private static LocalDate named(String phrase, LocalDate today) {
        if (EverydayPhrasePatterns.TET_AM_NGUYEN_DAN.matcher(phrase).matches()) return LunarCalendar.onOrAfter(1, 1, today);
        if (EverydayPhrasePatterns.TRUNG_THU_TET.matcher(phrase).matches()) return LunarCalendar.onOrAfter(15, 8, today);
        if (EverydayPhrasePatterns.RAM_THANG_NAY_TOI.matcher(phrase).matches()) return LunarCalendar.onOrAfter(15, 0, today);
        String date = EverydayPhrasePatterns.NOEL_GIANG_SINH.matcher(phrase).matches() ? "25/12"
                : EverydayPhrasePatterns.TET_TAY_DUONG_LICH.matcher(phrase).matches() ? "1/1"
                : EverydayPhrasePatterns.QUOC_KHANH.matcher(phrase).matches() ? "2/9" : phrase;
        if (!EverydayPhrasePatterns.NGAY_THANG_NAM_NAY.matcher(date).matches()) {
            var wd = EverydayPhrasePatterns.NGAY_THU_HAI_BA.matcher(phrase);
            if (!wd.matches()) return null;
            int d = wd.group(2) != null ? 7 : EverydayText.weekday(wd.group(1));
            return wd.group(3) != null && EverydayPhrasePatterns.TUAN_SAU_TOI.matcher(wd.group(3)).matches()
                    ? today.with(TemporalAdjusters.next(DayOfWeek.MONDAY)).plusDays(d - 1)
                    : today.with(TemporalAdjusters.nextOrSame(DayOfWeek.of(d)));
        }
        return EverydayText.onDate(EverydayPhrasePatterns.DAY_NUMBER.matcher(date).matches() ? "ngay " + date : date, today);
    }

    @Override
    public PhraseStep late(UserContext ctx, String raw) {
        return Decision.firstOf(new LateTurn(ctx, raw), null,
                this::calculate, this::finished, this::smallTalk, this::rememberFact);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class LateTurn {
        private final UserContext ctx;
        private final String raw;
        private AppUser user;
        private long account;
        private String s;
        private String f;
        private String low;
        private LocalDateTime now;

        private LateTurn(UserContext ctx, String raw) {
            this.ctx = ctx;
            this.raw = raw;
        }
    }

    /** Tính nhanh, hỏi ngày giờ. */
    private Decision<PhraseStep> calculate(LateTurn turn) {
        turn.user = turn.ctx.user();
        turn.account = turn.ctx.account().getId();
        turn.s = Rewrite.apply(TextNormalizer.nfc(turn.raw).strip().replaceAll("\\s+", " "),
                Rewrite.first(EverydayPhrasePatterns.ENDING_PUNCTUATION, ""),
                Rewrite.first(EverydayTextPatterns.HEAD, ""),
                Rewrite.first(EverydayTextPatterns.TAIL, "")).strip();
        turn.f = ChatLanguage.fold(turn.s);
        turn.low = TextNormalizer.lower(turn.s);
        turn.now = time.nowIn(turn.user.zone());
        if (turn.s.isEmpty()) return Decision.of(PhraseStep.NONE);
        // Tính nhanh, ngày giờ
        var math = EverydayPhrasePatterns.CONG_TRU_NHAN_CHIA.matcher(turn.f);
        if (math.matches()) {
            var a = new BigDecimal(math.group(1).replace(',', '.'));
            var b = new BigDecimal(math.group(3).replace(',', '.'));
            if (EverydayPhrasePatterns.CHIA.matcher(math.group(2)).matches()
                    && b.signum() == 0) return Decision.of(PhraseStep.say(EverydayPhraseMessages.KHONG_CHIA_DUOC_CHO_0));
            var r = switch (math.group(2)) { case "+", "cong" -> a.add(b); case "-", "tru" -> a.subtract(b); case "/", ":",
                    "chia" -> a.divide(b, 4, RoundingMode.HALF_UP); default -> a.multiply(b); };
            return Decision.of(PhraseStep.say("= " + r.stripTrailingZeros().toPlainString().replace('.', ',')));
        }
        var clock = clockQuestion(turn.f, turn.now, turn.user);
        if (clock != null) return Decision.of(PhraseStep.say(clock));
        return Decision.next();
    }

    /** "xong rồi", "ok" khi không có việc nào đang chờ. */
    private Decision<PhraseStep> finished(LateTurn turn) {
        if (EverydayPhrasePatterns.XONG_ROI_HET_VIEC.matcher(turn.f).matches()) {
            var recent = conversationMemoryService.recent(turn.account);
            var owed = financeFocusService.balances(turn.user.getId());
            var item = RecentKind.DEBT.equals(recent.last()) && recent.reminder() != null
                    ? reminders.upcoming(turn.user.getId()).stream().filter(r -> r.getId().equals(recent.reminder())).findFirst()
                    .orElse(null) : null;
            if (item != null && !owed.isEmpty()) {
                var debt = financeFocusService.lastBalance(turn.user.getId(), turn.account).orElse(owed.getFirst());
                return Decision.of(PhraseStep.say(EverydayPhraseMessages.BAN_XONG_VIEC_NAO_NHAN.formatted(item.getContent(),
                        VnFormat.when(EverydayText.at(item, turn.user), turn.now.toLocalDate()), item.getContent()
                        .toLowerCase(Locale.ROOT), (debt.receivable()
                        ? EverydayPhraseMessages.NO_BAN_NHAN_TRA_HET.formatted(debt.name(), EverydayText.money(debt.amount()), debt.name())
                        : EverydayPhraseMessages.BAN_NO_NHAN_DA_TRA.formatted(debt.name(), EverydayText.money(debt.amount()), debt.name())))));
            }
        }
        if (EverydayPhrasePatterns.OK_OKE_OKIE_OKI.matcher(turn.f).matches() || turn.f.contains(" ")
                && EverydayPhrasePatterns.SMALL_TALK.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.say(EverydayPhraseMessages.THUMBS_UP));
        if (EverydayPhrasePatterns.DONG_XAC_NHAN_HUY.matcher(turn.f).matches())
            return Decision.of(PhraseStep.say(EverydayPhraseMessages.HIEN_KHONG_CO_GI_DANG));
        return Decision.next();
    }

    /** Chào hỏi, cảm ơn, hỏi bot là ai. */
    private Decision<PhraseStep> smallTalk(LateTurn turn) {
        // Trò chuyện
        if (EverydayPhrasePatterns.OK_OKE_DA_VANG.matcher(turn.f).matches()) return Decision.of(PhraseStep.say(EverydayPhraseMessages.KHONG_CO_GI_DAU_CAN));
        if (EverydayPhrasePatterns.XIN_CHAO_HELLO_HI.matcher(turn.f).matches()) return Decision.of(PhraseStep.say(EverydayPhraseMessages.CHAO_BAN_HOM_NAY_CAN));
        if (EverydayPhrasePatterns.TAM_BIET_BYE_HEN.matcher(turn.f).matches()) return Decision.of(PhraseStep.say(EverydayPhraseMessages.TAM_BIET_BAN_NHE));
        if (EverydayPhrasePatterns.BAN_BOT_MAY_LA.matcher(turn.f).matches()) return Decision.of(PhraseStep.say(EverydayPhraseMessages.MINH_LA_BOT_NHAC_VIEC));
        if (EverydayPhrasePatterns.BAN_BOT_MAY_LAM.matcher(turn.f).matches())
            return Decision.of(PhraseStep.say(EverydayPhraseMessages.MINH_GIUP_DUOC_NHAC_VIEC));
        if (EverydayPhrasePatterns.LAM_SAO_MANG_RANG.matcher(turn.f).matches())
            return Decision.of(PhraseStep.say(EverydayPhraseMessages.BAN_NHAN_GHI_NOI_DUNG));
        if (EverydayPhrasePatterns.KE_NOI_CHUYEN_CAU.matcher(turn.f).matches())
            return Decision.of(PhraseStep.say(EverydayPhraseMessages.VI_SAO_CUON_LICH_HAY));
        if (EverydayPhrasePatterns.HOM_NAY_MINH_TOI.matcher(turn.low).matches())
            return Decision.of(PhraseStep.say(EverydayPhraseMessages.NGHE_CO_VE_HOM_NAY));
        if (EverydayPhrasePatterns.BAT_TAT_MO_DONG.matcher(turn.f).matches())
            return Decision.of(PhraseStep.say(EverydayPhraseMessages.VIEC_NAY_MINH_CHUA_LAM));
        return Decision.next();
    }

    /** Điều vừa kể về mình hoặc người thân, không có từ "lưu". */
    private Decision<PhraseStep> rememberFact(LateTurn turn) {
        // Điều vừa kể về mình hoặc người thân, không có từ "lưu"
        boolean asks = turn.raw.strip().endsWith("?") || EverydayPhrasePatterns.GI_NAO_DAU_MAY.matcher(turn.f).matches();
        if (asks) {
            var m = EverydayPhrasePatterns.KHONG_AN_DUOC_KIENG.matcher(turn.f);
            if (m.matches())
                return Decision.of(PhraseStep.as(EverydayPhraseCommands.TIM_DI_UNG.formatted(
                        (EverydayPhrasePatterns.MINH_TOI_TUI_EM.matcher(m.group(1)).matches() ? ""
                        : turn.s.substring(0, m.end(1)) + " "))));
            m = EverydayPhrasePatterns.THICH_AN_UONG_MAU.matcher(turn.f);
            if (m.matches()) return Decision.of(PhraseStep.as(EverydayPhraseCommands.TIM_THICH.formatted(turn.s.substring(0, m.end(1)))));
            m = EverydayPhrasePatterns.HOC_LAM_LOP_TRUONG.matcher(turn.f);
            if (m.matches()) return Decision.of(PhraseStep.as("/tim " + turn.s.substring(0, m.end(2))));
            return Decision.of(PhraseStep.NONE);
        }
        String subject = EverydayPhraseMessages.VO_CHONG_CON_TRAI_GAI;
        var about = EverydayPhrasePatterns.factAbout(subject);
        // "Con gái tên Bống": chữ đầu câu viết hoa vẫn là từ chỉ người thân
        if (about.matcher(turn.s).matches() || about.matcher(turn.s.substring(0, 1).toLowerCase(Locale.ROOT) + turn.s.substring(1)).matches()
                || EverydayPhrasePatterns.LATE_PATTERN_2_30_GUI_DE.matcher(turn.low).matches()
                        && !EverydayPhrasePatterns.MAI_HOM_NAY_NHAC.matcher(turn.f).matches()
                || EverydayPhrasePatterns.BE_CAO_NANG.matcher(turn.low).matches())
            return Decision.of(PhraseStep.as("ghi: " + turn.s));
        return Decision.of(PhraseStep.NONE);
    }
}
