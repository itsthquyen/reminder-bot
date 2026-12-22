package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.constants.FollowUpCommands;
import vn.botnhacviec.conversation.constants.FollowUpMessages;
import vn.botnhacviec.conversation.constants.FollowUpPatterns;
import vn.botnhacviec.conversation.constants.FollowUpTextPatterns;
import vn.botnhacviec.conversation.constants.RecentKind;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.DebtFollowUpResolver;
import vn.botnhacviec.conversation.service.EverydayPhraseService.*;
import vn.botnhacviec.conversation.service.FollowUpService;
import vn.botnhacviec.conversation.service.MoneyFollowUpResolver;
import vn.botnhacviec.conversation.service.NoteFollowUpResolver;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.service.ReminderFollowUpResolver;
import vn.botnhacviec.conversation.service.TopicFollowUpResolver;
import vn.botnhacviec.conversation.utils.FollowUpText;
import vn.botnhacviec.conversation.utils.MoneyMention;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.personalitem.constants.PersonalItemKind;
import vn.botnhacviec.personalitem.service.PersonalItemConversationService;
import vn.botnhacviec.user.dto.UserContext;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Hiểu câu nói tiếp: "à 9h cơ", "cái kia hủy đi", "nó trả 200k rồi", "còn hôm qua?".
 * Cách làm: tách giá trị (giờ, ngày, số tiền) ra khỏi câu, bỏ các từ đệm, rồi xem phần còn lại.
 * Không còn gì thì câu nói về mục vừa nhắc tới. Còn tên của đúng một mục thì nói về mục đó. Còn chữ khác thì không phải
 * câu nói tiếp, để nguyên cho các bộ xử lý phía sau. Nhờ vậy "hàng xóm bảo 60k cơ" không sửa nhầm khoản vừa ghi.
 */
@Service
public class FollowUpServiceImpl implements FollowUpService {

    private final ConversationMemoryService conversationMemoryService;
    private final ExpenseConversationService spending;
    private final FinanceFocusService financeFocusService;
    private final PersonalItemConversationService organizer;
    private final ReminderDraftService plans;

    private final DebtFollowUpResolver debtFollowUpResolver;
    private final MoneyFollowUpResolver moneyFollowUpResolver;
    private final NoteFollowUpResolver noteFollowUpResolver;
    private final ReminderFollowUpResolver reminderFollowUpResolver;
    private final TopicFollowUpResolver topicFollowUpResolver;

    public FollowUpServiceImpl(ConversationMemoryService conversationMemoryService, ExpenseConversationService spending, FinanceFocusService financeFocusService, PersonalItemConversationService organizer, ReminderDraftService plans, DebtFollowUpResolver debtFollowUpResolver, MoneyFollowUpResolver moneyFollowUpResolver, NoteFollowUpResolver noteFollowUpResolver, ReminderFollowUpResolver reminderFollowUpResolver, TopicFollowUpResolver topicFollowUpResolver) {
        this.debtFollowUpResolver = debtFollowUpResolver;
        this.moneyFollowUpResolver = moneyFollowUpResolver;
        this.noteFollowUpResolver = noteFollowUpResolver;
        this.reminderFollowUpResolver = reminderFollowUpResolver;
        this.topicFollowUpResolver = topicFollowUpResolver;
        this.conversationMemoryService = conversationMemoryService;
        this.spending = spending;
        this.financeFocusService = financeFocusService;
        this.organizer = organizer;
        this.plans = plans;
    }



    /** Bỏ phần rào đón: "8h sớm quá, 9h đi" → "9h đi"; "không phải 50k, 60k" → "60k". */
    public static String core(String s) {
        String t = FollowUpPatterns.KHONG_PHAI_NHAM_SAI.matcher(FollowUpPatterns.QUESTION_TAIL.matcher(s.strip()).replaceFirst("")).replaceFirst("").strip();
        for (int i = 0; i < 3; i++) {
            String before = t;
            var not = FollowUpPatterns.NOT_THIS.matcher(t);
            if (not.matches()) t = not.group(2).strip();
            not = FollowUpPatterns.NOT_THAT.matcher(t);
            if (not.matches()) t = not.group(1).strip();
            t = FollowUpPatterns.THEY_SAID.matcher(t).replaceFirst("").strip();
            int cut = t.lastIndexOf(", ");
            if (cut > 0) {
                String first = t.substring(0, cut);
                if (FollowUpPatterns.REASON.matcher(ChatLanguage.fold(first)).matches() || FollowUpText.left(first, FollowUpText.TIME_FILL, FollowUpText.plain(t)).isEmpty()) t = t.substring(cut + 2).strip();
            }
            if (t.equals(before)) break;
        }
        return t;
    }


