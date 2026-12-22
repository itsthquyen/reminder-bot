package vn.botnhacviec.conversation;

import org.springframework.stereotype.Component;
import vn.botnhacviec.assistant.NoteService;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.ItemActions;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.VnFormat;
import vn.botnhacviec.parser.ChatLanguage;
import vn.botnhacviec.parser.NoteLanguage;
import vn.botnhacviec.parser.ParseResult;
import vn.botnhacviec.parser.TextNormalizer;
import vn.botnhacviec.parser.VietnameseTimeParser;
import vn.botnhacviec.reminder.ReminderService;
import vn.botnhacviec.user.AppUser;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.UUID;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Chỉ nhớ ID theo tài khoản chat riêng. Không lưu nội dung hay giá trị đang sửa. */
@Component
class ChatEdits {
    private enum Step { VIEW, EDIT, CHOOSE_DELETE, CONFIRM_DELETE }
    private record Deletion(String token, Map<Long, Instant> versions) {}
    private record Focus(boolean reminder, List<Long> ids, Step step, Instant until, Deletion deletion,Map<Long,Instant> versions) {
        Focus(boolean reminder,List<Long> ids,Step step,Instant until,Deletion deletion) {
            this(reminder,ids,step,until,deletion,null);
        }
    }
    static final String DELETE_BUTTON = "del:";
    private final ConversationFocus focus;
    private final NoteService notes;
    private final ReminderService reminders;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;

    private final ChatPlans plans;

    ChatEdits(NoteService notes, ReminderService reminders, VietnameseTimeParser parser, TimeProvider time, ConversationFocus focus, ChatPlans plans) {
        this.plans = plans;
        this.focus=focus;
        this.notes = notes;
        this.reminders = reminders;
        this.parser = parser;
        this.time = time;
    }

    void notes(Long account, List<Long> ids) {
        if (ids.isEmpty()) clear(account);
        else remember(account, new Focus(false, List.copyOf(ids), Step.VIEW, time.now().plusSeconds(1800), null));
    }

    void reminder(Long account, long id) {
        remember(account, new Focus(true, List.of(id), Step.VIEW, time.now().plusSeconds(1800), null));
    }

    /** Đang chờ người dùng trả lời một bước sửa hoặc xóa. */
    boolean waiting(long account) {
        Focus value=focus.get(account,0,Focus.class);
        return value!=null && value.step()!=Step.VIEW && time.now().isBefore(value.until());
    }

    /** Đang chờ đồng ý xóa một mục. */
    boolean confirming(long account) {
        Focus value=focus.get(account,0,Focus.class);
        return value!=null && value.step()==Step.CONFIRM_DELETE && time.now().isBefore(value.until());
    }

    java.util.Optional<String> noteText(long uid,long id) {
        return notes.find(uid,id).filter(n->!n.isPhoto()).map(NoteService.NoteView::content);
    }

    /** Ghi chú duy nhất có dạng "tên là giá trị" với đúng tên này. */
    java.util.Optional<Map.Entry<Long,String>> noteNamed(long uid,String name) {
        var hits=notes.all(uid).stream().filter(n->!n.isPhoto() && n.content()!=null && ChatLanguage.fold(n.content()).matches("^"+Pattern.quote(name)+"(?: cua (?:minh|toi))? ?(?:la|:|=)? ?\\S+$")).toList();
        return hits.size()==1?Optional.of(Map.entry(hits.getFirst().id(),hits.getFirst().content())):Optional.empty();
    }

    void clear(Long account) {
        focus.clear(account,0);
    }

    private void remember(long account,Focus value) {
        if(value.versions()==null && value.step()!=Step.CONFIRM_DELETE)
            value=new Focus(value.reminder(),value.ids(),value.step(),value.until(),value.deletion(),
                    focus.versions(account,value.reminder(),value.ids()));
        focus.put(account,0,value,value.until().getEpochSecond());
    }

    Optional<Long> photo(long account,int index) {
        Focus value=focus.get(account,0,Focus.class);
        if(value==null || value.reminder() || index<1 || index>value.ids().size()) return Optional.empty();
        return Optional.of(value.ids().get(index-1));
    }

