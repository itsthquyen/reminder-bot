package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.constants.FollowUpTextPatterns;
import vn.botnhacviec.conversation.constants.NoteFollowUpResolverCommands;
import vn.botnhacviec.conversation.constants.NoteFollowUpResolverMessages;
import vn.botnhacviec.conversation.constants.NoteFollowUpResolverPatterns;
import vn.botnhacviec.conversation.constants.RecentKind;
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
        boolean live = RecentKind.NOTE.equals(recent.last()) && recent.note() != null, plain = FollowUpText.plain(s);
        String text = live ? shownItemMemoryService.noteText(user.getId(), recent.note()).orElse(null) : null;
        // Nội dung nhạy cảm và các lệnh sửa, xóa quen thuộc đã có bộ ghi chú lo, kèm kiểm tra phiên bản
        if (text != null && !ChatLanguage.sensitive(text) && !NoteFollowUpResolverPatterns.XOA_SUA_DOI_CHINH.matcher(g).matches()) {
            if (NoteFollowUpResolverPatterns.GI_XEM_DOC_GUI.matcher(g).matches() && NoteFollowUpResolverPatterns.VUA_MOI_CAI_DO.matcher(g).matches() && FollowUpText.left(s, FollowUpText.Words.of(FollowUpTextPatterns.BASE, NoteFollowUpResolverMessages.GI_DAY_LUU_GHI_CHU), plain).isEmpty())
                return PhraseStep.say(NoteFollowUpResolverMessages.NOTE_TEXT.formatted(recent.note(), text));
            if (NoteFollowUpResolverPatterns.XOA_BO_HUY_GO.matcher(g).matches() && FollowUpText.left(s, FollowUpText.DROP, plain).isEmpty())
                return PhraseStep.as(NoteFollowUpResolverCommands.XOA_DI);
            var add = NoteFollowUpResolverPatterns.VA_THEM_LA_VAO.matcher(f);
            if (add.matches() && !NoteFollowUpResolverPatterns.VAO_RA_GHI_CHU.matcher(f).matches()) return PhraseStep.as(NoteFollowUpResolverCommands.SUA_GHI_CHU_THANH.formatted(recent.note(), text, s.substring(Math.max(0, s.length() - f.length()) + add.start(1), Math.max(0, s.length() - f.length()) + add.end(1))));
            var value = FollowUpText.left(s, FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, NoteFollowUpResolverMessages.ROI_GIO_BAY_THANH), plain);
            if (value.size() == 1 && !f.equals(ChatLanguage.fold(value.getFirst())) && !MoneyMention.has(g) && NoteFollowUpResolverPatterns.NOTE_PATTERN.matcher(value.getFirst()).matches() && NoteFollowUpResolverPatterns.NOTE_PATTERN_2.matcher(ChatLanguage.fold(text)).matches())
                return PhraseStep.as(NoteFollowUpResolverCommands.SUA_GHI_CHU_THANH_2.formatted(recent.note(), ItemEditText.replaceValue(text, original(s, value.getFirst()))));
        }
        // "mã két giờ là 9999": gọi đúng tên một ghi chú đã lưu
        var named = NoteFollowUpResolverPatterns.SUA_DOI_CAP_NHAT.matcher(g);
        if (named.matches() && !MoneyMention.has(g) && NoteFollowUpResolverPatterns.SUA_DOI_CAP_NHAT_2.matcher(g).matches()) {
            var hit = shownItemMemoryService.noteNamed(user.getId(), named.group(1).strip());
            if (hit.isPresent()) return PhraseStep.as(NoteFollowUpResolverCommands.SUA_GHI_CHU_THANH_2.formatted(hit.get().getKey(), ItemEditText.replaceValue(hit.get().getValue(), s.substring(named.start(2), named.end(2)))));
        }
        return null;
    }

    private static String original(String s, String lower) {
        var m = Pattern.compile("(?iu)" + Pattern.quote(lower)).matcher(s);
        return m.find() ? m.group() : lower;
    }
}
