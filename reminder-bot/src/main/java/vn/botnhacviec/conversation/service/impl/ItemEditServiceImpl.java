package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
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
import vn.botnhacviec.expense.dto.TitleEdit;
import vn.botnhacviec.expense.utils.ExpenseCommandParser;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TalkWords;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.messaging.utils.ReplyBuilder;
import vn.botnhacviec.note.dto.NoteDeletionTarget;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.note.utils.NoteSearchRanker;
import vn.botnhacviec.reminder.constants.ReminderConstants;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;

import java.util.regex.Matcher;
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
        return Decision.firstOf(new EditTurn(user, account, raw), Optional.empty(),
                this::readCommand, this::cancelled, this::aboutShownItem, this::renameByNumber, this::oneOccurrence, this::confirmingDelete,
                this::askDelete, this::editRequested, this::anotherIntent, this::chooseItem, this::saveEdit);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class EditTurn {
        private final AppUser user;
        private final Long account;
        private final String raw;
        private ShownItems current;
        private String text;
        private String f;
        private String command;
        private Matcher match;
        private boolean edit;
        private boolean select;
        private String value;
        private long id;

        private EditTurn(AppUser user, Long account, String raw) {
            this.user = user;
            this.account = account;
            this.raw = raw;
        }
    }

    /** Bỏ mục đã hết hạn, đọc câu; câu không nói tới mục nào thì thôi. */
    private Decision<Optional<OutgoingMessage>> readCommand(EditTurn turn) {
        turn.current = focus.get(turn.account, FocusSlot.SHOWN_ITEMS,ShownItems.class);
        if (turn.current != null && !time.now().isBefore(turn.current.until())) {
            focus.consume(turn.account,0,turn.current);
            turn.current = null;
        }
        turn.text = TextNormalizer.nfc(turn.raw);
        turn.f = ChatLanguage.fold(turn.text);
        turn.command = ItemEditPatterns.HANDLE_PATTERN.matcher(turn.f.replaceAll("\\s+", " ")).replaceFirst("").strip();
        if (turn.current == null && ItemEditPatterns.SUA_DOI_LAI_CAI.matcher(turn.command).matches())
            return Decision.of(Optional.empty());
        return Decision.next();
    }

    /** "hủy" khi đang sửa hoặc đang chờ xóa. */
    private Decision<Optional<OutgoingMessage>> cancelled(EditTurn turn) {
        if (turn.current != null && turn.current.step() != ItemEditStep.VIEW &&
                (ItemEditPatterns.CANCEL.matcher(turn.command).matches() || ItemEditPatterns.CAI_MUC_VUA_ROI.matcher(turn.command).matches())) {
            shownItemMemoryService.clear(turn.account);
            return Decision.of(ItemEditText.say(turn.current.step() == ItemEditStep.EDIT ? ItemEditMessages.DA_HUY_SUA_NOI_DUNG
                    : ItemEditMessages.DA_HUY_YEU_CAU_XOA));
        }
        if (turn.current != null && (ItemEditPatterns.SUA_DOI_CHINH_XOA.matcher(turn.command).matches()
                || turn.current.step() == ItemEditStep.EDIT && ItemEditPatterns.NEU_GIA_SU_HAY.matcher(turn.command).matches())) {
            shownItemMemoryService.clear(turn.account);
            return Decision.of(ItemEditText.say(ItemEditMessages.CHUA_THAY_DOI_GI_HAY));
        }
        return Decision.next();
    }

    /** Câu nói về mục vừa xem: "sửa cái đầu", "dời sang chiều thứ 6". */
    private Decision<Optional<OutgoingMessage>> aboutShownItem(EditTurn turn) {
        if (turn.current != null && turn.current.step() != ItemEditStep.CONFIRM_DELETE && !turn.text.contains("\n")) {
            if (turn.current.step() == ItemEditStep.EDIT && !ItemEditPatterns.THANH_LA_SANG_SUA.matcher(turn.command).matches()
                    && (ItemEditPatterns.AN_SANG_TRUA_TOI.matcher(turn.command).matches()
                    || ItemEditPatterns.TONG_CHI_THU_TIET.matcher(turn.command).matches()))
                return Decision.of(Optional.empty());
            if (turn.current.step() == ItemEditStep.EDIT && ItemEditPatterns.OK_CO_DONG_XAC.matcher(turn.command).matches())
                return Decision.of(ItemEditText.say(ItemEditMessages.CHUA_SUA_GI_HAY_GUI));
            if (ItemEditPatterns.SUA_DOI_XOA_CHINH.matcher(turn.command).matches()) {
                shownItemMemoryService.clear(turn.account);
                return Decision.of(ItemEditText.say(ItemEditMessages.CHUA_THAY_DOI_GI_HAY_2));
            }
            if (ItemEditPatterns.SUA_DOI_CHINH_XOA_2.matcher(turn.command).matches()
                    && !ItemEditPatterns.POSITION.matcher(turn.command).matches())
                return Decision.of(ItemEditText.say(ItemEditMessages.CHUA_RO_VI_TRI_HAY));
            var ordinal = ItemEditPatterns.POSITION.matcher(turn.command);
            if (!turn.current.reminder() && ordinal.matches() && (ordinal.group(1) != null || turn.current.step() != ItemEditStep.VIEW)) {
                var byPositionDone = byPosition(turn, ordinal);
                if (byPositionDone.decided()) return byPositionDone;
            }
            if (ItemEditPatterns.CAI_MUC_LICH_GHI.matcher(turn.command).matches()) {
                if (turn.command.contains(ConversationWords.LICH) && !turn.current.reminder() || turn.command.contains(ConversationWords.GHI_CHU) && turn.current.reminder())
                    return Decision.of(ItemEditText.say(ItemEditMessages.MUC_VUA_XEM_KHAC_LOAI));
                return Decision.of(itemDeletionService.askDelete(turn.user, turn.account, turn.current, null, false));
            }
            var shift = ItemEditPatterns.SHIFT.matcher(turn.command);
            if (turn.current.reminder() && shift.matches()) {
                int hour = switch (shift.group(1)) { case ConversationWords.SANG -> 8; case ConversationWords.CHIEU -> 14; default -> 20; };
                turn.text = ItemEditMessages.DOI_SANG_THU.formatted(shift.group(2), hour);
            }
            if (ItemEditPatterns.SUA_DOI_CHINH_LAI.matcher(turn.command).matches()
                    && turn.current.reminder() == turn.command.contains(ConversationWords.GHI_CHU) && !turn.command.contains("#"))
                return Decision.of(ItemEditText.say(ItemEditMessages.KHAC_LOAI_MUC_VUA_XEM));
            turn.f = ChatLanguage.fold(turn.text);
        }
        return Decision.next();
    }

    /** "sửa cái thứ hai", "xóa cái cuối". */
    private Decision<Optional<OutgoingMessage>> byPosition(EditTurn turn, Matcher ordinal) {
        int n = ItemEditText.position(ordinal.group(2), turn.current.ids().size());
        if (n < 1 || n > turn.current.ids().size()) return Decision.of(ItemEditText.say(ItemEditMessages.KHONG_CO_VI_TRI_NAY));
        String id = turn.current.ids().get(n - 1).toString();
        boolean remove = ordinal.group(1) == null ? turn.current.step() == ItemEditStep.CHOOSE_DELETE : ordinal.group(1).equals(ConversationWords.XOA);
        if (remove && ordinal.group(3) == null) return Decision.of(itemDeletionService.askDelete(turn.user, turn.account, turn.current, id, false));
        if (remove || turn.current.step() == ItemEditStep.CHOOSE_DELETE) {
            shownItemMemoryService.clear(turn.account);
            return Decision.of(ItemEditText.say(ItemEditMessages.DA_DUNG_YEU_CAU_XOA));
        }
        String normalized = turn.text.strip().replaceAll("\\s+", " ");
        turn.text = ItemEditMessages.SUA.formatted(id, (ordinal.group(3) == null ? "" : ItemEditMessages.THANH.formatted(normalized.substring(ordinal.start(3)))));
        return Decision.next();
    }

    /** "sửa tên ghi chú 12 thành …". */
    private Decision<Optional<OutgoingMessage>> renameByNumber(EditTurn turn) {
        if (turn.current != null && turn.current.step() == ItemEditStep.EDIT && ItemEditPatterns.XOA_KHOAN_SUA_GIAO.matcher(turn.command).matches())
            return Decision.of(Optional.empty());
        var title=ExpenseCommandParser.titleEdit(turn.text);
        if(title.isPresent()) {
            var request=title.get();
            long id=request.id();
            boolean explicitNote=request.type().equals(ConversationWords.GHI_CHU) || request.type().equals(ConversationWords.ANH);
            if(!explicitNote && !request.type().isEmpty()) return Decision.of(Optional.empty());
            boolean focused=turn.current!=null && !turn.current.reminder() && turn.current.ids().contains(id);
            if(!focused || explicitNote) {
                return renameNote(turn, request, id, explicitNote, focused);
            }
        }
        return Decision.next();
    }

    /** Đổi tên ghi chú theo mã, chỉ khi ghi chú chưa đổi từ lúc hiện ra. */
    private Decision<Optional<OutgoingMessage>> renameNote(EditTurn turn, TitleEdit request, long id, boolean explicitNote, boolean focused) {
        var item=notes.find(turn.user.getId(),id);
        if(item.isEmpty()) return Decision.of(explicitNote?ItemEditText.say(ItemEditMessages.KHONG_TIM_THAY_GHI_CHU.formatted(id)):Optional.empty());
        if(!explicitNote && focus.hasEntry(turn.user.getId(),id))
            return Decision.of(ItemEditText.say(ItemEditMessages.BAN_CO_CA_GHI_CHU.formatted(id, id, id)));
        if(request.type().equals(ConversationWords.ANH) && !item.get().isPhoto()) return Decision.of(ItemEditText.say(ItemEditMessages.MUC_NAY_KHONG_PHAI_ANH));
        var version=focused && turn.current.versions()!=null?turn.current.versions().get(id):
                notes.deletionTarget(turn.user.getId(),id).map(NoteDeletionTarget::updatedAt).orElse(null);
        if(version==null || !notes.updateUnchanged(turn.user.getId(),id,request.title(),version))
            return Decision.of(ItemEditText.say(ItemEditMessages.GHI_CHU_DA_THAY_DOI));
        shownItemMemoryService.notes(turn.account,List.of(id));
        return Decision.of(Optional.of(ItemActions.note(ItemEditMessages.DA_SUA.formatted((item.get().isPhoto()?ItemEditMessages.CHU_THICH_ANH:ItemEditMessages.GHI_CHU), id),id)));
    }

    /** Câu của sổ thu chi thì nhường; "riêng mai 9h" thì chỉ dời một lần nhắc. */
    private Decision<Optional<OutgoingMessage>> oneOccurrence(EditTurn turn) {
        if(turn.f.startsWith(ConversationWords.SUA_DONG_) || turn.current==null && turn.f.equals(ConversationWords.DOI_TONG)) return Decision.of(Optional.empty());
        if(turn.current==null && ItemEditPatterns.TR_NGHIN_TRIEU.matcher(turn.f).matches() && ItemEditPatterns.SUA_DOI_LAI_THANH.matcher(turn.f).matches()) return Decision.of(Optional.empty());
        if(turn.current!=null && turn.current.reminder() && ItemEditPatterns.RIENG_MAI_HOM_NAY.matcher(turn.command).matches()) {
            var parsed=parser.parse(turn.command.substring(6)+" nhac",time.nowIn(turn.user.zone()));
            if(!parsed.ok() || parsed.timeDefaulted()) return Decision.of(ItemEditText.say(ItemEditMessages.HAY_GHI_GIO_CU_THE));
            return Decision.of(ItemEditText.say(reminders.changeOccurrence(turn.user,turn.current.ids().getFirst(),parsed.eventAt())
                    ?ItemEditMessages.DA_DOI_RIENG_LAN_NHAC:ItemEditMessages.CHI_DOI_DUOC_LAN_LAP));
        }
        return Decision.next();
    }

    /** Đang chọn mục để xóa hoặc chờ xác nhận xóa. */
    private Decision<Optional<OutgoingMessage>> confirmingDelete(EditTurn turn) {
        if (turn.command.equals(ConversationWords.XAC_NHAN_XOA)) {
            return Decision.of(itemDeletionService.confirmDelete(turn.user, turn.account, turn.current));
        }
        if (turn.current != null && (turn.current.step() == ItemEditStep.CHOOSE_DELETE || turn.current.step() == ItemEditStep.CONFIRM_DELETE)) {
            if (ItemEditPatterns.HUY_XOA_KHONG_KO.matcher(turn.command).matches()) {
                shownItemMemoryService.clear(turn.account);
                return Decision.of(ItemEditText.say(ItemEditMessages.DA_HUY_YEU_CAU_XOA));
            }
            if (turn.current.step() == ItemEditStep.CHOOSE_DELETE && ItemEditPatterns.HANDLE_PATTERN_2.matcher(turn.command).matches()) {
                return Decision.of(itemDeletionService.askDelete(turn.user, turn.account, turn.current, turn.command.replace("#", ""), false));
            }
            if (ItemEditPatterns.OK_CO_DONG_XAC_2.matcher(turn.command).matches()) {
                return Decision.of(ItemEditText.say(turn.current.step() == ItemEditStep.CHOOSE_DELETE ? ItemEditMessages.BAN_CHON_MOT_MA_TRONG
                        : ItemEditMessages.CHUA_XOA_NHAN_DUNG_XAC));
            }
        }
        return Decision.next();
    }

    /** "xóa cái này", "xóa ghi chú 5". */
    private Decision<Optional<OutgoingMessage>> askDelete(EditTurn turn) {
        var deletion = ItemEditPatterns.DELETE.matcher(turn.command);
        if (deletion.matches()) {
            if (turn.current == null) return Decision.of(ItemEditText.say(ItemEditMessages.MINH_CHUA_BIET_BAN_MUON));
            if (turn.current.reminder() && ItemEditPatterns.GHI_CHU_ANH_THONG.matcher(turn.command).matches()
                    || !turn.current.reminder() && ItemEditPatterns.LICH_LOI_NHAC.matcher(turn.command).matches()) {
                shownItemMemoryService.clear(turn.account);
                return Decision.of(ItemEditText.say(ItemEditMessages.MUC_VUA_XEM_KHAC_LOAI));
            }
            return Decision.of(itemDeletionService.askDelete(turn.user, turn.account, turn.current, deletion.group(1), turn.command.contains(ConversationWords.SAU_ANH)));
        }
        if (turn.current != null && (turn.current.step() == ItemEditStep.CHOOSE_DELETE || turn.current.step() == ItemEditStep.CONFIRM_DELETE)) {
            shownItemMemoryService.clear(turn.account);
            return Decision.of(Optional.empty());
        }
        return Decision.next();
    }

    /** Câu này có phải lời sửa mục vừa xem không. */
    private Decision<Optional<OutgoingMessage>> editRequested(EditTurn turn) {
        boolean waiting = turn.current != null && turn.current.step() == ItemEditStep.EDIT;
        if (waiting && ItemEditPatterns.HUY_SUA_BO_QUA.matcher(turn.f).matches()) {
            shownItemMemoryService.clear(turn.account);
            return Decision.of(ItemEditText.say(ItemEditMessages.DA_HUY_SUA_NOI_DUNG));
        }
        // Mã không thuộc ghi chú vừa xem mà kèm số tiền → để sổ thu chi xử lý.
        var money = ExpenseCommandParser.fixCommand(turn.text);
        if (money.isPresent() && (turn.current == null || turn.current.reminder() || !turn.current.ids().contains(money.get().id()))) {
            return Decision.of(Optional.empty());
        }
        turn.match = ItemEditPatterns.EDIT.matcher(turn.f);
        turn.edit = turn.match.find() && !ItemEditPatterns.SUA_DOI_CHINH.matcher(TextNormalizer.lower(turn.text)).matches();
        // “Sửa xe mai 8h” và “đổi mật khẩu ...” có thể là việc mới.
        if (turn.edit && turn.match.end() < turn.text.length()
                && ItemEditPatterns.SUA_DOI_CHINH_CAP.matcher(turn.f.substring(0, turn.match.end()).strip()).matches()
                && !(turn.current != null && turn.current.reminder() && ItemEditPatterns.CLOCK.matcher(turn.f.substring(turn.match.end())).matches())) {
            turn.edit = false;
        }
        turn.select = waiting && ItemEditPatterns.HANDLE_PATTERN_3.matcher(turn.f).matches();
        if (!turn.edit && !waiting) return Decision.of(Optional.empty());
        if (turn.current == null) {
            if (!ItemEditPatterns.SUA_CHINH_DOI_CAP.matcher(turn.f).matches()) return Decision.of(Optional.empty());
            return Decision.of(ItemEditText.say(ItemEditMessages.MINH_CHUA_BIET_BAN_MUON_2));
        }
        return Decision.next();
    }

    /** Đang chờ nội dung mới nhưng người dùng lại nói việc khác. */
    private Decision<Optional<OutgoingMessage>> anotherIntent(EditTurn turn) {
        if (!turn.edit && !turn.select && !ItemEditPatterns.VALUE.matcher(turn.f).find()) {
            ChatIntent next = ChatIntent.detect(turn.text);
            if (ChatInputParser.notePrefix(turn.text).isPresent() || next == ChatIntent.ASK
                    || next == ChatIntent.SCHEDULE || next == ChatIntent.NOTES || next == ChatIntent.IGNORE
                    || next == ChatIntent.REMIND || turn.text.endsWith("?")) return Decision.of(Optional.empty());
            if (!turn.current.reminder() && next == ChatIntent.TRY_TIME
                    && ItemEditPatterns.NGMAI_MAI_HOM_NAY.matcher(turn.f).matches()
                    && parser.parse(ChatLanguage.reminder(turn.text), time.nowIn(turn.user.zone())).ok()) return Decision.of(Optional.empty());
        }
        return Decision.next();
    }

    /** Tách nội dung mới và chọn mục cần sửa. */
    private Decision<Optional<OutgoingMessage>> chooseItem(EditTurn turn) {
        turn.value = turn.select ? "" : turn.edit ? turn.text.substring(turn.match.end()).strip() : turn.text;
        if (!turn.edit && !turn.select) {
            var prefix = ItemEditPatterns.VALUE.matcher(turn.f);
            if (prefix.find()) turn.value = turn.text.substring(prefix.end()).strip();
        }
        String number = turn.select ? turn.f.substring(1) : turn.edit ? turn.match.group(1) : null;
        if (number != null && (turn.current.reminder() || !turn.current.ids().contains(Long.valueOf(number)))) {
            return Decision.of(ItemEditText.say(ItemEditMessages.MA_NAY_KHONG_NAM_TRONG));
        }
        if (turn.current.ids().size() > 1 && number == null) {
            waitFor(turn.account, turn.current, turn.current.ids());
            return Decision.of(ItemEditText.say(ItemEditMessages.BAN_MUON_SUA_GHI_CHU.formatted(turn.current.ids().stream()
                    .map(id -> "#" + id).collect(Collectors.joining(", ")))));
        }
        turn.id = number == null ? turn.current.ids().getFirst() : Long.parseLong(number);
        if (turn.value.isEmpty()) {
            waitFor(turn.account, turn.current, List.of(turn.id));
            return Decision.of(ItemEditText.say(ItemEditMessages.NHAN_HUY_DE_GIU_NGUYEN.formatted((turn.current.reminder() ? ItemEditMessages.BAN_MUON_DOI_LICH_VUA
                    : ItemEditMessages.BAN_MUON_SUA_GHI_CHU_2.formatted(turn.id)))));
        }
        return Decision.next();
    }

    /** Lưu nội dung mới nếu mục chưa bị ai đổi. */
    private Decision<Optional<OutgoingMessage>> saveEdit(EditTurn turn) {
        Instant shown=turn.current.versions()==null?null:turn.current.versions().get(turn.id);
        if(shown==null) return Decision.of(ItemEditText.say(ItemEditMessages.MUC_NAY_DA_THAY_DOI));
        if (turn.current.reminder()) return Decision.of(changeTime(turn.user, turn.account, turn.id, turn.value,shown));
        var item = notes.find(turn.user.getId(), turn.id);
        if (item.isEmpty()) {
            shownItemMemoryService.clear(turn.account);
            return Decision.of(ItemEditText.say(ItemEditMessages.GHI_CHU_NAY_KHONG_CON));
        }
        String replacement = item.get().isPhoto() ? turn.value : ItemEditText.replaceValue(item.get().content(), turn.value);
        if (replacement.length() > NoteSearchRanker.MAX_TEXT) return Decision.of(ItemEditText.say(ItemEditMessages.NOI_DUNG_QUA_DAI_BAN));
        if (!notes.updateUnchanged(turn.user.getId(), turn.id, replacement,shown)) {
            shownItemMemoryService.clear(turn.account);
            return Decision.of(ItemEditText.say(ItemEditMessages.GHI_CHU_DA_THAY_DOI_2));
        }
        shownItemMemoryService.notes(turn.account, List.of(turn.id));
        return Decision.of(Optional.of(ItemActions.note(ItemEditMessages.DA_SUA_2.formatted((item.get().isPhoto() ? ItemEditMessages.CHU_THICH_ANH : ItemEditMessages.GHI_CHU), turn.id), turn.id)));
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