    /** Use only the list shown in this chat, never the current order in the database. */
    Optional<String> noteReference(AppUser user, long account, String raw) {
        String input=TextNormalizer.nfc(raw.strip()).replaceFirst("[.!?]+$","").strip();
        String f=ChatLanguage.fold(input);
        var item=Pattern.compile("^(?:(?:doc|xem|mo|gui)(?: lai)? )?(?:ghi chu|note|cai|muc) (?:thu |so )?(dau tien|dau|cuoi|cuoi cung|nhat|hai|ba|tu|bon|nam|sau|bay|tam|chin|muoi|[1-9]\\d?)$").matcher(f);
        if(!item.matches() && !NoteLanguage.followUp(input)) return Optional.empty();
        Focus shown=focus.get(account,0,Focus.class);
        if(shown==null || shown.reminder() || shown.step()!=Step.VIEW || !time.now().isBefore(shown.until())) return Optional.empty();
        if(item.matches()) {
            int index=position(item.group(1),shown.ids().size());
            if(index<1 || index>shown.ids().size()) return Optional.of("");
            return Optional.of("ghi chú #"+shown.ids().get(index-1));
        }
        if(shown.ids().size()!=1) return Optional.empty();
        return notes.find(user.getId(),shown.ids().getFirst()).filter(n->!n.isPhoto())
                .flatMap(n->NoteLanguage.continueFrom(input,n.content()));
    }

    private static final Pattern EDIT = Pattern.compile(
            "^(?:sua(?: lai)?|chinh(?: sua)?(?: lai)?|doi(?: lai| gio| lich)?|cap nhat(?: lai)?|edit)"
            + "(?:\\s+(?:ghi chu|thong tin|lich nhac|loi nhac|cai|muc|anh)(?: (?:do|nay|vua roi|vua luu|vua tao))?)?"
            + "(?:\\s+(?:giup|ho|cho)(?: (?:toi|minh|t|em))?)?"
            + "(?:\\s*#(\\d{1,18}))?"
            + "(?:\\s+(?:thanh|sang|la|bang))?(?:\\s*[:=,]\\s*|\\s+|$)");
    private static final Pattern VALUE = Pattern.compile("^(?:thanh|sang|la|dung la|phai la)\\s+");
    private static final Pattern ASSIGN = Pattern.compile("\\s+la\\s+|\\s*[:=]\\s*");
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

    private static int position(String word, int size) {
        if (word.startsWith("cuoi")) return size;
        return switch (word.replaceFirst("^(thu|so) ", "")) {
            case "dau", "dau tien", "nhat" -> 1;
            case "hai" -> 2;
            case "ba" -> 3;
            case "tu", "bon" -> 4;
            case "nam" -> 5;
            case "sau" -> 6;
            case "bay" -> 7;
            case "tam" -> 8;
            case "chin" -> 9;
            case "muoi" -> 10;
            default -> Integer.parseInt(word.substring(word.indexOf(' ') + 1));
        };
    }

