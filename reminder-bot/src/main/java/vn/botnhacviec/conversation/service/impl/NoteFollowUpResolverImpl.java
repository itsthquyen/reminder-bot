package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.service.EverydayPhraseService.*;
import vn.botnhacviec.conversation.service.ItemEditService;
import vn.botnhacviec.conversation.service.NoteFollowUpResolver;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.utils.FollowUpText;
import vn.botnhacviec.conversation.utils.ItemEditText;
import vn.botnhacviec.conversation.utils.MoneyMention;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.user.domain.AppUser;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class NoteFollowUpResolverImpl implements NoteFollowUpResolver {

    private final ItemEditService edits;
    private final ShownItemMemoryService shownItemMemoryService;

    public NoteFollowUpResolverImpl(ItemEditService edits, ShownItemMemoryService shownItemMemoryService) {
        this.edits = edits;
        this.shownItemMemoryService = shownItemMemoryService;
    }

    @Override
    public PhraseStep note(AppUser user, long account, RecentItem recent, String s, String g, String f) {
        boolean live = "N".equals(recent.last()) && recent.note() != null, plain = FollowUpText.plain(s);
        String text = live ? shownItemMemoryService.noteText(user.getId(), recent.note()).orElse(null) : null;
        // Nội dung nhạy cảm và các lệnh sửa, xóa quen thuộc đã có bộ ghi chú lo, kèm kiểm tra phiên bản
        if (text != null && !ChatLanguage.sensitive(text) && !g.matches("(?:xoa|sua|doi|chinh|cap nhat) (?:lai |thanh |sang )?[^ ]*(?: [^ ]+)?|xoa\\b.*|huy")) {
            if (g.matches(".*\\b(?:gi|xem|doc|gui lai|moi nhat)\\b.*") && g.matches(".*\\b(?:vua|moi|cai|do|nay|lai)\\b.*") && FollowUpText.left(s, FollowUpText.Words.of(FollowUpText.BASE, "gì đấy lưu ghi chú note đọc xem gửi mới nhất nhắc rồi đã"), plain).isEmpty())
                return PhraseStep.say("📝 #" + recent.note() + " " + text);
            if (g.matches(".*\\b(?:xoa|bo|huy|go|khong can luu|khoi luu)\\b.*") && FollowUpText.left(s, FollowUpText.DROP, plain).isEmpty())
                return PhraseStep.as("xóa đi");
            var add = Pattern.compile("^(?:a |va )*(?:them(?: la| vao do| vao)?|ghi them|bo sung(?: them)?|note them|ghi chu them:?)(?: la)? (.+?)(?: nua| nhe| nha)*$").matcher(f);
            if (add.matches() && !f.matches(".*\\b(?:vao|ra) (?:ghi chu|so tay|muc|note)\\b.*|them (?:ghi chu|note|muc)\\b.*")) return PhraseStep.as("sửa ghi chú #" + recent.note() + " thành " + text + ", " + s.substring(Math.max(0, s.length() - f.length()) + add.start(1), Math.max(0, s.length() - f.length()) + add.end(1)));
            var value = FollowUpText.left(s, FollowUpText.Words.of(FollowUpText.BASE, FollowUpText.CHANGE, "rồi giờ bây thành"), plain);
            if (value.size() == 1 && !f.equals(ChatLanguage.fold(value.getFirst())) && !MoneyMention.has(g) && value.getFirst().matches("[\\p{L}\\d-]*\\d[\\p{L}\\d-]*") && ChatLanguage.fold(text).matches(".*\\d.*"))
                return PhraseStep.as("sửa ghi chú #" + recent.note() + " thành " + ItemEditText.replaceValue(text, original(s, value.getFirst())));
        }
        // "mã két giờ là 9999": gọi đúng tên một ghi chú đã lưu
        var named = Pattern.compile("^(?:sua|doi|cap nhat)?(?: lai)? ?(.{2,40}?) (?:(?:doi|sua|chuyen)(?: lai)? (?:thanh|sang)|gio la|bay gio la|gio doi thanh|thanh|sang|moi la)? ?([a-z\\d-]*\\d[a-z\\d-]*)(?: roi)?$").matcher(g);
        if (named.matches() && !MoneyMention.has(g) && g.matches(".*\\b(?:sua|doi|cap nhat|gio la|thanh)\\b.*")) {
            var hit = shownItemMemoryService.noteNamed(user.getId(), named.group(1).strip());
            if (hit.isPresent()) return PhraseStep.as("sửa ghi chú #" + hit.get().getKey() + " thành " + ItemEditText.replaceValue(hit.get().getValue(), s.substring(named.start(2), named.end(2))));
        }
        return null;
    }

    private static String original(String s, String lower) {
        var m = Pattern.compile("(?iu)" + Pattern.quote(lower)).matcher(s);
        return m.find() ? m.group() : lower;
    }
}
