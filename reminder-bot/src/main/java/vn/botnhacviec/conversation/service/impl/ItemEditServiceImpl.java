package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.ItemActions;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.ItemEditMessages;
import vn.botnhacviec.conversation.constants.ItemEditPatterns;
import vn.botnhacviec.conversation.dto.ItemEditStep;
import vn.botnhacviec.conversation.dto.ShownItems;
import vn.botnhacviec.conversation.service.ItemDeletionService;
import vn.botnhacviec.conversation.service.ItemEditService;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.conversation.utils.ChatIntent;
import vn.botnhacviec.conversation.utils.FollowUpText;
import vn.botnhacviec.conversation.utils.ItemEditText;
import vn.botnhacviec.conversation.utils.ReplyBuilder;
import vn.botnhacviec.expense.utils.ExpenseCommandParser;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TalkWords;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.note.dto.NoteDeletionTarget;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.note.utils.NoteSearchRanker;
import vn.botnhacviec.reminder.constants.ReminderConstants;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ItemEditServiceImpl implements ItemEditService {
    private final ConversationFocusService focus;
    private final NoteService notes;
    private final ReminderService reminders;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;

    private final ReminderDraftService plans;

    private final ItemDeletionService itemDeletionService;
    private final ShownItemMemoryService shownItemMemoryService;

    public ItemEditServiceImpl(NoteService notes, ReminderService reminders, VietnameseTimeParser parser, TimeProvider time, ConversationFocusService focus, ReminderDraftService plans, ItemDeletionService itemDeletionService, ShownItemMemoryService shownItemMemoryService) {
        this.itemDeletionService = itemDeletionService;
        this.shownItemMemoryService = shownItemMemoryService;
        this.plans = plans;
        this.focus=focus;
        this.notes = notes;
        this.reminders = reminders;
        this.parser = parser;
        this.time = time;
    }

    @Override
    public Optional<OutgoingMessage> handle(AppUser user, Long account, String raw) {
        ShownItems current = focus.get(account, FocusSlot.SHOWN_ITEMS,ShownItems.class);
        if (current != null && !time.now().isBefore(current.until())) {
            focus.consume(account,0,current);
            current = null;
        }
        String text = TextNormalizer.nfc(raw);
        String f = ChatLanguage.fold(text);
        String command = ItemEditPatterns.HANDLE_PATTERN.matcher(f.replaceAll("\\s+", " ")).replaceFirst("").strip();
        if (current == null && ItemEditPatterns.SUA_DOI_LAI_CAI.matcher(command).matches())
            return Optional.empty();
        if (current != null && current.step() != ItemEditStep.VIEW &&
                (ItemEditPatterns.CANCEL.matcher(command).matches() || ItemEditPatterns.CAI_MUC_VUA_ROI.matcher(command).matches())) {
            shownItemMemoryService.clear(account);
            return ItemEditText.say(current.step() == ItemEditStep.EDIT ? ItemEditMessages.DA_HUY_SUA_NOI_DUNG
                    : ItemEditMessages.DA_HUY_YEU_CAU_XOA);
        }
        if (current != null && (ItemEditPatterns.SUA_DOI_CHINH_XOA.matcher(command).matches()
                || current.step() == ItemEditStep.EDIT && ItemEditPatterns.NEU_GIA_SU_HAY.matcher(command).matches())) {
            shownItemMemoryService.clear(account);
            return ItemEditText.say(ItemEditMessages.CHUA_THAY_DOI_GI_HAY);
        }
        if (current != null && current.step() != ItemEditStep.CONFIRM_DELETE && !text.contains("\n")) {
            if (current.step() == ItemEditStep.EDIT && !ItemEditPatterns.THANH_LA_SANG_SUA.matcher(command).matches()
                    && (ItemEditPatterns.AN_SANG_TRUA_TOI.matcher(command).matches()
                    || ItemEditPatterns.TONG_CHI_THU_TIET.matcher(command).matches()))
                return Optional.empty();
            if (current.step() == ItemEditStep.EDIT && ItemEditPatterns.OK_CO_DONG_XAC.matcher(command).matches())
                return ItemEditText.say(ItemEditMessages.CHUA_SUA_GI_HAY_GUI);
            if (ItemEditPatterns.SUA_DOI_XOA_CHINH.matcher(command).matches()) {
                shownItemMemoryService.clear(account);
                return ItemEditText.say(ItemEditMessages.CHUA_THAY_DOI_GI_HAY_2);
            }
            if (ItemEditPatterns.SUA_DOI_CHINH_XOA_2.matcher(command).matches()
                    && !ItemEditPatterns.POSITION.matcher(command).matches())
                return ItemEditText.say(ItemEditMessages.CHUA_RO_VI_TRI_HAY);
            var ordinal = ItemEditPatterns.POSITION.matcher(command);
            if (!current.reminder() && ordinal.matches() && (ordinal.group(1) != null || current.step() != ItemEditStep.VIEW)) {
                int n = ItemEditText.position(ordinal.group(2), current.ids().size());
                if (n < 1 || n > current.ids().size()) return ItemEditText.say(ItemEditMessages.KHONG_CO_VI_TRI_NAY);
                String id = current.ids().get(n - 1).toString();
                boolean remove = ordinal.group(1) == null ? current.step() == ItemEditStep.CHOOSE_DELETE : ordinal.group(1).equals(ConversationWords.XOA);
                if (remove && ordinal.group(3) == null) return itemDeletionService.askDelete(user, account, current, id, false);
                if (remove || current.step() == ItemEditStep.CHOOSE_DELETE) {
                    shownItemMemoryService.clear(account);
                    return ItemEditText.say(ItemEditMessages.DA_DUNG_YEU_CAU_XOA);
                }
                String normalized = text.strip().replaceAll("\\s+", " ");
                text = ItemEditMessages.SUA.formatted(id, (ordinal.group(3) == null ? "" : ItemEditMessages.THANH.formatted(normalized.substring(ordinal.start(3)))));
            }
            if (ItemEditPatterns.CAI_MUC_LICH_GHI.matcher(command).matches()) {
                if (command.contains(ConversationWords.LICH) && !current.reminder() || command.contains(ConversationWords.GHI_CHU) && current.reminder())
                    return ItemEditText.say(ItemEditMessages.MUC_VUA_XEM_KHAC_LOAI);
                return itemDeletionService.askDelete(user, account, current, null, false);
            }
            var shift = ItemEditPatterns.SHIFT.matcher(command);
            if (current.reminder() && shift.matches()) {
                int hour = switch (shift.group(1)) { case ConversationWords.SANG -> 8; case ConversationWords.CHIEU -> 14; default -> 20; };
                text = ItemEditMessages.DOI_SANG_THU.formatted(shift.group(2), hour);
            }
            if (ItemEditPatterns.SUA_DOI_CHINH_LAI.matcher(command).matches()
                    && current.reminder() == command.contains(ConversationWords.GHI_CHU) && !command.contains("#"))
                return ItemEditText.say(ItemEditMessages.KHAC_LOAI_MUC_VUA_XEM);
            f = ChatLanguage.fold(text);
        }
        if (current != null && current.step() == ItemEditStep.EDIT && ItemEditPatterns.XOA_KHOAN_SUA_GIAO.matcher(command).matches())
            return Optional.empty();
        var title=ExpenseCommandParser.titleEdit(text);
        if(title.isPresent()) {
            var request=title.get();
            long id=request.id();
            boolean explicitNote=request.type().equals(ConversationWords.GHI_CHU) || request.type().equals(ConversationWords.ANH);
            if(!explicitNote && !request.type().isEmpty()) return Optional.empty();
            boolean focused=current!=null && !current.reminder() && current.ids().contains(id);
            if(!focused || explicitNote) {
                var item=notes.find(user.getId(),id);
                if(item.isEmpty()) return explicitNote?ItemEditText.say(ItemEditMessages.KHONG_TIM_THAY_GHI_CHU.formatted(id)):Optional.empty();
                if(!explicitNote && focus.hasEntry(user.getId(),id))
                    return ItemEditText.say(ItemEditMessages.BAN_CO_CA_GHI_CHU.formatted(id, id, id));
                if(request.type().equals(ConversationWords.ANH) && !item.get().isPhoto()) return ItemEditText.say(ItemEditMessages.MUC_NAY_KHONG_PHAI_ANH);
                var version=focused && current.versions()!=null?current.versions().get(id):
                        notes.deletionTarget(user.getId(),id).map(NoteDeletionTarget::updatedAt).orElse(null);
                if(version==null || !notes.updateUnchanged(user.getId(),id,request.title(),version))
                    return ItemEditText.say(ItemEditMessages.GHI_CHU_DA_THAY_DOI);
                shownItemMemoryService.notes(account,List.of(id));
                return Optional.of(ItemActions.note(ItemEditMessages.DA_SUA.formatted((item.get().isPhoto()?ItemEditMessages.CHU_THICH_ANH:ItemEditMessages.GHI_CHU), id),id));
            }
        }
        if(f.startsWith(ConversationWords.SUA_DONG_) || current==null && f.equals(ConversationWords.DOI_TONG)) return Optional.empty();
        if(current==null && ItemEditPatterns.TR_NGHIN_TRIEU.matcher(f).matches() && ItemEditPatterns.SUA_DOI_LAI_THANH.matcher(f).matches()) return Optional.empty();
        if(current!=null && current.reminder() && ItemEditPatterns.RIENG_MAI_HOM_NAY.matcher(command).matches()) {
            var parsed=parser.parse(command.substring(6)+" nhac",time.nowIn(user.zone()));
            if(!parsed.ok() || parsed.timeDefaulted()) return ItemEditText.say(ItemEditMessages.HAY_GHI_GIO_CU_THE);
            return ItemEditText.say(reminders.changeOccurrence(user,current.ids().getFirst(),parsed.eventAt())
                    ?ItemEditMessages.DA_DOI_RIENG_LAN_NHAC:ItemEditMessages.CHI_DOI_DUOC_LAN_LAP);
        }
        if (command.equals(ConversationWords.XAC_NHAN_XOA)) {
            return itemDeletionService.confirmDelete(user, account, current);
        }
        if (current != null && (current.step() == ItemEditStep.CHOOSE_DELETE || current.step() == ItemEditStep.CONFIRM_DELETE)) {
            if (ItemEditPatterns.HUY_XOA_KHONG_KO.matcher(command).matches()) {
                shownItemMemoryService.clear(account);
                return ItemEditText.say(ItemEditMessages.DA_HUY_YEU_CAU_XOA);
            }
            if (current.step() == ItemEditStep.CHOOSE_DELETE && ItemEditPatterns.HANDLE_PATTERN_2.matcher(command).matches()) {
                return itemDeletionService.askDelete(user, account, current, command.replace("#", ""), false);
            }
            if (ItemEditPatterns.OK_CO_DONG_XAC_2.matcher(command).matches()) {
                return ItemEditText.say(current.step() == ItemEditStep.CHOOSE_DELETE ? ItemEditMessages.BAN_CHON_MOT_MA_TRONG
                        : ItemEditMessages.CHUA_XOA_NHAN_DUNG_XAC);
            }
        }
        var deletion = ItemEditPatterns.DELETE.matcher(command);
        if (deletion.matches()) {
            if (current == null) return ItemEditText.say(ItemEditMessages.MINH_CHUA_BIET_BAN_MUON);
            if (current.reminder() && ItemEditPatterns.GHI_CHU_ANH_THONG.matcher(command).matches()
                    || !current.reminder() && ItemEditPatterns.LICH_LOI_NHAC.matcher(command).matches()) {
                shownItemMemoryService.clear(account);
                return ItemEditText.say(ItemEditMessages.MUC_VUA_XEM_KHAC_LOAI);
            }
            return itemDeletionService.askDelete(user, account, current, deletion.group(1), command.contains(ConversationWords.SAU_ANH));
        }
        if (current != null && (current.step() == ItemEditStep.CHOOSE_DELETE || current.step() == ItemEditStep.CONFIRM_DELETE)) {
            shownItemMemoryService.clear(account);
            return Optional.empty();
        }
        boolean waiting = current != null && current.step() == ItemEditStep.EDIT;
        if (waiting && ItemEditPatterns.HUY_SUA_BO_QUA.matcher(f).matches()) {
            shownItemMemoryService.clear(account);
            return ItemEditText.say(ItemEditMessages.DA_HUY_SUA_NOI_DUNG);
        }
        // Mã không thuộc ghi chú vừa xem mà kèm số tiền → để sổ thu chi xử lý.
        var money = ExpenseCommandParser.fixCommand(text);
        if (money.isPresent() && (current == null || current.reminder() || !current.ids().contains(money.get().id()))) {
            return Optional.empty();
        }
        var match = ItemEditPatterns.EDIT.matcher(f);
        boolean edit = match.find() && !ItemEditPatterns.SUA_DOI_CHINH.matcher(TextNormalizer.lower(text)).matches();
        // “Sửa xe mai 8h” và “đổi mật khẩu ...” có thể là việc mới.
        if (edit && match.end() < text.length()
                && ItemEditPatterns.SUA_DOI_CHINH_CAP.matcher(f.substring(0, match.end()).strip()).matches()
                && !(current != null && current.reminder() && ItemEditPatterns.CLOCK.matcher(f.substring(match.end())).matches())) {
            edit = false;
        }
        boolean select = waiting && ItemEditPatterns.HANDLE_PATTERN_3.matcher(f).matches();
        if (!edit && !waiting) return Optional.empty();
        if (current == null) {
            if (!ItemEditPatterns.SUA_CHINH_DOI_CAP.matcher(f).matches()) return Optional.empty();
            return ItemEditText.say(ItemEditMessages.MINH_CHUA_BIET_BAN_MUON_2);
        }
        if (!edit && !select && !ItemEditPatterns.VALUE.matcher(f).find()) {
            ChatIntent next = ChatIntent.detect(text);
            if (ChatInputParser.notePrefix(text).isPresent() || next == ChatIntent.ASK
                    || next == ChatIntent.SCHEDULE || next == ChatIntent.NOTES || next == ChatIntent.IGNORE
                    || next == ChatIntent.REMIND || text.endsWith("?")) return Optional.empty();
            if (!current.reminder() && next == ChatIntent.TRY_TIME
                    && ItemEditPatterns.NGMAI_MAI_HOM_NAY.matcher(f).matches()
                    && parser.parse(ChatLanguage.reminder(text), time.nowIn(user.zone())).ok()) return Optional.empty();
        }
        String value = select ? "" : edit ? text.substring(match.end()).strip() : text;
        if (!edit && !select) {
            var prefix = ItemEditPatterns.VALUE.matcher(f);
            if (prefix.find()) value = text.substring(prefix.end()).strip();
        }
        String number = select ? f.substring(1) : edit ? match.group(1) : null;
        if (number != null && (current.reminder() || !current.ids().contains(Long.valueOf(number)))) {
            return ItemEditText.say(ItemEditMessages.MA_NAY_KHONG_NAM_TRONG);
        }
        if (current.ids().size() > 1 && number == null) {
            waitFor(account, current, current.ids());
            return ItemEditText.say(ItemEditMessages.BAN_MUON_SUA_GHI_CHU.formatted(current.ids().stream()
                    .map(id -> "#" + id).collect(Collectors.joining(", "))));
        }
        long id = number == null ? current.ids().getFirst() : Long.parseLong(number);
        if (value.isEmpty()) {
            waitFor(account, current, List.of(id));
            return ItemEditText.say(ItemEditMessages.NHAN_HUY_DE_GIU_NGUYEN.formatted((current.reminder() ? ItemEditMessages.BAN_MUON_DOI_LICH_VUA
                    : ItemEditMessages.BAN_MUON_SUA_GHI_CHU_2.formatted(id))));
        }
        Instant shown=current.versions()==null?null:current.versions().get(id);
        if(shown==null) return ItemEditText.say(ItemEditMessages.MUC_NAY_DA_THAY_DOI);
        if (current.reminder()) return changeTime(user, account, id, value,shown);
        var item = notes.find(user.getId(), id);
        if (item.isEmpty()) {
            shownItemMemoryService.clear(account);
            return ItemEditText.say(ItemEditMessages.GHI_CHU_NAY_KHONG_CON);
        }
        String replacement = item.get().isPhoto() ? value : ItemEditText.replaceValue(item.get().content(), value);
        if (replacement.length() > NoteSearchRanker.MAX_TEXT) return ItemEditText.say(ItemEditMessages.NOI_DUNG_QUA_DAI_BAN);
        if (!notes.updateUnchanged(user.getId(), id, replacement,shown)) {
            shownItemMemoryService.clear(account);
            return ItemEditText.say(ItemEditMessages.GHI_CHU_DA_THAY_DOI_2);
        }
        shownItemMemoryService.notes(account, List.of(id));
        return Optional.of(ItemActions.note(ItemEditMessages.DA_SUA_2.formatted((item.get().isPhoto() ? ItemEditMessages.CHU_THICH_ANH : ItemEditMessages.GHI_CHU), id), id));
    }

    @Override
    public OutgoingMessage selectItem(AppUser user, Long account, boolean isReminder, long id, boolean delete) {
        shownItemMemoryService.clear(account);
        String prompt;
        if (isReminder) {
            var r = reminders.upcoming(user.getId()).stream().filter(x -> x.getId() == id).findFirst();
            if (r.isEmpty()) return OutgoingMessage.of(ItemEditMessages.LICH_NAY_KHONG_CON_CHO);
            prompt = ItemEditMessages.BAN_MUON_SUA_LICH_THE.formatted(id);
        } else {
            var n = notes.deletionTarget(user.getId(), id);
            if (n.isEmpty()) return OutgoingMessage.of(ItemEditMessages.GHI_CHU_NAY_KHONG_CON_2);
            prompt = n.get().photo() ? ItemEditMessages.GUI_CHU_THICH_MOI_CHO.formatted(id)
                    : ItemEditMessages.BAN_MUON_SUA_GHI_CHU_2.formatted(id);
        }
        ShownItems selected = new ShownItems(isReminder, List.of(id), ItemEditStep.VIEW, time.now(), null);
        if (delete) return itemDeletionService.askDelete(user, account, selected, null, false).orElseThrow();
        waitFor(account, selected, selected.ids());
        return OutgoingMessage.of(ItemEditMessages.NHAN_HUY_DE_GIU_NGUYEN_2.formatted(prompt));
    }

    private void waitFor(Long account, ShownItems current, List<Long> ids) {
        shownItemMemoryService.remember(account, new ShownItems(current.reminder(), ids, ItemEditStep.EDIT, time.now().plusSeconds(TalkTimeouts.CONFIRMATION_SECONDS), null,current.versions()));
    }

    private Optional<OutgoingMessage> changeTime(AppUser user, Long account, long id, String value,Instant shown) {
        var target = reminders.upcoming(user.getId()).stream().filter(r -> r.getId() == id).findFirst();
        if (target.isEmpty()) {
            shownItemMemoryService.clear(account);
            return ItemEditText.say(ItemEditMessages.LICH_NAY_KHONG_CON_CHO_2);
        }
        var now = time.nowIn(user.zone());
        var old = LocalDateTime.ofInstant(target.get().getEventAt(), user.zone());
        // “Dịch sang thứ 2” có dấu thì “sang” không phải buổi sáng
        String input = ChatLanguage.reminder(FollowUpText.plain(value) ? value : ItemEditPatterns.MOVE_TO.matcher(value).replaceAll(" "));
        ParseResult parsed = parser.parse(input, now);
        if (parsed.error() == ParseResult.Error.PAST) return Optional.of(ReplyBuilder.past());
        if (parsed.error() == ParseResult.Error.INVALID) return Optional.of(ReplyBuilder.invalidTime());
        if (!parsed.ok()) {
            if (value.length() > ReminderConstants.MAX_CONTENT || !old.isAfter(now)) return ItemEditText.say(ItemEditMessages.BAN_GUI_LAI_NOI_DUNG);
            parsed = new ParseResult(old, null, null, value, false, null);
        }
        LocalDateTime event = parsed.eventAt();
        // “Đổi lại thành ấy 16h đi”: chữ thừa không phải tên việc mới, và chỉ nêu giờ thì giữ nguyên ngày
        boolean nameless = parsed.content() != null && TalkWords.namesNoTask(parsed.content());
        var said = nameless ? FollowUpText.timed(input) : null;
        if (ItemEditPatterns.CLOCK.matcher(ChatLanguage.fold(input)).matches() || said != null && said.clock() && !said.date()) event = old.with(event.toLocalTime());
        else if (parsed.timeDefaulted()) event = event.with(old.toLocalTime());
        if (!event.isAfter(now) && !target.get().isRecurring()) return Optional.of(ReplyBuilder.past());
        var update = new ParseResult(event, parsed.recurrence(), parsed.remindBefore(), nameless ? target.get().getContent() : parsed.content(), false, null);
        var changed = reminders.editUnchanged(user, id, update,shown);
        if (changed.isEmpty()) return ItemEditText.say(ItemEditMessages.LICH_DA_THAY_DOI_HOAC);
        shownItemMemoryService.reminder(account, id);
        var r = changed.get();
        return Optional.of(ItemActions.reminder(ItemEditMessages.DA_SUA_LICH.formatted(r.getContent(), VnFormat.when(LocalDateTime.ofInstant(r.getEventAt(), user.zone()), now.toLocalDate()), plans.conflict(user,LocalDateTime.ofInstant(r.getEventAt(), user.zone()),id)), id));
    }
}