    Optional<OutgoingMessage> handle(AppUser user, Long account, String raw) {
        Focus current = focus.get(account,0,Focus.class);
        if (current != null && !time.now().isBefore(current.until())) {
            focus.consume(account,0,current);
            current = null;
        }
        String text = TextNormalizer.nfc(raw);
        String f = ChatLanguage.fold(text);
        String command = f.replaceAll("\\s+", " ").replaceFirst("[.!]+$", "").strip();
        if (current == null && command.matches("(?:sua|doi)(?: lai)? (?:cai|khoan|giao dich) (?:vua roi|vua ghi|hoi nay|luc nay) (?:thanh|sang) \\d+(?:k|tr|d)"))
            return Optional.empty();
        if (current != null && current.step() != Step.VIEW &&
                (CANCEL.matcher(command).matches() || command.matches("(?:cai|muc) (?:vua roi|luc nay) huy(?: di)?"))) {
            clear(account);
            return say(current.step() == Step.EDIT ? "Đã hủy sửa, nội dung vẫn giữ nguyên."
                    : "Đã hủy yêu cầu xóa. Mục này vẫn được giữ nguyên.");
        }
        if (current != null && (command.matches("^(?:sua|doi|chinh|xoa|cap nhat)\\b.*(?:\\?| duoc khong| duoc ko| duoc k| khong nhi| hay khong)$")
                || current.step() == Step.EDIT && command.matches("^(?:neu |gia su |hay la |co nen |hinh nhu |dung |khoan |chua |khong |ko |k |thoi |khoi ).*"))) {
            clear(account);
            return say("Chưa thay đổi gì. Hãy gửi lại yêu cầu khi bạn chắc chắn.");
        }
        if (current != null && current.step() != Step.CONFIRM_DELETE && !text.contains("\n")) {
            if (current.step() == Step.EDIT && !command.matches("^(?:thanh|la|sang|sua|doi|chinh|cap nhat) .*")
                    && (command.matches("^(?:an sang|an trua|an toi|chi|thu|mua|ca phe|cf|tra no|tien xang) .*\\d.*")
                    || command.matches("^(?:tong chi|thu chi|chi tiet thu chi|xem lich|tao lich|nhac toi|xem ghi chu)\\b.*")))
                return Optional.empty();
            if (current.step() == Step.EDIT && command.matches("^(?:ok|co|dong y|xac nhan|yes|uh|u|sao|gi|xoa het|xoa tat ca)$"))
                return say("Chưa sửa gì. Hãy gửi nội dung mới hoặc nhắn “hủy”.");
            if (command.matches("^(?:sua|doi|xoa|chinh sua) (?:het|tat ca|ca hai|ca 2|toan bo)(?: .*|$)")) {
                clear(account);
                return say("Chưa thay đổi gì. Hãy chọn từng mục bằng mã # để tránh nhầm.");
            }
            if (command.matches("^(?:sua|doi|chinh sua|xoa) (?:cai|muc|ghi chu|dong) (?:thu |so )?\\d{1,4}.*")
                    && !POSITION.matcher(command).matches())
                return say("Chưa rõ vị trí. Hãy dùng “cái thứ hai” hoặc mã # trong danh sách.");
            var ordinal = POSITION.matcher(command);
            if (!current.reminder() && ordinal.matches() && (ordinal.group(1) != null || current.step() != Step.VIEW)) {
                int n = position(ordinal.group(2), current.ids().size());
                if (n < 1 || n > current.ids().size()) return say("Không có vị trí này trong danh sách vừa xem. Chưa thay đổi gì.");
                String id = current.ids().get(n - 1).toString();
                boolean remove = ordinal.group(1) == null ? current.step() == Step.CHOOSE_DELETE : ordinal.group(1).equals("xoa");
                if (remove && ordinal.group(3) == null) return askDelete(user, account, current, id, false);
                if (remove || current.step() == Step.CHOOSE_DELETE) {
                    clear(account);
                    return say("Đã dừng yêu cầu xóa. Hãy chọn lại mục cần sửa.");
                }
                String normalized = text.strip().replaceAll("\\s+", " ");
                text = "sửa #" + id + (ordinal.group(3) == null ? "" : " thành " + normalized.substring(ordinal.start(3)));
            }
            if (command.matches("(?:cai|muc|lich|ghi chu) (?:vua roi|vua tao|vua luu|luc nay|hoi nay|do|nay) (?:huy|xoa)(?: di)?"
                    + "|(?:huy|xoa|bo) (?:cai|muc|lich|ghi chu) (?:vua roi|luc nay|hoi nay|do|nay)(?: di)?")) {
                if (command.contains("lich") && !current.reminder() || command.contains("ghi chu") && current.reminder())
                    return say("Mục vừa xem khác loại bạn muốn xóa. Mình chưa xóa gì.");
                return askDelete(user, account, current, null, false);
            }
            var shift = SHIFT.matcher(command);
            if (current.reminder() && shift.matches()) {
                int hour = switch (shift.group(1)) { case "sang" -> 8; case "chieu" -> 14; default -> 20; };
                text = "đổi sang thứ " + shift.group(2) + " " + hour + "h";
            }
            if (command.matches("(?:sua|doi|chinh sua)(?: lai)? (?:ghi chu|lich|lich nhac|loi nhac)(?: .*|$)")
                    && current.reminder() == command.contains("ghi chu") && !command.contains("#"))
                return say("Khác loại mục vừa xem. Chưa sửa gì.");
            f = ChatLanguage.fold(text);
        }
        if (current != null && current.step() == Step.EDIT && command.matches("^(?:xoa khoan|sua khoan|xoa giao dich|xac nhan xoa khoan)\\b.*"))
            return Optional.empty();
        var title=vn.botnhacviec.spending.SpendingService.titleEdit(text);
        if(title.isPresent()) {
            var request=title.get();
            long id=request.id();
            boolean explicitNote=request.type().equals("ghi chu") || request.type().equals("anh");
            if(!explicitNote && !request.type().isEmpty()) return Optional.empty();
            boolean focused=current!=null && !current.reminder() && current.ids().contains(id);
            if(!focused || explicitNote) {
                var item=notes.find(user.getId(),id);
                if(item.isEmpty()) return explicitNote?say("Không tìm thấy ghi chú #"+id+" của bạn."):Optional.empty();
                if(!explicitNote && focus.hasEntry(user.getId(),id))
                    return say("Bạn có cả ghi chú và giao dịch #"+id+". Gửi “sửa khoản #"+id+" thành …” hoặc “sửa ghi chú #"+id+" thành …”. Chưa sửa.");
                if(request.type().equals("anh") && !item.get().isPhoto()) return say("Mục này không phải ảnh. Chưa sửa.");
                var version=focused && current.versions()!=null?current.versions().get(id):
                        notes.deletionTarget(user.getId(),id).map(NoteService.DeletionTarget::updatedAt).orElse(null);
                if(version==null || !notes.updateUnchanged(user.getId(),id,request.title(),version))
                    return say("Ghi chú đã thay đổi hoặc nội dung quá dài. Chưa sửa.");
                notes(account,List.of(id));
                return Optional.of(ItemActions.note("Đã sửa "+(item.get().isPhoto()?"chú thích ảnh #":"ghi chú #")+id+".",id));
            }
        }
        if(f.startsWith("sua dong ") || current==null && f.equals("doi tong")) return Optional.empty();
        if(current==null && f.matches(".*(?:k|tr|nghin|trieu|d|₫)$") && f.matches("(?:sua|doi)(?: lai)? (?:thanh |khoan thu ).*\\d.*")) return Optional.empty();
        if(current!=null && current.reminder() && command.matches("rieng (?:mai|hom nay) .+")) {
            var parsed=parser.parse(command.substring(6)+" nhac",time.nowIn(user.zone()));
            if(!parsed.ok() || parsed.timeDefaulted()) return say("Hãy ghi giờ cụ thể, ví dụ “riêng mai 9h”.");
            return say(reminders.changeOccurrence(user,current.ids().getFirst(),parsed.eventAt())
                    ?"Đã đổi riêng lần nhắc này. Những ngày sau giữ nguyên giờ cũ.":"Chỉ đổi được lần lặp sắp tới trong cùng ngày.");
        }
        if (command.equals("xac nhan xoa")) {
            return confirmDelete(user, account, current);
        }
        if (current != null && (current.step() == Step.CHOOSE_DELETE || current.step() == Step.CONFIRM_DELETE)) {
            if (command.matches("huy|huy xoa|khong|ko|k|khong xoa|dung xoa|thoi|bo qua|giu nguyen|cancel")) {
                clear(account);
                return say("Đã hủy yêu cầu xóa. Mục này vẫn được giữ nguyên.");
            }
            if (current.step() == Step.CHOOSE_DELETE && command.matches("#?\\d{1,18}")) {
                return askDelete(user, account, current, command.replace("#", ""), false);
            }
            if (command.matches("ok|co|dong y|xac nhan|yes|uh|u")) {
                return say(current.step() == Step.CHOOSE_DELETE ? "Bạn chọn một mã # trong danh sách trước nhé."
                        : "Chưa xóa. Nhắn đúng “xác nhận xóa” để tiếp tục hoặc “hủy” để giữ nguyên.");
            }
        }
        var deletion = DELETE.matcher(command);
        if (deletion.matches()) {
            if (current == null) return say("Mình chưa biết bạn muốn xóa mục nào. Hãy tìm lại ghi chú hoặc xem /ghichu rồi nhắn “xóa đi”.");
            if (current.reminder() && command.matches(".*\\b(?:ghi chu|anh|thong tin)\\b.*")
                    || !current.reminder() && command.matches(".*\\b(?:lich|loi nhac)\\b.*")) {
                clear(account);
                return say("Mục vừa xem khác loại bạn muốn xóa. Mình chưa xóa gì.");
            }
            return askDelete(user, account, current, deletion.group(1), command.contains(" anh"));
        }
        if (current != null && (current.step() == Step.CHOOSE_DELETE || current.step() == Step.CONFIRM_DELETE)) {
            clear(account);
            return Optional.empty();
        }
        boolean waiting = current != null && current.step() == Step.EDIT;
        if (waiting && f.matches("(?:huy|huy sua|bo qua|thoi|khong sua nua|giu nguyen|cancel)[.!]*")) {
            clear(account);
            return say("Đã hủy sửa, nội dung vẫn giữ nguyên.");
        }
        // Mã không thuộc ghi chú vừa xem mà kèm số tiền → để sổ thu chi xử lý.
        var money = vn.botnhacviec.spending.SpendingService.fixCommand(text);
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
            return say("Mình chưa biết bạn muốn sửa mục nào. Hãy tìm lại ghi chú hoặc xem /list để sửa lịch bằng /sua.");
        }
        if (!edit && !select && !VALUE.matcher(f).find()) {
            ChatIntent next = ChatIntent.detect(text);
            if (ConversationService.notePrefix(text).isPresent() || next == ChatIntent.ASK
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
            return say("Mã này không nằm trong kết quả vừa xem. Bạn tìm lại đúng ghi chú nhé.");
        }
        if (current.ids().size() > 1 && number == null) {
            waitFor(account, current, current.ids());
            return say("Bạn muốn sửa ghi chú nào? Gửi mã " + current.ids().stream()
                    .map(id -> "#" + id).collect(Collectors.joining(", ")) + " hoặc nhắn “hủy”.");
        }
        long id = number == null ? current.ids().getFirst() : Long.parseLong(number);
        if (value.isEmpty()) {
            waitFor(account, current, List.of(id));
            return say((current.reminder() ? "Bạn muốn đổi lịch vừa tạo sang lúc nào?"
                    : "Bạn muốn sửa ghi chú #" + id + " thành gì? Gửi giá trị mới hoặc cả câu.")
                    + " Nhắn “hủy” để giữ nguyên.");
        }
        Instant shown=current.versions()==null?null:current.versions().get(id);
        if(shown==null) return say("Mục này đã thay đổi. Hãy xem lại trước khi sửa.");
        if (current.reminder()) return changeTime(user, account, id, value,shown);
        var item = notes.find(user.getId(), id);
        if (item.isEmpty()) {
            clear(account);
            return say("Ghi chú này không còn tồn tại. Mình chưa thay đổi gì.");
        }
        String replacement = item.get().isPhoto() ? value : replaceValue(item.get().content(), value);
        if (replacement.length() > NoteService.MAX_TEXT) return say("Nội dung quá dài. Bạn gửi lại câu ngắn hơn nhé.");
        if (!notes.updateUnchanged(user.getId(), id, replacement,shown)) {
            clear(account);
            return say("Ghi chú đã thay đổi hoặc không còn ở đây. Hãy tìm lại trước khi sửa.");
        }
        notes(account, List.of(id));
        return Optional.of(ItemActions.note("✏️ Đã sửa " + (item.get().isPhoto() ? "chú thích ảnh #" : "ghi chú #") + id + ".", id));
    }

