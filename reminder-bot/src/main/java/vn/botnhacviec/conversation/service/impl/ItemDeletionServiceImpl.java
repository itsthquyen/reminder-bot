package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ItemDeletionMessages;
import vn.botnhacviec.conversation.constants.ItemDeletionPatterns;
import vn.botnhacviec.conversation.constants.ItemEditTextPatterns;
import vn.botnhacviec.conversation.dto.ItemEditStep;
import vn.botnhacviec.conversation.dto.PendingDeletion;
import vn.botnhacviec.conversation.dto.ShownItems;
import vn.botnhacviec.conversation.service.ItemDeletionService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.utils.ItemEditText;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.note.dto.NoteDeletionTarget;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ItemDeletionServiceImpl implements ItemDeletionService {

    private final NoteService notes;
    private final TimeProvider time;
    private final ReminderService reminders;
    private final ConversationFocusService focus;
    private final ShownItemMemoryService shownItemMemoryService;

    public ItemDeletionServiceImpl(
            NoteService notes,
            TimeProvider time,
            ReminderService reminders,
            ConversationFocusService focus,
            ShownItemMemoryService shownItemMemoryService) {
        this.notes = notes;
        this.time = time;
        this.reminders = reminders;
        this.focus = focus;
        this.shownItemMemoryService = shownItemMemoryService;
    }

    @Override
    public Optional<OutgoingMessage> askDelete(AppUser user, Long account, ShownItems current, String number, boolean photoOnly) {
        if (photoOnly) {
            var photos = current.ids().stream().filter(id -> notes.deletionTarget(user.getId(), id)
                    .map(NoteDeletionTarget::photo).orElse(false)).toList();
            if (photos.isEmpty()) {
                shownItemMemoryService.clear(account);
                return ItemEditText.say(ItemDeletionMessages.KHONG_CO_ANH_TRONG_MUC);
            }
            current = new ShownItems(false, photos, ItemEditStep.VIEW, current.until(), null, current.versions());
        }
        if (number != null && (current.reminder() || !current.ids().contains(Long.valueOf(number)))) {
            shownItemMemoryService.clear(account);
            return ItemEditText.say(ItemDeletionMessages.MA_DO_KHONG_NAM_TRONG);
        }
        if (current.ids().size() > 1 && number == null) {
            shownItemMemoryService.remember(account, new ShownItems(false, current.ids(), ItemEditStep.CHOOSE_DELETE, time.now()
                    .plusSeconds(TalkTimeouts.CONFIRMATION_SECONDS), null, current.versions()));
            return ItemEditText.say(ItemDeletionMessages.BAN_MUON_XOA_GHI_CHU.formatted(current.ids().stream()
                    .map(id -> "#" + id).collect(Collectors.joining(", "))));
        }
        long id = number == null ? current.ids().getFirst() : Long.parseLong(number);
        Instant version;
        String question;
        if (current.reminder()) {
            var item = reminders.upcoming(user.getId()).stream().filter(r -> r.getId() == id).findFirst();
            if (item.isEmpty()) {
                shownItemMemoryService.clear(account);
                return ItemEditText.say(ItemDeletionMessages.LICH_NAY_KHONG_CON_CHO);
            }
            var r = item.get();
            version = r.getUpdatedAt();
            question = ItemDeletionMessages.BAN_MUON_HUY_VAO.formatted((r.isRecurring() ? ItemDeletionMessages.CA_LICH_NHAC_LAP
                    : ItemDeletionMessages.LOI_NHAC), id, VnFormat.when(LocalDateTime.ofInstant(r.getEventAt(), user.zone()),
                    time.nowIn(user.zone()).toLocalDate()));
        } else {
            var target = notes.deletionTarget(user.getId(), id);
            if (target.isEmpty()) {
                shownItemMemoryService.clear(account);
                return ItemEditText.say(ItemDeletionMessages.KHONG_CO_GHI_CHU_MINH.formatted(id));
            }
            version = target.get().updatedAt();
            question = ItemDeletionMessages.BAN_MUON_XOA_VINH_VIEN.formatted((target.get().photo()
                    ? ItemDeletionMessages.ANH_CUNG_CHU_THICH_VA.formatted(id) : ItemDeletionMessages.GHI_CHU.formatted(id)));
        }
        if (current.versions() != null && !version.equals(current.versions().get(id))) {
            shownItemMemoryService.clear(account);
            return ItemEditText.say(ItemDeletionMessages.MUC_DA_THAY_DOI_TU);
        }
        return Optional.of(prompt(account, current.reminder(), Map.of(id, version), question));
    }

    @Override
    public OutgoingMessage askNote(AppUser user, Long account, String arg) {
        if (!ItemDeletionPatterns.ASK_NOTE_PATTERN.matcher(arg).matches()) return OutgoingMessage.of(ItemDeletionMessages.GO_XOAGHICHU_KEM_MA_TRONG);
        long id = Long.parseLong(arg.replace("#", ""));
        ShownItems target = new ShownItems(false, List.of(id), ItemEditStep.VIEW, time.now(), null);
        return askDelete(user, account, target, null, false).orElseThrow();
    }

    @Override
    public OutgoingMessage askReminders(AppUser user, Long account, List<Integer> numbers) {
        var upcoming = reminders.upcoming(user.getId());
        Map<Long, Instant> versions = new LinkedHashMap<>();
        StringBuilder question = new StringBuilder(ItemDeletionMessages.BAN_MUON_XOA_LICH_NHAC.formatted(numbers.size()));
        for (int n : numbers) {
            if (n < 1 || n > upcoming.size()) {
                return OutgoingMessage.of(ItemDeletionMessages.KHONG_CO_VIEC_SO_CHUA.formatted(n));
            }
            var r = upcoming.get(n - 1);
            versions.put(r.getId(), r.getUpdatedAt());
            String title = r.getContent().replaceAll("\\s+", " ");
            if (ChatLanguage.password(title)) title = ItemDeletionMessages.DA_AN_NOI_DUNG;
            if (title.length() > ConversationLimits.MAX_TITLE_SHOWN) title = title.substring(0, ConversationLimits.MAX_TITLE_SHOWN) + "…";
            question.append("\n").append(n).append(". ").append(title).append(" · ")
                    .append(VnFormat.when(LocalDateTime.ofInstant(r.getEventAt(), user.zone()), time.nowIn(user.zone()).toLocalDate()));
            if (r.isRecurring()) question.append(ItemDeletionMessages.HUY_CA_LICH_LAP);
            if (question.length() > ConversationLimits.MAX_DELETE_LIST) return OutgoingMessage.of(ItemDeletionMessages.DANH_SACH_QUA_DAI_DE);
        }
        return prompt(account, true, versions, question.toString());
    }

    private OutgoingMessage prompt(Long account, boolean reminder, Map<Long, Instant> versions, String question) {
        String token = UUID.randomUUID().toString();
        shownItemMemoryService.remember(account, new ShownItems(reminder, List.copyOf(versions.keySet()), ItemEditStep.CONFIRM_DELETE,
                time.now().plusSeconds(TalkTimeouts.CONFIRMATION_SECONDS), new PendingDeletion(token, Map.copyOf(versions))));
        return new OutgoingMessage(ItemDeletionMessages.TRONG_5_PHUT_CHON_NUT.formatted(question),
                List.of(List.of(new Button(ItemDeletionMessages.XAC_NHAN_XOA, ItemEditTextPatterns.DELETE_BUTTON + "yes:" + token),
                        new Button(ItemDeletionMessages.HUY, ItemEditTextPatterns.DELETE_BUTTON + "no:" + token))));
    }

    @Override
    public String pressDelete(AppUser user, Long account, String data) {
        ShownItems current = focus.get(account, FocusSlot.SHOWN_ITEMS,ShownItems.class);
        if (current != null && current.step() == ItemEditStep.CONFIRM_DELETE && time.now().isBefore(current.until())) {
            String token = current.deletion().token();
            if (data.equals(ItemEditTextPatterns.DELETE_BUTTON + "yes:" + token)) {
                return confirmDelete(user, account, current).orElseThrow().text();
            }
            if (data.equals(ItemEditTextPatterns.DELETE_BUTTON + "no:" + token) && focus.consume(account,0,current)) {
                return ItemDeletionMessages.DA_HUY_YEU_CAU_XOA;
            }
        }
        return ItemDeletionMessages.NUT_NAY_DA_HET_HAN;
    }

    @Override
    public Optional<OutgoingMessage> confirmDelete(AppUser user, Long account, ShownItems current) {
        if (current == null || current.step() != ItemEditStep.CONFIRM_DELETE || !focus.consume(account,0,current)) {
            return ItemEditText.say(ItemDeletionMessages.CHUA_CO_YEU_CAU_XOA);
        }
        long id = current.ids().getFirst();
        var versions = current.deletion().versions();
        boolean done = current.reminder() ? reminders.cancelUnchanged(user.getId(), versions)
                : notes.deleteUnchanged(user.getId(), id, versions.get(id));
        if (!done) return ItemEditText.say(ItemDeletionMessages.MUC_NAY_DA_THAY_DOI);
        if (versions.size() > 1) return ItemEditText.say(ItemDeletionMessages.DA_HUY_LICH_NHAC.formatted(versions.size()));
        return ItemEditText.say((current.reminder() ? ItemDeletionMessages.DA_HUY_LICH_NHAC_2 : ItemDeletionMessages.DA_XOA_VINH_VIEN_GHI) + id + ".");
    }
}
