package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.FocusSlot;
import vn.botnhacviec.conversation.dto.ItemEditStep;
import vn.botnhacviec.conversation.dto.PendingDeletion;
import vn.botnhacviec.conversation.dto.ShownItems;
import vn.botnhacviec.conversation.service.ConversationFocusService;
import vn.botnhacviec.conversation.service.ItemDeletionService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.utils.ItemEditText;
import vn.botnhacviec.language.utils.ChatLanguage;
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
                    .map(NoteService.DeletionTarget::photo).orElse(false)).toList();
            if (photos.isEmpty()) {
                shownItemMemoryService.clear(account);
                return ItemEditText.say("Không có ảnh trong mục vừa xem. Mình chưa xóa gì.");
            }
            current = new ShownItems(false, photos, ItemEditStep.VIEW, current.until(), null, current.versions());
        }
        if (number != null && (current.reminder() || !current.ids().contains(Long.valueOf(number)))) {
            shownItemMemoryService.clear(account);
            return ItemEditText.say("Mã đó không nằm trong kết quả vừa xem. Mình chưa xóa gì. Bạn tìm lại ghi chú nhé.");
        }
        if (current.ids().size() > 1 && number == null) {
            shownItemMemoryService.remember(account, new ShownItems(false, current.ids(), ItemEditStep.CHOOSE_DELETE, time.now().plusSeconds(300), null, current.versions()));
            return ItemEditText.say("Bạn muốn xóa ghi chú nào? Chọn một mã " + current.ids().stream()
                    .map(id -> "#" + id).collect(Collectors.joining(", ")) + ". Mình sẽ hỏi lại trước khi xóa.");
        }
        long id = number == null ? current.ids().getFirst() : Long.parseLong(number);
        Instant version;
        String question;
        if (current.reminder()) {
            var item = reminders.upcoming(user.getId()).stream().filter(r -> r.getId() == id).findFirst();
            if (item.isEmpty()) {
                shownItemMemoryService.clear(account);
                return ItemEditText.say("Lịch này không còn chờ nhắc. Mình chưa xóa gì.");
            }
            var r = item.get();
            version = r.getUpdatedAt();
            question = "Bạn muốn hủy " + (r.isRecurring() ? "cả lịch nhắc lặp" : "lời nhắc") + " #" + id
                    + " vào " + VnFormat.when(LocalDateTime.ofInstant(r.getEventAt(), user.zone()), time.nowIn(user.zone()).toLocalDate()) + "?";
        } else {
            var target = notes.deletionTarget(user.getId(), id);
            if (target.isEmpty()) {
                shownItemMemoryService.clear(account);
                return ItemEditText.say("Không có ghi chú #" + id + ". Mình chưa xóa gì.");
            }
            version = target.get().updatedAt();
            question = "Bạn muốn xóa vĩnh viễn " + (target.get().photo()
                    ? "ảnh #" + id + " cùng chú thích và bản sao lưu trong bot" : "ghi chú #" + id) + "?";
        }
        if (current.versions() != null && !version.equals(current.versions().get(id))) {
            shownItemMemoryService.clear(account);
            return ItemEditText.say("Mục đã thay đổi từ lúc bạn xem. Chưa xóa gì, hãy mở lại danh sách.");
        }
        return Optional.of(prompt(account, current.reminder(), Map.of(id, version), question));
    }

    @Override
    public OutgoingMessage askNote(AppUser user, Long account, String arg) {
        if (!arg.matches("#?\\d{1,12}")) return OutgoingMessage.of("Gõ /xoaghichu kèm mã trong /ghichu, ví dụ /xoaghichu 12.");
        long id = Long.parseLong(arg.replace("#", ""));
        ShownItems target = new ShownItems(false, List.of(id), ItemEditStep.VIEW, time.now(), null);
        return askDelete(user, account, target, null, false).orElseThrow();
    }

    @Override
    public OutgoingMessage askReminders(AppUser user, Long account, List<Integer> numbers) {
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
        shownItemMemoryService.remember(account, new ShownItems(reminder, List.copyOf(versions.keySet()), ItemEditStep.CONFIRM_DELETE,
                time.now().plusSeconds(300), new PendingDeletion(token, Map.copyOf(versions))));
        return new OutgoingMessage(question + "\nTrong 5 phút, chọn nút bên dưới hoặc nhắn “xác nhận xóa” hay “hủy”.",
                List.of(List.of(new Button("🗑️ Xác nhận xóa", ItemEditText.DELETE_BUTTON + "yes:" + token),
                        new Button("❌ Hủy", ItemEditText.DELETE_BUTTON + "no:" + token))));
    }

    @Override
    public String pressDelete(AppUser user, Long account, String data) {
        ShownItems current = focus.get(account, FocusSlot.SHOWN_ITEMS,ShownItems.class);
        if (current != null && current.step() == ItemEditStep.CONFIRM_DELETE && time.now().isBefore(current.until())) {
            String token = current.deletion().token();
            if (data.equals(ItemEditText.DELETE_BUTTON + "yes:" + token)) {
                return confirmDelete(user, account, current).orElseThrow().text();
            }
            if (data.equals(ItemEditText.DELETE_BUTTON + "no:" + token) && focus.consume(account,0,current)) {
                return "Đã hủy yêu cầu xóa. Dữ liệu vẫn giữ nguyên.";
            }
        }
        return "Nút này đã hết hạn hoặc yêu cầu đã được xử lý.";
    }

    @Override
    public Optional<OutgoingMessage> confirmDelete(AppUser user, Long account, ShownItems current) {
        if (current == null || current.step() != ItemEditStep.CONFIRM_DELETE || !focus.consume(account,0,current)) {
            return ItemEditText.say("Chưa có yêu cầu xóa hợp lệ hoặc yêu cầu đã hết hạn. Mình chưa xóa gì.");
        }
        long id = current.ids().getFirst();
        var versions = current.deletion().versions();
        boolean done = current.reminder() ? reminders.cancelUnchanged(user.getId(), versions)
                : notes.deleteUnchanged(user.getId(), id, versions.get(id));
        if (!done) return ItemEditText.say("Mục này đã thay đổi hoặc không còn tồn tại. Mình chưa xóa gì.");
        if (versions.size() > 1) return ItemEditText.say("Đã hủy " + versions.size() + " lịch nhắc.");
        return ItemEditText.say((current.reminder() ? "Đã hủy lịch nhắc #" : "Đã xóa vĩnh viễn ghi chú #") + id + ".");
    }
}