    OutgoingMessage selectItem(AppUser user, Long account, boolean isReminder, long id, boolean delete) {
        clear(account);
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
        Focus selected = new Focus(isReminder, List.of(id), Step.VIEW, time.now(), null);
        if (delete) return askDelete(user, account, selected, null, false).orElseThrow();
        waitFor(account, selected, selected.ids());
        return OutgoingMessage.of(prompt + "\nNhắn “hủy” để giữ nguyên.");
    }

    private void waitFor(Long account, Focus current, List<Long> ids) {
        remember(account, new Focus(current.reminder(), ids, Step.EDIT, time.now().plusSeconds(300), null,current.versions()));
    }

    private static final Pattern DELETE = Pattern.compile(
            "^(?:xoa|delete)(?: (?:ho|giup)(?: toi| minh| t)?)?"
            + "(?: (?:cai|muc|ghi chu|anh|thong tin|lich nhac|lich|loi nhac))?"
            + "(?: (?:nay|do|ay|vua roi|vua luu|vua tao|vua them|moi luu|moi tao|vua gui|vua sua))?"
            + "(?: #(\\d{1,18}))?(?: di)?(?: nhe| nha| dum| giup minh| giup toi)?$");

    private Optional<OutgoingMessage> askDelete(AppUser user, Long account, Focus current, String number, boolean photoOnly) {
        if (photoOnly) {
            var photos = current.ids().stream().filter(id -> notes.deletionTarget(user.getId(), id)
                    .map(NoteService.DeletionTarget::photo).orElse(false)).toList();
            if (photos.isEmpty()) {
                clear(account);
                return say("Không có ảnh trong mục vừa xem. Mình chưa xóa gì.");
            }
            current = new Focus(false, photos, Step.VIEW, current.until(), null, current.versions());
        }
        if (number != null && (current.reminder() || !current.ids().contains(Long.valueOf(number)))) {
            clear(account);
            return say("Mã đó không nằm trong kết quả vừa xem. Mình chưa xóa gì. Bạn tìm lại ghi chú nhé.");
        }
        if (current.ids().size() > 1 && number == null) {
            remember(account, new Focus(false, current.ids(), Step.CHOOSE_DELETE, time.now().plusSeconds(300), null, current.versions()));
            return say("Bạn muốn xóa ghi chú nào? Chọn một mã " + current.ids().stream()
                    .map(id -> "#" + id).collect(Collectors.joining(", ")) + ". Mình sẽ hỏi lại trước khi xóa.");
        }
        long id = number == null ? current.ids().getFirst() : Long.parseLong(number);
        Instant version;
        String question;
        if (current.reminder()) {
            var item = reminders.upcoming(user.getId()).stream().filter(r -> r.getId() == id).findFirst();
            if (item.isEmpty()) {
                clear(account);
                return say("Lịch này không còn chờ nhắc. Mình chưa xóa gì.");
            }
            var r = item.get();
            version = r.getUpdatedAt();
            question = "Bạn muốn hủy " + (r.isRecurring() ? "cả lịch nhắc lặp" : "lời nhắc") + " #" + id
                    + " vào " + VnFormat.when(LocalDateTime.ofInstant(r.getEventAt(), user.zone()), time.nowIn(user.zone()).toLocalDate()) + "?";
        } else {
            var target = notes.deletionTarget(user.getId(), id);
            if (target.isEmpty()) {
                clear(account);
                return say("Không có ghi chú #" + id + ". Mình chưa xóa gì.");
            }
            version = target.get().updatedAt();
            question = "Bạn muốn xóa vĩnh viễn " + (target.get().photo()
                    ? "ảnh #" + id + " cùng chú thích và bản sao lưu trong bot" : "ghi chú #" + id) + "?";
        }
        if (current.versions() != null && !version.equals(current.versions().get(id))) {
            clear(account);
            return say("Mục đã thay đổi từ lúc bạn xem. Chưa xóa gì, hãy mở lại danh sách.");
        }
        return Optional.of(prompt(account, current.reminder(), Map.of(id, version), question));
    }

