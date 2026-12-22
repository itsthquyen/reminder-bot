package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.service.DebtFollowUpResolver;
import vn.botnhacviec.conversation.service.EverydayPhraseService.*;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.FollowUpText;
import vn.botnhacviec.expense.dto.DebtBalance;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class DebtFollowUpResolverImpl implements DebtFollowUpResolver {

    // ------------------------------------------------------------------ nợ

    private static final FollowUpText.Words PAY = FollowUpText.Words.of(FollowUpText.BASE, "nó hắn ổng cổ ảnh chỉ họ ấy trả đưa gửi chuyển ck khoản nhận thu được trước bớt rồi đã thanh toán tiền hoàn");
    private static final FollowUpText.Words MORE = FollowUpText.Words.of(FollowUpText.BASE, "nó hắn ổng cổ họ ấy vay mượn thêm tiếp lấy");

    private final ExpenseConversationService spending;
    private final FinanceFocusService financeFocusService;

    public DebtFollowUpResolverImpl(ExpenseConversationService spending, FinanceFocusService financeFocusService) {
        this.spending = spending;
        this.financeFocusService = financeFocusService;
    }

    @Override
    public PhraseStep debt(long uid, long account, RecentItem recent, String s, String g, LocalDateTime now) {
        if (!"D".equals(recent.last()) || financeFocusService.awaiting(uid, account)) return null;
        if (financeFocusService.balances(uid).stream().anyMatch(DebtBalance::receivable) && g.matches("(?:con )?(?:nhung )?ai (?:nua |con )?(?:chua tra|no|chua dua|chua gui)(?: minh| toi| tien)*|con (?:nhung )?ai(?: nua)?|(?:tong(?: cong)?|moi nguoi|ho|con)(?: (?:ho|moi nguoi|con|dang|phai))* (?:no|thu)(?: (?:minh|toi|la|tat ca))* (?:bao nhieu|nhieu|nhiu|bn).*")) return PhraseStep.as("ai nợ tôi?");
        var last = financeFocusService.lastBalance(uid, account).orElse(null);
        if (last == null) return null;
        boolean plain = FollowUpText.plain(s);
        String who = last.name(), spoken = FollowUpText.spokenMoney(s), m = ChatLanguage.fold(spoken);
        // "thứ 6 nhắc mình đòi nó": bot phải nhớ "nó" là ai
        if (g.matches(".*\\bnhac\\b.*")) {
            var ask = Pattern.compile("^(.*\\bnhac\\b(?: (?:minh|toi|tui))?(?: .*?)?) ?\\b(doi|hoi|goi|thu|tra)(?: (?:no|han|ong ay|ba ay|ho|ban ay))?(?: (?:tien|no))?$").matcher(g);
            if (ask.matches()) return PhraseStep.as(s.substring(0, ask.end(1)).strip() + " " + s.substring(ask.start(2), ask.end(2)) + " " + (ask.group(2).equals("tra") ? "" : "nợ ") + who + " " + last.amount() / 1000 + "k");
            return null;
        }
        var amount = Pattern.compile(EverydayText.AMT).matcher(m);
        if (amount.find()) {
            String value = EverydayText.compact(spoken.substring(amount.start(1), amount.end(1)));
            String rest = spoken.substring(0, amount.start(1)) + " " + spoken.substring(amount.end(1));
            if (amount.find()) return null;
            String rf = ChatLanguage.fold(rest);
            if (g.matches("(?:da |vua |moi )?(?:nhan lai|tra them) .*") || rf.matches(".*\\b(?:nham|lon|sai|luc nay|hoi nay)\\b.*") && financeFocusService.lastDebtWasPayment(uid, account)) return null;
            if (rf.matches(".*\\b(?:vay|muon|lay) (?:them|tiep)\\b.*") || last.receivable() && rf.matches(".*\\bthem\\b.*") && FollowUpText.left(rest, MORE, plain).isEmpty())
                return PhraseStep.as(last.receivable() ? "cho " + who + " vay thêm " + value : "vay thêm " + who + " " + value);
            if (rf.matches(".*\\b(?:tra|dua|gui|chuyen|ck|nhan|thu|hoan|thanh toan)\\b.*") && FollowUpText.left(rest, PAY, plain).isEmpty())
                return PhraseStep.as(last.receivable() ? who + " trả tôi " + value : "đã trả " + who + " " + value);
            if (FollowUpText.left(rest, FollowUpText.MONEY_FILL, plain).isEmpty() && !financeFocusService.lastDebtWasPayment(uid, account))
                return PhraseStep.as(last.receivable() ? who + " nợ tôi " + value : "tôi nợ " + who + " " + value);
            // "Hoa cũng vay 300k", "còn Hoa 300k"
            var other = FollowUpText.left(rest, FollowUpText.Words.of(FollowUpText.BASE, "cũng nữa vay mượn cả thêm"), plain);
            if (!other.isEmpty() && other.size() <= 3 && rf.matches(".*\\b(?:cung|nua|con|thi|ca|muon|vay)\\b.*") && last.receivable()) {
                String name = String.join(" ", other);
                var original = Pattern.compile("(?iu)" + Pattern.quote(name)).matcher(rest);
                if (original.find() && Character.isUpperCase(original.group().charAt(0))) return PhraseStep.as(original.group() + " mượn tôi " + value);
            }
            return null;
        }
        if (g.matches(".*\\b(?:tra|dua|gui|chuyen|ck|nhan|thanh toan|het no|xong no|chuyen khoan)\\b.*") && g.matches(".*\\b(?:het|du|xong|roi)\\b.*") && !g.matches(".*\\b(?:chua|khong|mai|se|hua)\\b.*")
                && FollowUpText.left(s, FollowUpText.Words.of(FollowUpText.BASE, "nó hắn ổng cổ họ ấy trả đưa gửi chuyển ck khoản nhận hết đủ xong rồi nợ đã thanh toán tiền"), plain).isEmpty())
            return PhraseStep.as(last.receivable() ? who + " trả tôi " + last.amount() + "đ" : "đã trả hết nợ " + who);
        if (g.matches(".*\\b(?:bao nhieu|nhieu|nhiu|may|bn|bnh)\\b.*") && FollowUpText.left(s, FollowUpText.Words.of(FollowUpText.BASE, "nó hắn ổng cổ họ ấy nợ thiếu bao nhiêu mấy bn bnh phải trả tiền tổng nhiu"), plain).isEmpty() && !g.matches(".*\\b(?:moi nguoi|tong cong)\\b.*"))
            return PhraseStep.as(last.receivable() ? who + " còn nợ tôi bao nhiêu?" : "tôi còn nợ " + who + " bao nhiêu?");
        return null;
    }
}
