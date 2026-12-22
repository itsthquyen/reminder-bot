package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.FocusSlot;
import vn.botnhacviec.conversation.service.ConversationFocusService;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.NaturalVietnamese;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class ReminderDraftServiceImpl implements ReminderDraftService {
    private static final Pattern AUTO = Pattern.compile(
            "^(?:tu dong )?(?:xep lich|sap xep lich|tim gio trong)(?: cho toi| cho minh)? (hom nay|mai|ngay mai|ngay kia)(?: (.+))?$");
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private final ConversationFocusService focus;
    private final ReminderService reminders;
    private final TimeProvider time;
    private final VietnameseTimeParser parser;

    public ReminderDraftServiceImpl(ConversationFocusService focus, ReminderService reminders, TimeProvider time, VietnameseTimeParser parser) {
        this.focus = focus;
        this.reminders = reminders;
        this.time = time;
        this.parser = parser;
    }

    @Override
    public void clear(long account) { focus.clear(account,FocusSlot.REMINDER_DRAFT); }
    @Override
    public Draft take(long uid,long account) {
        var draft = focus.get(account,FocusSlot.REMINDER_DRAFT,Draft.class);
        return draft != null && draft.user() == uid && focus.consume(account,FocusSlot.REMINDER_DRAFT,draft) ? draft : null;
    }

    private String preview(AppUser u,long account,String content,LocalDateTime at,boolean automatic) {
        if (content.isBlank() || content.length() > 500) return "Nội dung cần dài từ 1 đến 500 ký tự. Chưa lưu.";
        var draft = new Draft(u.getId(),content,at,u.getTimezone(),automatic,UUID.randomUUID().toString());
        focus.put(account,FocusSlot.REMINDER_DRAFT,draft,time.now().getEpochSecond()+300);
        String title = at == null ? "Ghi chú" : "Lịch " + WHEN.format(at);
        String warning = at == null || automatic ? "" : conflict(u,at);
        return title + " · " + content + warning + "\nChưa lưu. Nhắn “xác nhận "
                + (at == null ? "ghi chú" : "lịch") + "” hoặc “hủy” trong 5 phút.";
    }

    @Override
    public boolean pending(long account) { return focus.get(account,FocusSlot.REMINDER_DRAFT,Draft.class) != null; }

    @Override
    public String voice(AppUser u,long account,String raw) {
        String input = raw.strip().replaceFirst("[.!]+$","");
        String f = ChatLanguage.fold(input);
        if (input.contains("?") || input.contains("\n") || ChatLanguage.sensitive(input))
            return "Chưa có lệnh rõ ràng. Hãy gửi lại bằng chữ.";
        var note = ChatInputParser.notePrefix(input);
        if (note.isPresent()) return preview(u,account,note.get(),null,false);
        if (f.matches("^(?:nhac|dat lich|hen gio|mai|ngay mai|hom nay) .*")
                && !f.matches(".*\\b(?:huy|xoa|dung nhac|khong nhac|chua nhac)\\b.*")) {
            var parsed = parser.parse(ChatLanguage.reminder(NaturalVietnamese.expand(input)),time.nowIn(u.zone()));
            if (parsed.ok() && parsed.recurrence() == null && parsed.remindBefore() == null && !parsed.timeDefaulted())
                return preview(u,account,parsed.content(),parsed.eventAt(),false);
        }
        return "Chưa nhận ra lệnh. Thử “nhắc mai 8 giờ đi họp”, “ghi chú mua sữa” hoặc “chi ăn sáng 35 nghìn”.";
    }

    @Override
    public String auto(AppUser u,long account,String text) {
        String normalized = TextNormalizer.nfc(text).replaceAll("\\s+"," ").strip();
        var m = AUTO.matcher(ChatLanguage.fold(normalized).replaceFirst("[.!?]+$",""));
        if (!m.matches()) return null;
        LocalDate today = time.nowIn(u.zone()).toLocalDate();
        LocalDate date = today.plusDays(switch(m.group(1)) { case "hom nay" -> 0; case "ngay kia" -> 2; default -> 1; });
        if (m.group(2) != null && m.group(2).matches(".*\\b(?:\\d{1,2}(?:[hg]\\d*|:\\d{2}| gio)|sang|chieu|toi|luc|truoc|sau)\\b.*"))
            return "Để đặt đúng giờ, nhắn “nhắc mai 15h đọc sách”. Tự xếp lịch chỉ cần ngày và nội dung.";
        var free = free(u,date,busy(u,date,null),date.atTime(8,0));
        if (free.isEmpty()) return "Không còn khoảng trống 30 phút từ 08:00 đến 21:00. Hãy thử ngày khác.";
        if (m.group(2) == null || text.contains("?") || m.group().startsWith("tim gio trong"))
            return "Giờ trống ngày " + date.format(DateTimeFormatter.ofPattern("dd/MM")) + " · "
                    + String.join(", ",free.stream().limit(5).map(t -> VnFormat.time(t.toLocalTime())).toList())
                    + ". Nhắn “xếp lịch mai đọc sách” để chọn giờ đầu tiên.";
        return preview(u,account,normalized.substring(m.start(2),m.end(2)),free.getFirst(),true);
    }

    @Override
    public String freeTimes(AppUser u, LocalDate date, String part) {
        int a = switch (part) { case "trua" -> 11; case "chieu" -> 13; case "toi" -> 18; default -> 8; };
        int b = switch (part) { case "sang" -> 12; case "trua" -> 14; case "chieu" -> 18; default -> 21; };
        var free = free(u,date,busy(u,date,null),date.atTime(a,0)).stream().filter(t -> t.getHour() < b).toList();
        String day = VnFormat.dayName(date.getDayOfWeek()) + " " + date.format(DateTimeFormatter.ofPattern("dd/MM"))
                + switch (part) { case "sang" -> " buổi sáng"; case "trua" -> " buổi trưa"; case "chieu" -> " buổi chiều"; case "toi" -> " buổi tối"; default -> ""; };
        if (free.isEmpty()) return "Bạn không còn khoảng trống 30 phút trong " + day + ".";
        return "Giờ trống " + day + " · " + String.join(", ",free.stream().limit(8).map(t -> VnFormat.time(t.toLocalTime())).toList())
                + "\nĐặt lịch: “nhắc mình " + date.format(DateTimeFormatter.ofPattern("d/M")) + " " + VnFormat.time(free.getFirst().toLocalTime()) + " đọc sách”.";
    }

    private List<LocalDateTime> busy(AppUser u,LocalDate date,Long ignoreId) {
        var times = new ArrayList<LocalDateTime>();
        var from = date.atStartOfDay().minusMinutes(30);
        var until = date.plusDays(1).atStartOfDay().plusMinutes(30);
        for (var item : reminders.upcoming(u.getId())) {
            if (item.getId().equals(ignoreId)) continue;
            var event = LocalDateTime.ofInstant(item.getEventAt(),u.zone());
            if (event.isAfter(until)) continue;
            var rule = item.recurrenceRule();
            if (event.isBefore(from) && rule != null) event = rule.nextAfter(from.minusSeconds(1));
            while (!event.isBefore(from) && event.isBefore(until)) {
                times.add(event);
                if (rule == null) break;
                event = rule.nextAfter(event);
            }
        }
        return times;
    }

    private static boolean overlaps(List<LocalDateTime> busy, LocalDateTime at) {
        return busy.stream().anyMatch(t -> t.isAfter(at.minusMinutes(30)) && t.isBefore(at.plusMinutes(30)));
    }

    private List<LocalDateTime> free(AppUser u, LocalDate date,List<LocalDateTime> busy,LocalDateTime from) {
        var result = new ArrayList<LocalDateTime>();
        var now = time.nowIn(u.zone());
        for (var t = date.atTime(8,0); t.isBefore(date.atTime(21,0)); t = t.plusMinutes(30)) {
            if (t.isBefore(from) || !t.isAfter(now) || overlaps(busy,t)) continue;
            boolean quiet = false;
            for (int i=0; i<30; i++) if (u.isQuiet(t.plusMinutes(i).toLocalTime())) { quiet=true; break; }
            if (!quiet) result.add(t);
        }
        return result;
    }

    @Override
    public boolean stillFree(AppUser u,LocalDateTime at) {
        return free(u,at.toLocalDate(),busy(u,at.toLocalDate(),null),at).contains(at);
    }

    @Override
    public String conflict(AppUser u,LocalDateTime at) {
        return conflict(u,at,null);
    }

    @Override
    public String conflict(AppUser u,LocalDateTime at,Long ignoreId) {
        var busy = busy(u,at.toLocalDate(),ignoreId);
        if (!overlaps(busy,at)) return "";
        var free = free(u,at.toLocalDate(),busy,at);
        return "\n⚠️ Có lịch khác cách dưới 30 phút." + (free.isEmpty() ? "" :
                " Có thể đổi lịch này sang " + VnFormat.time(free.getFirst().toLocalTime()) + ".");
    }
}