    OutgoingMessage askNote(AppUser user, Long account, String arg) {
        if (!arg.matches("#?\\d{1,12}")) return OutgoingMessage.of("Gõ /xoaghichu kèm mã trong /ghichu, ví dụ /xoaghichu 12.");
        long id = Long.parseLong(arg.replace("#", ""));
        Focus target = new Focus(false, List.of(id), Step.VIEW, time.now(), null);
        return askDelete(user, account, target, null, false).orElseThrow();
    }

    OutgoingMessage askReminders(AppUser user, Long account, List<Integer> numbers) {
        var upcoming = reminders.upcoming(user.getId());
        Map<Long, Instant> versions = new LinkedHashMap<>();
        StringBuilder question = new StringBuilder("Bạn muốn xóa " + numbers.size() + " lịch nhắc sau?");
        for (int n : numbers) {
            if (n < 1 || n > upcoming.size()) {
                return OutgoingMessage.of("Không có việc số " + n + ". Chưa xóa gì. Bạn xem lại /list nhé.");
            }
            var r = upcoming.get(n - 1);
            versions.put(r.getId(), r.getUpdatedAt());
            String title = r.getContent().replaceAll("\\s+", " ");
            if (ChatLanguage.password(title)) title = "(đã ẩn nội dung)";
            if (title.length() > 64) title = title.substring(0, 64) + "…";
            question.append("\n").append(n).append(". ").append(title).append(" · ")
                    .append(VnFormat.when(LocalDateTime.ofInstant(r.getEventAt(), user.zone()), time.nowIn(user.zone()).toLocalDate()));
            if (r.isRecurring()) question.append(" (hủy cả lịch lặp)");
            if (question.length() > 3600) return OutgoingMessage.of("Danh sách quá dài để xác nhận. Bạn chia thành vài lần /xoa nhé.");
        }
        return prompt(account, true, versions, question.toString());
    }

