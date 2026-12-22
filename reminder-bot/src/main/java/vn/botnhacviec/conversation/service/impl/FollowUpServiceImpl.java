package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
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


    private static final Pattern QUESTION_TAIL = Pattern.compile(FollowUpText.F + "[, ]+(?:được|đc|dc|duoc) (?:không|ko|k|khong|hông|chưa)$|[, ]+(?:là được|cũng được|la duoc)$");
    private static final Pattern NOT_THIS = Pattern.compile(FollowUpText.F + "^(?:à |ừ |thôi )?(?:không|khong) phải (?!của|là của)([^,]+?)(?:,| mà là| mà| đâu,?) (.+)$");
    private static final Pattern NOT_THAT = Pattern.compile(FollowUpText.F + "^(.+?),? (?:chứ |nha |nhé |cơ )?(?:không|khong) phải (?!của|chi|thu)[^,]+$");
    private static final Pattern THEY_SAID = Pattern.compile(FollowUpText.F + "^(?:(?:họ|bên kia|khách|bên đó|đối tác) (?:báo|hẹn|đổi|dời|chuyển)(?: lại)?(?: lịch| giờ)?|nhìn lại (?:hóa đơn|bill)(?: thì)?|xem lại(?: thì)?|tính lại(?: thì| rồi)?) (?=.*\\d|thứ |mai|mốt|tuần|chủ nhật)");
    private static final Pattern REASON = Pattern.compile(".*\\b(?:ban|(?:som|tre|muon)(?: qua| xiu| ti| chut)?|sai|nham|lon|quen|ho|ben kia|khach|bao lai|doi gio|doi y|khong kip|khong phai|keo|tinh lai|nhin lai|it qua|nhieu qua|thua|met|tu tu|khoan|chua|khong mua|tra lai|nguoi khac|tu nho|khong di|khong hop|ve roi|xong|trung|huy)\\b.*");

    /** Bỏ phần rào đón: "8h sớm quá, 9h đi" → "9h đi"; "không phải 50k, 60k" → "60k". */
    public static String core(String s) {
        String t = QUESTION_TAIL.matcher(s.strip()).replaceFirst("").replaceFirst(FollowUpText.F + "^(?:à |ờ |ừ )?(?:không phải,|(?:không|nhầm|sai|lộn|quên)[, ]) *(?=\\d)", "").strip();
        for (int i = 0; i < 3; i++) {
            String before = t;
            var not = NOT_THIS.matcher(t);
            if (not.matches()) t = not.group(2).strip();
            not = NOT_THAT.matcher(t);
            if (not.matches()) t = not.group(1).strip();
            t = THEY_SAID.matcher(t).replaceFirst("").strip();
            int cut = t.lastIndexOf(", ");
            if (cut > 0) {
                String first = t.substring(0, cut);
                if (REASON.matcher(ChatLanguage.fold(first)).matches() || FollowUpText.left(first, FollowUpText.TIME_FILL, FollowUpText.plain(t)).isEmpty()) t = t.substring(cut + 2).strip();
            }
            if (t.equals(before)) break;
        }
        return t;
    }


    /** Cụm giờ, ngày nếu ngoài nó câu chỉ còn từ đệm. Null nếu câu còn ý khác. */
    public static String onlyTime(String raw, LocalDate today) {
        String s = core(raw), n = TimeWords.normalize(s, today);
        var t = FollowUpText.timed(n);
        return t != null && FollowUpText.left(t.rest(), FollowUpText.Words.of(FollowUpText.BASE, FollowUpText.CHANGE, "vào lúc giờ nhắc khoảng tầm chắc nhớ hẹn đặt ngày"), FollowUpText.plain(s)).isEmpty() ? t.phrase() : null;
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
        var about = Pattern.compile("(?s)^lịch #(\\d{1,18}): (.+)$").matcher(raw);
        if (about.matches()) {
            String said = about.group(2);
            return reminderFollowUpResolver.fired(user, account, new RecentItem(Long.valueOf(about.group(1)), recent.entry(), recent.note(), "F", recent.at()), core(said), ChatLanguage.fold(core(said)), ChatLanguage.fold(said), now, true);
        }
        PhraseStep step = moneyFollowUpResolver.draft(uid, account, s, g, f);
        if (step == null) step = book(uid, account, s, g, raw);
        if (step == null) step = moneyFollowUpResolver.pendingMoney(uid, account, g, f);
        if (step == null && talking && financeFocusService.pendingAction(uid, account) == null) step = topicFollowUpResolver.topic(user, account, topic, s, g, now);
        if (step == null && !talking && "F".equals(recent.last())) step = reminderFollowUpResolver.fired(user, account, recent, s, g, f, now, false);
        if (step == null) step = reminderFollowUpResolver.reminder(ctx, account, recent, s, g, raw, now, talking);
        if (step == null && !question) step = debtFollowUpResolver.debt(uid, account, recent, s, g, now);
        if (step == null && !raw.matches("\\s*[+-].*")) step = moneyFollowUpResolver.money(uid, account, recent, s, g, raw, now.toLocalDate(), talking);
        if (step == null) step = noteFollowUpResolver.note(user, account, recent, s, g, f);
        return step;
    }


    // ------------------------------------------------------------------ dự án, thói quen đang mở

    private PhraseStep book(long uid, long account, String s, String g, String raw) {
        String[] open = organizer.focused(uid, account).split("\\|", 2);
        if (open.length < 2 || MoneyMention.has(g)) return null;
        if (open[0].equals("PROJECT")) {
            var tasks = organizer.taskTitles(uid, open[1]);
            if (g.matches("(?:con |co )?(?:nhung )?(?:viec )?(?:gi|nao)(?: nua| chua xong| khong)*|(?:gom|co)(?: nhung)?(?: viec)? (?:gi|nao)|co nhung viec gi|(?:toi|den|lam toi|lam den) dau(?: roi)?|(?:xem )?danh sach viec|tien do(?: the nao| sao)?(?: roi)?")) return PhraseStep.as("còn việc nào");
            var done = Pattern.compile("^(?:(?:da |vua |minh )*(?:lam )?(?:xong|hoan thanh) (.+?)|(.+?) (?:da )?(?:lam )?xong)(?: roi)?$").matcher(g);
            if (done.matches()) {
                String key = done.group(1) != null ? done.group(1) : done.group(2);
                for (int i = 0; i < tasks.size(); i++) if (ChatLanguage.fold(tasks.get(i)).equals(key)) return PhraseStep.as("việc " + (i + 1) + " xong");
            }
            String whole = raw.strip(), wf = ChatLanguage.fold(whole);
            var add = Pattern.compile("^(?:quen[, ]+|a )?(?:(?:them|bo sung)(?: ca| viec| cong viec| mot viec| viec la)*|con|them viec) (.+?)(?: nua| nhe| nha)*$").matcher(wf);
            if (add.matches() && !wf.matches(".*\\b(?:gi|nao|dau|bao nhieu|nhac|\\d+h\\d*)\\b.*") && add.group(1).split(" ").length <= 8) return PhraseStep.as("thêm việc " + whole.substring(add.start(1), add.end(1)));
        }
        if (open[0].equals("HABIT")) {
            String title = ChatLanguage.fold(open[1]);
            if (g.matches("(?:hom nay |nay )?(?:da )?(?:lam |tap |xong)(?:xong )?(?:roi)?|(?:hom nay|nay) (?:da )?(?:lam|xong|lam xong)(?: roi)?|danh dau(?: cho)?(?: hom nay| nay)?|(?:hom nay |nay |vua |da )*" + Pattern.quote(title) + "(?: xong)?(?: roi)?")) return PhraseStep.as("hôm nay đã " + open[1]);
            if (g.matches("(?:chuoi |duoc )?(?:bao nhieu|may) ngay(?: lien tiep)?(?: roi)?|chuoi (?:bao nhieu|may)(?: ngay)?(?: roi)?|duoc (?:bao lau|may hom)(?: roi)?")) return PhraseStep.as("thống kê thói quen");
        }
        return null;
    }


}
