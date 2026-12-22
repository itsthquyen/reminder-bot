package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.ItemActions;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.FocusSlot;
import vn.botnhacviec.conversation.dto.ItemEditStep;
import vn.botnhacviec.conversation.dto.ShownItems;
import vn.botnhacviec.conversation.service.ConversationFocusService;
import vn.botnhacviec.conversation.service.ItemDeletionService;
import vn.botnhacviec.conversation.service.ItemEditService;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.conversation.utils.ChatIntent;
import vn.botnhacviec.conversation.utils.ItemEditText;
import vn.botnhacviec.conversation.utils.ReplyBuilder;
import vn.botnhacviec.expense.utils.ExpenseCommandParser;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.note.utils.NoteSearchRanker;
import vn.botnhacviec.reminder.constants.ReminderConstants;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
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

    private static final Pattern EDIT = Pattern.compile(
            "^(?:sua(?: lai)?|chinh(?: sua)?(?: lai)?|doi(?: lai| gio| lich)?|cap nhat(?: lai)?|edit)"
            + "(?:\\s+(?:ghi chu|thong tin|lich nhac|loi nhac|cai|muc|anh)(?: (?:do|nay|vua roi|vua luu|vua tao))?)?"
            + "(?:\\s+(?:giup|ho|cho)(?: (?:toi|minh|t|em))?)?"
            + "(?:\\s*#(\\d{1,18}))?"
            + "(?:\\s+(?:thanh|sang|la|bang))?(?:\\s*[:=,]\\s*|\\s+|$)");
    private static final Pattern VALUE = Pattern.compile("^(?:thanh|sang|la|dung la|phai la)\\s+");
    private static final Pattern CLOCK = Pattern.compile("\\d{1,2}(?:(?:h|g| gio)(?:\\s*\\d{1,2})?|:\\d{2})(?: (?:sang|chieu|toi|dem|trua))?");

    private static final Pattern POSITION = Pattern.compile(
            "^(?:(xoa|sua|doi|chinh sua)(?: lai)? )?(?:(?:cai|muc|dong|ghi chu) )?"
            + "(dau tien|dau|cuoi cung|cuoi|(?:thu |so )(?:nhat|hai|ba|tu|bon|nam|sau|bay|tam|chin|muoi|\\d{1,3}))"
            + "(?: di| (?:thanh|sang|la) (.+))?$");
    private static final Pattern SHIFT = Pattern.compile(
            "^(?:thoi )?(?:doi|chuyen|doi lich|lui|dich|doi gio|doi lai|doi cai do) (?:sang|qua|thanh) (sang|chieu|toi) (?:t|thu )([2-7])(?: di)?$");
    private static final Pattern CANCEL = Pattern.compile(
            "^(?:thoi |a |thoi thoi )?(?:huy(?: bo| sua| xoa| thao tac| yeu cau)?|giu (?:lai|nguyen|nhu cu)|"
            + "(?:dung|khoan|khoi|khong|ko|k|chua) (?:co )?(?:sua|xoa|doi|chinh sua)(?: nua| dau| voi)?|bo qua|de nguyen)(?: di| nhe| nha| da)?$");

    @Override
    public Optional<OutgoingMessage> handle(AppUser user, Long account, String raw) {
        ShownItems current = focus.get(account, FocusSlot.SHOWN_ITEMS,ShownItems.class);
        if (current != null && !time.now().isBefore(current.until())) {
            focus.consume(account,0,current);
            current = null;
        }
        String text = TextNormalizer.nfc(raw);
        String f = ChatLanguage.fold(text);
        String command = f.replaceAll("\\s+", " ").replaceFirst("[.!]+$", "").strip();
        if (current == null && command.matches("(?:sua|doi)(?: lai)? (?:cai|khoan|giao dich) (?:vua roi|vua ghi|hoi nay|luc nay) (?:thanh|sang) \\d+(?:k|tr|d)"))
            return Optional.empty();
        if (current != null && current.step() != ItemEditStep.VIEW &&
                (CANCEL.matcher(command).matches() || command.matches("(?:cai|muc) (?:vua roi|luc nay) huy(?: di)?"))) {
            shownItemMemoryService.clear(account);
            return ItemEditText.say(current.step() == ItemEditStep.EDIT ? "Đã hủy sửa, nội dung vẫn giữ nguyên."
                    : "Đã hủy yêu cầu xóa. Mục này vẫn được giữ nguyên.");
        }
        if (current != null && (command.matches("^(?:sua|doi|chinh|xoa|cap nhat)\\b.*(?:\\?| duoc khong| duoc ko| duoc k| khong nhi| hay khong)$")
                || current.step() == ItemEditStep.EDIT && command.matches("^(?:neu |gia su |hay la |co nen |hinh nhu |dung |khoan |chua |khong |ko |k |thoi |khoi ).*"))) {
            shownItemMemoryService.clear(account);
            return ItemEditText.say("Chưa thay đổi gì. Hãy gửi lại yêu cầu khi bạn chắc chắn.");
        }
        if (current != null && current.step() != ItemEditStep.CONFIRM_DELETE && !text.contains("\n")) {
            if (current.step() == ItemEditStep.EDIT && !command.matches("^(?:thanh|la|sang|sua|doi|chinh|cap nhat) .*")
                    && (command.matches("^(?:an sang|an trua|an toi|chi|thu|mua|ca phe|cf|tra no|tien xang) .*\\d.*")
                    || command.matches("^(?:tong chi|thu chi|chi tiet thu chi|xem lich|tao lich|nhac toi|xem ghi chu)\\b.*")))
                return Optional.empty();
            if (current.step() == ItemEditStep.EDIT && command.matches("^(?:ok|co|dong y|xac nhan|yes|uh|u|sao|gi|xoa het|xoa tat ca)$"))
                return ItemEditText.say("Chưa sửa gì. Hãy gửi nội dung mới hoặc nhắn “hủy”.");
            if (command.matches("^(?:sua|doi|xoa|chinh sua) (?:het|tat ca|ca hai|ca 2|toan bo)(?: .*|$)")) {
                shownItemMemoryService.clear(account);
                return ItemEditText.say("Chưa thay đổi gì. Hãy chọn từng mục bằng mã # để tránh nhầm.");
            }
            if (command.matches("^(?:sua|doi|chinh sua|xoa) (?:cai|muc|ghi chu|dong) (?:thu |so )?\\d{1,4}.*")
                    && !POSITION.matcher(command).matches())
                return ItemEditText.say("Chưa rõ vị trí. Hãy dùng “cái thứ hai” hoặc mã # trong danh sách.");
            var ordinal = POSITION.matcher(command);
            if (!current.reminder() && ordinal.matches() && (ordinal.group(1) != null || current.step() != ItemEditStep.VIEW)) {
                int n = ItemEditText.position(ordinal.group(2), current.ids().size());
                if (n < 1 || n > current.ids().size()) return ItemEditText.say("Không có vị trí này trong danh sách vừa xem. Chưa thay đổi gì.");
                String id = current.ids().get(n - 1).toString();
                boolean remove = ordinal.group(1) == null ? current.step() == ItemEditStep.CHOOSE_DELETE : ordinal.group(1).equals("xoa");
                if (remove && ordinal.group(3) == null) return itemDeletionService.askDelete(user, account, current, id, false);
                if (remove || current.step() == ItemEditStep.CHOOSE_DELETE) {
                    shownItemMemoryService.clear(account);
                    return ItemEditText.say("Đã dừng yêu cầu xóa. Hãy chọn lại mục cần sửa.");
                }
                String normalized = text.strip().replaceAll("\\s+", " ");
                text = "sửa #" + id + (ordinal.group(3) == null ? "" : " thành " + normalized.substring(ordinal.start(3)));
            }
            if (command.matches("(?:cai|muc|lich|ghi chu) (?:vua roi|vua tao|vua luu|luc nay|hoi nay|do|nay) (?:huy|xoa)(?: di)?"
                    + "|(?:huy|xoa|bo) (?:cai|muc|lich|ghi chu) (?:vua roi|luc nay|hoi nay|do|nay)(?: di)?")) {
                if (command.contains("lich") && !current.reminder() || command.contains("ghi chu") && current.reminder())
                    return ItemEditText.say("Mục vừa xem khác loại bạn muốn xóa. Mình chưa xóa gì.");
                return itemDeletionService.askDelete(user, account, current, null, false);
            }
            var shift = SHIFT.matcher(command);
            if (current.reminder() && shift.matches()) {
                int hour = switch (shift.group(1)) { case "sang" -> 8; case "chieu" -> 14; default -> 20; };
                text = "đổi sang thứ " + shift.group(2) + " " + hour + "h";
            }
            if (command.matches("(?:sua|doi|chinh sua)(?: lai)? (?:ghi chu|lich|lich nhac|loi nhac)(?: .*|$)")
                    && current.reminder() == command.contains("ghi chu") && !command.contains("#"))
                return ItemEditText.say("Khác loại mục vừa xem. Chưa sửa gì.");
            f = ChatLanguage.fold(text);
        }
        if (current != null && current.step() == ItemEditStep.EDIT && command.matches("^(?:xoa khoan|sua khoan|xoa giao dich|xac nhan xoa khoan)\\b.*"))
            return Optional.empty();
        var title=ExpenseCommandParser.titleEdit(text);
        if(title.isPresent()) {
            var request=title.get();
            long id=request.id();
            boolean explicitNote=request.type().equals("ghi chu") || request.type().equals("anh");
            if(!explicitNote && !request.type().isEmpty()) return Optional.empty();
            boolean focused=current!=null && !current.reminder() && current.ids().contains(id);
            if(!focused || explicitNote) {
                var item=notes.find(user.getId(),id);
                if(item.isEmpty()) return explicitNote?ItemEditText.say("Không tìm thấy ghi chú #"+id+" của bạn."):Optional.empty();
                if(!explicitNote && focus.hasEntry(user.getId(),id))
                    return ItemEditText.say("Bạn có cả ghi chú và giao dịch #"+id+". Gửi “sửa khoản #"+id+" thành …” hoặc “sửa ghi chú #"+id+" thành …”. Chưa sửa.");
                if(request.type().equals("anh") && !item.get().isPhoto()) return ItemEditText.say("Mục này không phải ảnh. Chưa sửa.");
                var version=focused && current.versions()!=null?current.versions().get(id):
                        notes.deletionTarget(user.getId(),id).map(NoteService.DeletionTarget::updatedAt).orElse(null);
                if(version==null || !notes.updateUnchanged(user.getId(),id,request.title(),version))
                    return ItemEditText.say("Ghi chú đã thay đổi hoặc nội dung quá dài. Chưa sửa.");
                shownItemMemoryService.notes(account,List.of(id));
                return Optional.of(ItemActions.note("Đã sửa "+(item.get().isPhoto()?"chú thích ảnh #":"ghi chú #")+id+".",id));
            }
        }
        if(f.startsWith("sua dong ") || current==null && f.equals("doi tong")) return Optional.empty();
        if(current==null && f.matches(".*(?:k|tr|nghin|trieu|d|₫)$") && f.matches("(?:sua|doi)(?: lai)? (?:thanh |khoan thu ).*\\d.*")) return Optional.empty();
        if(current!=null && current.reminder() && command.matches("rieng (?:mai|hom nay) .+")) {
            var parsed=parser.parse(command.substring(6)+" nhac",time.nowIn(user.zone()));
            if(!parsed.ok() || parsed.timeDefaulted()) return ItemEditText.say("Hãy ghi giờ cụ thể, ví dụ “riêng mai 9h”.");
            return ItemEditText.say(reminders.changeOccurrence(user,current.ids().getFirst(),parsed.eventAt())
                    ?"Đã đổi riêng lần nhắc này. Những ngày sau giữ nguyên giờ cũ.":"Chỉ đổi được lần lặp sắp tới trong cùng ngày.");
        }
        if (command.equals("xac nhan xoa")) {
            return itemDeletionService.confirmDelete(user, account, current);
        }
        if (current != null && (current.step() == ItemEditStep.CHOOSE_DELETE || current.step() == ItemEditStep.CONFIRM_DELETE)) {
            if (command.matches("huy|huy xoa|khong|ko|k|khong xoa|dung xoa|thoi|bo qua|giu nguyen|cancel")) {
                shownItemMemoryService.clear(account);
                return ItemEditText.say("Đã hủy yêu cầu xóa. Mục này vẫn được giữ nguyên.");
            }
            if (current.step() == ItemEditStep.CHOOSE_DELETE && command.matches("#?\\d{1,18}")) {
                return itemDeletionService.askDelete(user, account, current, command.replace("#", ""), false);
            }
            if (command.matches("ok|co|dong y|xac nhan|yes|uh|u")) {
                return ItemEditText.say(current.step() == ItemEditStep.CHOOSE_DELETE ? "Bạn chọn một mã # trong danh sách trước nhé."
                        : "Chưa xóa. Nhắn đúng “xác nhận xóa” để tiếp tục hoặc “hủy” để giữ nguyên.");
            }
        }
        var deletion = DELETE.matcher(command);
        if (deletion.matches()) {
            if (current == null) return ItemEditText.say("Mình chưa biết bạn muốn xóa mục nào. Hãy tìm lại ghi chú hoặc xem /ghichu rồi nhắn “xóa đi”.");
            if (current.reminder() && command.matches(".*\\b(?:ghi chu|anh|thong tin)\\b.*")
                    || !current.reminder() && command.matches(".*\\b(?:lich|loi nhac)\\b.*")) {
                shownItemMemoryService.clear(account);
                return ItemEditText.say("Mục vừa xem khác loại bạn muốn xóa. Mình chưa xóa gì.");
            }
            return itemDeletionService.askDelete(user, account, current, deletion.group(1), command.contains(" anh"));
        }
        if (current != null && (current.step() == ItemEditStep.CHOOSE_DELETE || current.step() == ItemEditStep.CONFIRM_DELETE)) {
            shownItemMemoryService.clear(account);
            return Optional.empty();
        }
        boolean waiting = current != null && current.step() == ItemEditStep.EDIT;
        if (waiting && f.matches("(?:huy|huy sua|bo qua|thoi|khong sua nua|giu nguyen|cancel)[.!]*")) {
            shownItemMemoryService.clear(account);
            return ItemEditText.say("Đã hủy sửa, nội dung vẫn giữ nguyên.");
        }
        // Mã không thuộc ghi chú vừa xem mà kèm số tiền → để sổ thu chi xử lý.
        var money = ExpenseCommandParser.fixCommand(text);
        if (money.isPresent() && (current == null || current.reminder() || !current.ids().contains(money.get().id()))) {
            return Optional.empty();
        }
        var match = EDIT.matcher(f);
        boolean edit = match.find() && !TextNormalizer.lower(text).matches("^(?:sữa|đợi|đói|đội|chính)\\b.*");
        // “Sửa xe mai 8h” và “đổi mật khẩu ...” có thể là việc mới.
        if (edit && match.end() < text.length()
                && f.substring(0, match.end()).strip().matches("sua|doi|chinh|cap nhat")
                && !(current != null && current.reminder() && CLOCK.matcher(f.substring(match.end())).matches())) {
            edit = false;
        }
        boolean select = waiting && f.matches("#\\d{1,18}");
        if (!edit && !waiting) return Optional.empty();
        if (current == null) {
            if (!f.matches("^(?:sua|chinh sua|doi|cap nhat|edit)(?: lai| thanh| sang| ghi chu| #|$).*")) return Optional.empty();
            return ItemEditText.say("Mình chưa biết bạn muốn sửa mục nào. Hãy tìm lại ghi chú hoặc xem /list để sửa lịch bằng /sua.");
        }
        if (!edit && !select && !VALUE.matcher(f).find()) {
            ChatIntent next = ChatIntent.detect(text);
            if (ChatInputParser.notePrefix(text).isPresent() || next == ChatIntent.ASK
                    || next == ChatIntent.SCHEDULE || next == ChatIntent.NOTES || next == ChatIntent.IGNORE
                    || next == ChatIntent.REMIND || text.endsWith("?")) return Optional.empty();
            if (!current.reminder() && next == ChatIntent.TRY_TIME
                    && f.matches(".*\\b(?:ngmai|mai|hom nay|hnay|ngay kia|thu [2-7]|\\d+[hg]\\d*|\\d+p nx)\\b.*")
                    && parser.parse(ChatLanguage.reminder(text), time.nowIn(user.zone())).ok()) return Optional.empty();
        }
        String value = select ? "" : edit ? text.substring(match.end()).strip() : text;
        if (!edit && !select) {
            var prefix = VALUE.matcher(f);
            if (prefix.find()) value = text.substring(prefix.end()).strip();
        }
        String number = select ? f.substring(1) : edit ? match.group(1) : null;
        if (number != null && (current.reminder() || !current.ids().contains(Long.valueOf(number)))) {
            return ItemEditText.say("Mã này không nằm trong kết quả vừa xem. Bạn tìm lại đúng ghi chú nhé.");
        }
        if (current.ids().size() > 1 && number == null) {
            waitFor(account, current, current.ids());
            return ItemEditText.say("Bạn muốn sửa ghi chú nào? Gửi mã " + current.ids().stream()
                    .map(id -> "#" + id).collect(Collectors.joining(", ")) + " hoặc nhắn “hủy”.");
        }
        long id = number == null ? current.ids().getFirst() : Long.parseLong(number);
        if (value.isEmpty()) {
            waitFor(account, current, List.of(id));
            return ItemEditText.say((current.reminder() ? "Bạn muốn đổi lịch vừa tạo sang lúc nào?"
                    : "Bạn muốn sửa ghi chú #" + id + " thành gì? Gửi giá trị mới hoặc cả câu.")
                    + " Nhắn “hủy” để giữ nguyên.");
        }
        Instant shown=current.versions()==null?null:current.versions().get(id);
        if(shown==null) return ItemEditText.say("Mục này đã thay đổi. Hãy xem lại trước khi sửa.");
        if (current.reminder()) return changeTime(user, account, id, value,shown);
        var item = notes.find(user.getId(), id);
        if (item.isEmpty()) {
            shownItemMemoryService.clear(account);
            return ItemEditText.say("Ghi chú này không còn tồn tại. Mình chưa thay đổi gì.");
        }
        String replacement = item.get().isPhoto() ? value : ItemEditText.replaceValue(item.get().content(), value);
        if (replacement.length() > NoteSearchRanker.MAX_TEXT) return ItemEditText.say("Nội dung quá dài. Bạn gửi lại câu ngắn hơn nhé.");
        if (!notes.updateUnchanged(user.getId(), id, replacement,shown)) {
            shownItemMemoryService.clear(account);
            return ItemEditText.say("Ghi chú đã thay đổi hoặc không còn ở đây. Hãy tìm lại trước khi sửa.");
        }
        shownItemMemoryService.notes(account, List.of(id));
        return Optional.of(ItemActions.note("✏️ Đã sửa " + (item.get().isPhoto() ? "chú thích ảnh #" : "ghi chú #") + id + ".", id));
    }

    @Override
    public OutgoingMessage selectItem(AppUser user, Long account, boolean isReminder, long id, boolean delete) {
        shownItemMemoryService.clear(account);
        String prompt;
        if (isReminder) {
            var r = reminders.upcoming(user.getId()).stream().filter(x -> x.getId() == id).findFirst();
            if (r.isEmpty()) return OutgoingMessage.of("Lịch này không còn chờ nhắc.");
            prompt = "Bạn muốn sửa lịch #" + id + " thế nào? Gửi giờ mới, nội dung mới hoặc cả hai.";
        } else {
            var n = notes.deletionTarget(user.getId(), id);
            if (n.isEmpty()) return OutgoingMessage.of("Ghi chú này không còn tồn tại.");
            prompt = n.get().photo() ? "Gửi chú thích mới cho ảnh #" + id + "."
                    : "Bạn muốn sửa ghi chú #" + id + " thành gì? Gửi giá trị mới hoặc cả câu.";
        }
        ShownItems selected = new ShownItems(isReminder, List.of(id), ItemEditStep.VIEW, time.now(), null);
        if (delete) return itemDeletionService.askDelete(user, account, selected, null, false).orElseThrow();
        waitFor(account, selected, selected.ids());
        return OutgoingMessage.of(prompt + "\nNhắn “hủy” để giữ nguyên.");
    }

    private void waitFor(Long account, ShownItems current, List<Long> ids) {
        shownItemMemoryService.remember(account, new ShownItems(current.reminder(), ids, ItemEditStep.EDIT, time.now().plusSeconds(300), null,current.versions()));
    }

    private static final Pattern DELETE = Pattern.compile(
            "^(?:xoa|delete)(?: (?:ho|giup)(?: toi| minh| t)?)?"
            + "(?: (?:cai|muc|ghi chu|anh|thong tin|lich nhac|lich|loi nhac))?"
            + "(?: (?:nay|do|ay|vua roi|vua luu|vua tao|vua them|moi luu|moi tao|vua gui|vua sua))?"
            + "(?: #(\\d{1,18}))?(?: di)?(?: nhe| nha| dum| giup minh| giup toi)?$");


    private Optional<OutgoingMessage> changeTime(AppUser user, Long account, long id, String value,Instant shown) {
        var target = reminders.upcoming(user.getId()).stream().filter(r -> r.getId() == id).findFirst();
        if (target.isEmpty()) {
            shownItemMemoryService.clear(account);
            return ItemEditText.say("Lịch này không còn chờ nhắc. Bạn xem lại /list nhé.");
        }
        var now = time.nowIn(user.zone());
        var old = LocalDateTime.ofInstant(target.get().getEventAt(), user.zone());
        String input = ChatLanguage.reminder(value);
        ParseResult parsed = parser.parse(input, now);
        if (parsed.error() == ParseResult.Error.PAST) return Optional.of(ReplyBuilder.past());
        if (parsed.error() == ParseResult.Error.INVALID) return Optional.of(ReplyBuilder.invalidTime());
        if (!parsed.ok()) {
            if (value.length() > ReminderConstants.MAX_CONTENT || !old.isAfter(now)) return ItemEditText.say("Bạn gửi lại nội dung ngắn hơn kèm thời gian mới nhé.");
            parsed = new ParseResult(old, null, null, value, false, null);
        }
        LocalDateTime event = parsed.eventAt();
        if (CLOCK.matcher(ChatLanguage.fold(input)).matches()) event = old.with(event.toLocalTime());
        else if (parsed.timeDefaulted()) event = event.with(old.toLocalTime());
        if (!event.isAfter(now) && !target.get().isRecurring()) return Optional.of(ReplyBuilder.past());
        var update = new ParseResult(event, parsed.recurrence(), parsed.remindBefore(), parsed.content(), false, null);
        var changed = reminders.editUnchanged(user, id, update,shown);
        if (changed.isEmpty()) return ItemEditText.say("Lịch đã thay đổi hoặc không còn chờ nhắc. Hãy xem lại /list.");
        shownItemMemoryService.reminder(account, id);
        var r = changed.get();
        return Optional.of(ItemActions.reminder("✏️ Đã sửa lịch " + r.getContent() + "\n⏰ "
                + VnFormat.when(LocalDateTime.ofInstant(r.getEventAt(), user.zone()), now.toLocalDate())
                + plans.conflict(user,LocalDateTime.ofInstant(r.getEventAt(), user.zone()),id), id));
    }

}