    private OutgoingMessage prompt(Long account, boolean reminder, Map<Long, Instant> versions, String question) {
        String token = UUID.randomUUID().toString();
        remember(account, new Focus(reminder, List.copyOf(versions.keySet()), Step.CONFIRM_DELETE,
                time.now().plusSeconds(300), new Deletion(token, Map.copyOf(versions))));
        return new OutgoingMessage(question + "\nTrong 5 phút, chọn nút bên dưới hoặc nhắn “xác nhận xóa” hay “hủy”.",
                List.of(List.of(new Button("🗑️ Xác nhận xóa", DELETE_BUTTON + "yes:" + token),
                        new Button("❌ Hủy", DELETE_BUTTON + "no:" + token))));
    }

    String pressDelete(AppUser user, Long account, String data) {
        Focus current = focus.get(account,0,Focus.class);
        if (current != null && current.step() == Step.CONFIRM_DELETE && time.now().isBefore(current.until())) {
            String token = current.deletion().token();
            if (data.equals(DELETE_BUTTON + "yes:" + token)) {
                return confirmDelete(user, account, current).orElseThrow().text();
            }
            if (data.equals(DELETE_BUTTON + "no:" + token) && focus.consume(account,0,current)) {
                return "Đã hủy yêu cầu xóa. Dữ liệu vẫn giữ nguyên.";
            }
        }
        return "Nút này đã hết hạn hoặc yêu cầu đã được xử lý.";
    }