    /** Cụm giờ, ngày nếu ngoài nó câu chỉ còn từ đệm. Null nếu câu còn ý khác. */
    public static String onlyTime(String raw, LocalDate today) {
        String s = core(raw), n = TimeWords.normalize(s, today);
        var t = FollowUpText.timed(n);
        return t != null && FollowUpText.left(t.rest(), FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, FollowUpMessages.VAO_LUC_GIO_NHAC_KHOANG), FollowUpText.plain(s)).isEmpty() ? t.phrase() : null;
    }

    // ------------------------------------------------------------------ cửa vào

    @Override
    public PhraseStep apply(UserContext ctx, long account, String raw, String f, LocalDateTime now, boolean question) {
        var user = ctx.user();
        long uid = user.getId();
        var recent = conversationMemoryService.recent(account);
        var topic = conversationMemoryService.topic(account);
        boolean talking = topic != null;
        String s = core(raw), g = ChatLanguage.fold(s);
        if (s.isEmpty() || s.length() > 90 || plans.pending(account)) return null;

        // Lựa chọn khi nhiều lời nhắc tới cùng lúc: "lịch #12: xong rồi"
        var about = FollowUpPatterns.LICH.matcher(raw);
        if (about.matches()) {
            String said = about.group(2);
            return reminderFollowUpResolver.fired(user, account, new RecentItem(Long.valueOf(about.group(1)), recent.entry(), recent.note(), RecentKind.FIRED_REMINDER, recent.at()), core(said), ChatLanguage.fold(core(said)), ChatLanguage.fold(said), now, true);
        }
        PhraseStep step = moneyFollowUpResolver.draft(uid, account, s, g, f);
        if (step == null) step = book(uid, account, s, g, raw);
        if (step == null) step = moneyFollowUpResolver.pendingMoney(uid, account, g, f);
        if (step == null && talking && financeFocusService.pendingAction(uid, account) == null) step = topicFollowUpResolver.topic(user, account, topic, s, g, now);
        if (step == null && !talking && RecentKind.FIRED_REMINDER.equals(recent.last())) step = reminderFollowUpResolver.fired(user, account, recent, s, g, f, now, false);
        if (step == null) step = reminderFollowUpResolver.reminder(ctx, account, recent, s, g, raw, now, talking);
        if (step == null && !question) step = debtFollowUpResolver.debt(uid, account, recent, s, g, now);
        if (step == null && !FollowUpPatterns.APPLY_PATTERN.matcher(raw).matches()) step = moneyFollowUpResolver.money(uid, account, recent, s, g, raw, now.toLocalDate(), talking);
        if (step == null) step = noteFollowUpResolver.note(user, account, recent, s, g, f);
        return step;
    }


    // ------------------------------------------------------------------ dự án, thói quen đang mở

    private PhraseStep book(long uid, long account, String s, String g, String raw) {
        String[] open = organizer.focused(uid, account).split("\\|", 2);
        if (open.length < 2 || MoneyMention.has(g)) return null;
        if (open[0].equals(PersonalItemKind.PROJECT)) {
            var tasks = organizer.taskTitles(uid, open[1]);
            if (FollowUpPatterns.CON_CO_NHUNG_VIEC.matcher(g).matches()) return PhraseStep.as(FollowUpCommands.CON_VIEC_NAO);
            var done = FollowUpPatterns.DA_VUA_MINH_LAM.matcher(g);
            if (done.matches()) {
                String key = done.group(1) != null ? done.group(1) : done.group(2);
                for (int i = 0; i < tasks.size(); i++) if (ChatLanguage.fold(tasks.get(i)).equals(key)) return PhraseStep.as(FollowUpCommands.VIEC_XONG.formatted((i + 1)));
            }
            String whole = raw.strip(), wf = ChatLanguage.fold(whole);
            var add = FollowUpPatterns.QUEN_THEM_BO_SUNG.matcher(wf);
            if (add.matches() && !FollowUpPatterns.GI_NAO_DAU_BAO.matcher(wf).matches() && add.group(1).split(" ").length <= 8) return PhraseStep.as(FollowUpCommands.THEM_VIEC.formatted(whole.substring(add.start(1), add.end(1))));
        }
        if (open[0].equals(PersonalItemKind.HABIT)) {
            String title = ChatLanguage.fold(open[1]);
            if (g.matches("(?:hom nay |nay )?(?:da )?(?:lam |tap |xong)(?:xong )?(?:roi)?|(?:hom nay|nay) (?:da )?(?:lam|xong|lam xong)(?: roi)?|danh dau(?: cho)?(?: hom nay| nay)?|(?:hom nay |nay |vua |da )*" + Pattern.quote(title) + "(?: xong)?(?: roi)?")) return PhraseStep.as(FollowUpCommands.HOM_NAY_DA.formatted(open[1]));
            if (FollowUpPatterns.CHUOI_DUOC_BAO_NHIEU.matcher(g).matches()) return PhraseStep.as(FollowUpCommands.THONG_KE_THOI_QUEN);
        }
        return null;
    }


}
