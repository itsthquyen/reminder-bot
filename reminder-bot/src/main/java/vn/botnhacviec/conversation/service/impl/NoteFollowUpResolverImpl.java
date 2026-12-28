package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.conversation.constants.FollowUpTextPatterns;
import vn.botnhacviec.conversation.constants.NoteFollowUpResolverCommands;
import vn.botnhacviec.conversation.constants.NoteFollowUpResolverMessages;
import vn.botnhacviec.conversation.constants.NoteFollowUpResolverPatterns;
import vn.botnhacviec.conversation.constants.RecentKind;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.NoteFollowUpResolver;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.utils.FollowUpText;
import vn.botnhacviec.conversation.utils.ItemEditText;
import vn.botnhacviec.conversation.utils.MoneyMention;
import vn.botnhacviec.focus.dto.RecentItem;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.user.domain.AppUser;

@Service
public class NoteFollowUpResolverImpl implements NoteFollowUpResolver {

    private final ShownItemMemoryService shownItemMemoryService;

    public NoteFollowUpResolverImpl(ShownItemMemoryService shownItemMemoryService) {
        this.shownItemMemoryService = shownItemMemoryService;
    }

    @Override
    public PhraseStep note(AppUser user, long account, RecentItem recent, String s, String g, String f) {
        return Decision.firstOf(new NoteTurn(user, account, recent, s, g, f), null,
                this::recentNote, this::namedNote);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class NoteTurn {
        private final AppUser user;
        private final long account;
        private final RecentItem recent;
        private final String s;
        private final String g;
        private final String f;

        private NoteTurn(AppUser user, long account, RecentItem recent, String s, String g, String f) {
            this.user = user;
            this.account = account;
            this.recent = recent;
            this.s = s;
            this.g = g;
            this.f = f;
        }
    }

    /** Ghi chú vừa lưu: đọc lại, xóa, thêm, sửa giá trị. */
    private Decision<PhraseStep> recentNote(NoteTurn turn) {
        boolean live = RecentKind.NOTE.equals(turn.recent.last()) && turn.recent.note() != null;
        boolean plain = FollowUpText.plain(turn.s);
        String text = live ? shownItemMemoryService.noteText(turn.user.getId(), turn.recent.note()).orElse(null) : null;
        // Nội dung nhạy cảm và các lệnh sửa, xóa quen thuộc đã có bộ ghi chú lo, kèm kiểm tra phiên bản
        if (text != null && !ChatLanguage.sensitive(text) && !NoteFollowUpResolverPatterns.XOA_SUA_DOI_CHINH.matcher(turn.g).matches()) {
            if (NoteFollowUpResolverPatterns.GI_XEM_DOC_GUI.matcher(turn.g).matches()
                    && NoteFollowUpResolverPatterns.VUA_MOI_CAI_DO.matcher(turn.g).matches()
                    && FollowUpText.left(turn.s, FollowUpText.Words.of(FollowUpTextPatterns.BASE,
                    NoteFollowUpResolverMessages.GI_DAY_LUU_GHI_CHU), plain).isEmpty())
                return Decision.of(PhraseStep.say(NoteFollowUpResolverMessages.NOTE_TEXT.formatted(turn.recent.note(), text)));
            if (NoteFollowUpResolverPatterns.XOA_BO_HUY_GO.matcher(turn.g).matches() && FollowUpText.left(turn.s, FollowUpText.DROP, plain).isEmpty())
                return Decision.of(PhraseStep.as(NoteFollowUpResolverCommands.XOA_DI));
            var add = NoteFollowUpResolverPatterns.VA_THEM_LA_VAO.matcher(turn.f);
            if (add.matches() && !NoteFollowUpResolverPatterns.VAO_RA_GHI_CHU.matcher(turn.f)
                    .matches()) return Decision.of(PhraseStep.as(NoteFollowUpResolverCommands.SUA_GHI_CHU_THANH.formatted(
                            turn.recent.note(), text, turn.s.substring(Math.max(0, turn.s.length() - turn.f.length()) + add.start(1),
                            Math.max(0, turn.s.length() - turn.f.length()) + add.end(1)))));
            var value = FollowUpText.left(turn.s, FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE,
                    NoteFollowUpResolverMessages.ROI_GIO_BAY_THANH), plain);
            if (value.size() == 1 && !turn.f.equals(ChatLanguage.fold(value.getFirst())) && !MoneyMention.has(turn.g)
                    && NoteFollowUpResolverPatterns.NOTE_PATTERN.matcher(value.getFirst()).matches()
                    && NoteFollowUpResolverPatterns.NOTE_PATTERN_2.matcher(ChatLanguage.fold(text)).matches())
                return Decision.of(PhraseStep.as(NoteFollowUpResolverCommands.SUA_GHI_CHU_THANH_2.formatted(turn.recent.note(),
                        ItemEditText.replaceValue(text, original(turn.s, value.getFirst())))));
        }
        return Decision.next();
    }

    /** "mã két giờ là 9999": gọi đúng tên một ghi chú đã lưu. */
    private Decision<PhraseStep> namedNote(NoteTurn turn) {
        // "mã két giờ là 9999": gọi đúng tên một ghi chú đã lưu
        var named = NoteFollowUpResolverPatterns.SUA_DOI_CAP_NHAT.matcher(turn.g);
        if (named.matches() && !MoneyMention.has(turn.g) && NoteFollowUpResolverPatterns.SUA_DOI_CAP_NHAT_2.matcher(turn.g).matches()) {
            var hit = shownItemMemoryService.noteNamed(turn.user.getId(), named.group(1).strip());
            if (hit.isPresent()) return Decision.of(PhraseStep.as(NoteFollowUpResolverCommands.SUA_GHI_CHU_THANH_2.formatted(hit.get()
                    .getKey(), ItemEditText.replaceValue(hit.get().getValue(), turn.s.substring(named.start(2), named.end(2))))));
        }
        return Decision.of(null);
    }

    private static String original(String s, String lower) {
        var m = NoteFollowUpResolverPatterns.exactly(lower).matcher(s);
        return m.find() ? m.group() : lower;
    }
}