    private Optional<OutgoingMessage> confirmDelete(AppUser user, Long account, Focus current) {
        if (current == null || current.step() != Step.CONFIRM_DELETE || !focus.consume(account,0,current)) {
            return say("Chưa có yêu cầu xóa hợp lệ hoặc yêu cầu đã hết hạn. Mình chưa xóa gì.");
        }
        long id = current.ids().getFirst();
        var versions = current.deletion().versions();
        boolean done = current.reminder() ? reminders.cancelUnchanged(user.getId(), versions)
                : notes.deleteUnchanged(user.getId(), id, versions.get(id));
        if (!done) return say("Mục này đã thay đổi hoặc không còn tồn tại. Mình chưa xóa gì.");
        if (versions.size() > 1) return say("Đã hủy " + versions.size() + " lịch nhắc.");
        return say((current.reminder() ? "Đã hủy lịch nhắc #" : "Đã xóa vĩnh viễn ghi chú #") + id + ".");
    }

    static String replaceValue(String old, String value) {
        if (old == null) return value;
        String original = TextNormalizer.nfc(old);
        String before = ChatLanguage.fold(original);
        String after = ChatLanguage.fold(value);
        if (after.startsWith("toan bo ")) return value.substring(8).strip();
        if (ChatIntent.detect(value) == ChatIntent.SAVE || after.matches(".*\\s+la\\s+.+")) return value;
        var split = ASSIGN.matcher(before);
        if (split.find() && !before.startsWith("http") && !before.substring(0, split.start()).matches(".*\\d$")) {
            return original.substring(0, split.end()) + value;
        }
        var place = Pattern.compile("\\b(?:de|gui|cat|nam) (?:o |tai |trong |tren |duoi )?").matcher(before);
        if (place.find()) {
            var floor = Pattern.compile("\\btang \\S+$").matcher(before);
            if (floor.find() && after.matches("[a-z]?\\d+")) return original.substring(0, floor.start() + 5) + value;
            return original.substring(0, place.end()) + value;
        }
        var last = Pattern.compile("\\s+\\S+$").matcher(before);
        if (last.find() && before.matches("^(?:mk|mat khau|pass|sdt|stk|email|sn|sinh nhat|ma cua|so dien thoai) .+")) {
            return original.substring(0, last.start()) + " " + value;
        }
        return value;
    }

