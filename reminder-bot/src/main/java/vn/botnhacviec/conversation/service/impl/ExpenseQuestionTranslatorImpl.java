package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ExpenseQuestionTranslator;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.MoneyMention;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.ExpenseReportService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.user.domain.AppUser;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class ExpenseQuestionTranslatorImpl implements ExpenseQuestionTranslator {

    private final ExpenseConversationService spending;
    private final FinanceFocusService financeFocusService;
    private final ExpenseReportService expenseReportService;
    private final ConversationMemoryService conversationMemoryService;
    private final TimeProvider time;

    public ExpenseQuestionTranslatorImpl(
            ExpenseConversationService spending, FinanceFocusService financeFocusService, ExpenseReportService expenseReportService,
            ConversationMemoryService conversationMemoryService,
            TimeProvider time) {
        this.spending = spending;
        this.financeFocusService = financeFocusService;
        this.expenseReportService = expenseReportService;
        this.conversationMemoryService = conversationMemoryService;
        this.time = time;
    }

    @Override
    public PhraseStep questions(AppUser user, long account, String s, String f, String low, LocalDate today) {
        long uid = user.getId();
        if (MoneyMention.has(f) || f.matches(".*\\b(?:nhac|ghi chu|luu)\\b.*")) return null;
        String when = EverydayText.period(f, today);
        // Ngân sách
        String category = spending.categoryIn(f);
        if (f.matches(".*\\b(?:con duoc|duoc) (?:tieu|xai|chi)\\b.*") || f.matches(".*\\bcon(?: lai)? (?:bao nhieu|nhieu|bn)\\b.*\\bngan sach\\b.*|.*\\bngan sach\\b.*\\bcon\\b.*") && category != null)
            return PhraseStep.as(category == null ? "ngân sách" : "ngân sách " + category + " còn bao nhiêu?");
        if (f.matches(".*\\b(?:qua tay|vung tay|tieu nhieu qua|chi tieu (?:co )?on|tieu hoang)\\b.*") && f.matches(".*\\b(?:khong|chua|k|ko)$")) return PhraseStep.as("/taichinh");
        // Chuyến đi
        if (f.matches("tong(?: chi)?(?: ca)? chuyen(?: nay| di| di nay)?|(?:ca )?chuyen(?: di)? nay (?:het|ton|tieu)? ?" + EverydayText.HOW_MUCH)) return PhraseStep.as("tổng chi chuyến này");
        if (f.matches("(?:cac |may |nhung )?chuyen (?:di )?(?:truoc|cu|da di|truoc day)(?: cua (?:minh|toi))?|(?:xem )?(?:cac|may) chuyen(?: di)?(?: cua (?:minh|toi))?")) return PhraseStep.as("danh sách chuyến");
        // Ví
        if (f.matches("(?:vi nao|cai vi nao) (?:con )?(?:nhieu|it).*|(?:minh|toi) co (?:bao nhieu|may|nhung) vi(?: nao)?|(?:tong )?tien trong (?:cac |tat ca )?vi(?: .*)?")) return PhraseStep.as("danh sách ví");
        for (String wallet : spending.walletNames(uid))
            if (f.matches("(?:vi )?" + Pattern.quote(ChatLanguage.fold(wallet)) + " con(?: lai)? " + EverydayText.HOW_MUCH + "|(?:con|the|vay) (?:vi )?" + Pattern.quote(ChatLanguage.fold(wallet)) + "(?: thi sao| sao| the nao)?")) return PhraseStep.as("ví " + wallet + " còn bao nhiêu");
        // Nợ
        if (f.matches("(?:nhung )?ai (?:van |con )?chua tra(?: tien| no)?(?: cho)? (?:minh|toi|tui)|(?:nhung )?ai (?:dang |con )?(?:thieu|no) (?:tien )?(?:minh|toi|tui)")) return PhraseStep.as("ai nợ tôi?");
        if (f.matches("(?:no nan|cong no|tinh hinh no)(?: .*)?|(?:minh|toi) no hay (?:duoc|bi) no.*|(?:tong )?no hai chieu")) return PhraseStep.as("công nợ");
        if (f.matches("(?:khoan|cai|mon) no (?:kia|do|ay|nay|hoi nay|luc nay|vua roi)(?: con)?(?: lai)? " + EverydayText.HOW_MUCH)) {
            var all = financeFocusService.balances(uid);
            if (all.size() == 1) return PhraseStep.as(all.getFirst().receivable() ? all.getFirst().name() + " còn nợ tôi bao nhiêu?" : "tôi còn nợ " + all.getFirst().name() + " bao nhiêu?");
            return PhraseStep.as("công nợ");
        }
        // Vừa nói chuyện chi tiêu thì "hôm nay bao nhiêu" là hỏi tổng chi
        if (!when.isEmpty() && "S".equals(conversationMemoryService.recent(account).last()) && f.matches("(?:the |vay |con )?(?:hom nay|hom qua|hom kia|nay|tuan nay|tuan truoc|thang nay|thang truoc) (?:la |het |tong )?bao nhieu(?: tien| roi)*")) return PhraseStep.as("tổng chi " + when);
        // Khoản lớn nhất, trung bình
        if (f.matches(".*\\b(?:khoan|muc|cai|thu) (?:nao|gi|chi)?.*\\b(?:lon nhat|nhieu nhat|ngon nhat|ton nhat|dat nhat|cao nhat|nhieu tien nhat)\\b.*|.*\\b(?:tieu|chi|ton|xai) (?:nhieu nhat|nhieu tien nhat) (?:vao|cho|o)?.*"))
            return biggest(uid, account, when.isEmpty() ? "tháng này" : when, today);
        if (f.matches(".*\\b(?:trung binh|binh quan)\\b.*\\b(?:tieu|chi|xai|ngay)\\b.*")) return PhraseStep.say(expenseReportService.average(uid, today));
        if (f.matches("(?:chi tieu |tieu |chi )?thang nay (?:chi |tieu |so |co )*(?:so )?voi thang truoc.*|so (?:sanh )?(?:chi tieu )?thang nay (?:voi|va) thang truoc.*"))
            return PhraseStep.as("tháng này tôi tiêu nhiều hơn tháng trước bao nhiêu");
        if (f.matches("(?:cho (?:minh |toi )?)?(?:xem )?(?:bao cao|tong ket|thong ke|tong hop)(?: chi tieu| thu chi)? (?:hom nay|hom qua|tuan nay|tuan truoc|thang nay|thang truoc|thang \\d{1,2})(?: di)?")) return PhraseStep.as("thu chi " + when);
        if (f.matches("(?:cho (?:minh |toi )?)?(?:xem|liet ke|ke|cho xem) (?:lai )?(?:cac |nhung |tat ca |het )?(?:khoan|chi tieu|giao dich|mon)(?: chi| thu| tieu| chi tieu)? .*") && !when.isEmpty()
                || f.matches("(?:hom nay|hom qua|hom kia|tuan nay|tuan truoc|nay) " + EverydayText.ME + "?(?:da )?(?:tieu|chi|mua|xai) (?:nhung )?gi(?: roi)?")) return PhraseStep.as("chi tiết thu chi " + when);
        if (f.matches("^.*\\b(?:dot|xai|tieu|nuong|bay|chi)(?: het| mat| ton)* " + EverydayText.HOW_MUCH + "$") && category == null
                && !f.matches(".*\\b(?:thu|kiem|luong|no|vi|an uong|xang|dien|nha|so voi|neu|gia su|moi ngay)\\b.*")) return PhraseStep.as("tổng chi " + (when.isEmpty() ? "hôm nay" : when));
        return null;
    }

    @Override
    public PhraseStep biggest(long uid, long account, String when, LocalDate today) {
        var id = expenseReportService.largestId(uid, when, today);
        var old = conversationMemoryService.recent(account);
        id.ifPresent(x -> conversationMemoryService.remember(account, new RecentItem(old.reminder(), x, old.note(), "S", time.now().getEpochSecond()), 1800));
        conversationMemoryService.topic(account, "Q", when);
        return PhraseStep.say(expenseReportService.largest(uid, when, today));
    }
}