    private Optional<OutgoingMessage> changeTime(AppUser user, Long account, long id, String value,Instant shown) {
        var target = reminders.upcoming(user.getId()).stream().filter(r -> r.getId() == id).findFirst();
        if (target.isEmpty()) {
            clear(account);
            return say("Lịch này không còn chờ nhắc. Bạn xem lại /list nhé.");
        }
        var now = time.nowIn(user.zone());
        var old = LocalDateTime.ofInstant(target.get().getEventAt(), user.zone());
        String input = ChatLanguage.reminder(value);
        ParseResult parsed = parser.parse(input, now);
        if (parsed.error() == ParseResult.Error.PAST) return Optional.of(Replies.past());
        if (parsed.error() == ParseResult.Error.INVALID) return Optional.of(Replies.invalidTime());
        if (!parsed.ok()) {
            if (value.length() > ReminderService.MAX_CONTENT || !old.isAfter(now)) return say("Bạn gửi lại nội dung ngắn hơn kèm thời gian mới nhé.");
            parsed = new ParseResult(old, null, null, value, false, null);
        }
        LocalDateTime event = parsed.eventAt();
        if (CLOCK.matcher(ChatLanguage.fold(input)).matches()) event = old.with(event.toLocalTime());
        else if (parsed.timeDefaulted()) event = event.with(old.toLocalTime());
        if (!event.isAfter(now) && !target.get().isRecurring()) return Optional.of(Replies.past());
        var update = new ParseResult(event, parsed.recurrence(), parsed.remindBefore(), parsed.content(), false, null);
        var changed = reminders.editUnchanged(user, id, update,shown);
        if (changed.isEmpty()) return say("Lịch đã thay đổi hoặc không còn chờ nhắc. Hãy xem lại /list.");
        reminder(account, id);
        var r = changed.get();
        return Optional.of(ItemActions.reminder("✏️ Đã sửa lịch " + r.getContent() + "\n⏰ "
                + VnFormat.when(LocalDateTime.ofInstant(r.getEventAt(), user.zone()), now.toLocalDate())
                + plans.conflict(user,LocalDateTime.ofInstant(r.getEventAt(), user.zone()),id), id));
    }

    private static Optional<OutgoingMessage> say(String body) {
        return Optional.of(OutgoingMessage.of(body));
    }
}
