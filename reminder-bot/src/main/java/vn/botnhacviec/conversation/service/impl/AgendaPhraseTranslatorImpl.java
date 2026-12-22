package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.AgendaPhraseTranslator;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class AgendaPhraseTranslatorImpl implements AgendaPhraseTranslator {

    private static final String ITEM = "(?:bao thuc|chuong bao|loi nhac|nhac nho|cuoc hen|lich hen|cuoc hop|buoi hop|su kien|lich trinh|ke hoach|viec phai lam|viec can lam|lich)";

    private final ReminderDraftService plans;
    private final ReminderService reminders;
    private final ConversationMemoryService conversationMemoryService;

    public AgendaPhraseTranslatorImpl(
            ReminderDraftService plans,
            ReminderService reminders,
            ConversationMemoryService conversationMemoryService) {
        this.plans = plans;
        this.reminders = reminders;
        this.conversationMemoryService = conversationMemoryService;
    }

    @Override
    public PhraseStep showAgenda(AppUser user, long account, LocalDate from, LocalDate to, String part, LocalDate today) {
        conversationMemoryService.topic(account, "A", from.toString());
        return PhraseStep.say(agendaText(user, from, to, part, today));
    }

    @Override
    public PhraseStep agenda(AppUser user, long account, String s, String f, String low, LocalDateTime now) {
        if (f.matches(".*\\b(?:tieu|chi|xai|an|uong|mua|no|thu nhap|thu chi|tong thu|luong|hot|co gi moi|thoi tiet|sinh nhat|hoa don|du an|ghi chu|tin|nhac (?:minh|toi|tui))\\b.*")) return null;
        // Dạng ngắn này đã có danh sách kèm nút sửa, xóa từng lịch
        if (f.matches("(?:hom nay|mai|ngay mai|ngay kia)(?: (?:toi|minh|tui))? co (?:(?:viec|lich) )?gi")) return null;
        LocalDate today = now.toLocalDate(), from = null, to = null;
        var wd = Pattern.compile("\\b(?:thu ([2-7])|thu (hai|ba|tu|nam|sau|bay)|t([2-7])|(chu nhat|cn))\\b").matcher(f);
        if (wd.find()) {
            int d = wd.group(1) != null ? Integer.parseInt(wd.group(1)) - 1 : wd.group(3) != null ? Integer.parseInt(wd.group(3)) - 1
                    : wd.group(4) != null ? 7 : List.of("hai", "ba", "tu", "nam", "sau", "bay").indexOf(wd.group(2)) + 1;
            from = to = today.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.of(d)));
        } else if (f.matches(".*\\btuan nay\\b.*")) { from = today; to = today.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)); }
        else if (f.matches(".*\\btuan (?:sau|toi)\\b.*")) { from = today.with(java.time.temporal.TemporalAdjusters.next(DayOfWeek.MONDAY)); to = from.plusDays(6); }
        else if (f.matches(".*\\b(?:ngay kia|mot|ngay mot)\\b.*") && low.matches("(?U).*\\b(?:ngày kia|mốt|ngay kia)\\b.*")) from = to = today.plusDays(2);
        else if (f.matches(".*\\bmai\\b.*")) from = to = today.plusDays(1);
        else if (f.matches(".*\\b(?:hom nay|toi nay|chieu nay|sang nay|trua nay|nay|bua ni)\\b.*")) from = to = today;
        else if (EverydayText.onDate(s, today) != null) from = to = EverydayText.onDate(s, today);
        else if (f.matches(".*\\bthang nay\\b.*")) { from = today; to = YearMonth.from(today).atEndOfMonth(); }
        else if (f.matches(".*\\bthang (?:sau|toi)\\b.*")) { from = YearMonth.from(today).plusMonths(1).atDay(1); to = YearMonth.from(from).atEndOfMonth(); }
        else if (f.matches(".*\\bsap toi\\b.*")) { from = today; to = today.plusDays(30); }
        String part = f.matches(".*\\bsang\\b.*") ? "sang" : f.matches(".*\\btrua\\b.*") ? "trua" : f.matches(".*\\bchieu\\b.*") ? "chieu"
                : low.matches("(?U).*\\b(?:tối|đêm)\\b.*") ? "toi" : "";
        boolean free = f.matches(".*\\b(?:ranh|trong|slot|khoang trong)\\b.*") && f.matches(".*\\b(?:luc nao|khi nao|may gio|gio nao|slot|kiem|tim|cho trong|gio trong)\\b.*");
        if (free && from != null && from.equals(to)) return PhraseStep.say(plans.freeTimes(user, from, part));
        var arrange = Pattern.compile("^(hom nay|mai|ngay mai|ngay kia) (?:xep|sap xep)(?: giup| cho)?(?: minh| toi)?(?: buoi| lich| gio)? (.+)$").matcher(f);
        if (arrange.matches()) return PhraseStep.as("xếp lịch " + s.substring(0, arrange.end(1)) + " " + s.substring(arrange.start(2)));
        boolean ask = f.matches(".*\\b(?:co (?:nhung )?(?:lich|hen|viec|gi|cuoc hop|cuoc hen|su kien|bao thuc|loi nhac)|(?:cuoc hop|cuoc hen|su kien|bao thuc|loi nhac) (?:nao|gi)|ban gi|ban khong|co ban|ranh khong|nhung lich nao|lich gi|viec gi|nhung gi|lam gi|may lich|co ranh|co gi|gi khong|lich nao|cuoc hen nao)\\b.*")
                || f.matches(".*\\b(?:gi|nao|khong)$") && f.matches(".*\\b(?:lich|hen|ban|ranh|viec)\\b.*");
        if (f.matches("(?:con |co |dang co )?may (?:cai )?(?:lich|loi nhac|nhac)(?: .*)?|(?:con )?(?:nhung )?lich nao(?: chua nhac| sap toi)?")
                || from == null && f.matches("(?:cho (?:minh |toi )?)?(?:xem |biet |hien thi |mo |kiem tra )?(?:cac |tat ca |nhung |danh sach )?(?:lich trinh|lich|bao thuc|loi nhac|su kien|cuoc hen|cuoc hop)(?: cua (?:minh|toi)| sap toi| da dat| hien tai| hien co| (?:nao|gi))*(?: khong)?")
                || from == null && f.matches("(?:minh |toi )?(?:co|dang co|con|da dat) (?:nhung |bao nhieu |cac |may )?(?:bao thuc|loi nhac|cuoc hen|cuoc hop|su kien|lich hen)(?: nao| gi| sap toi| da dat| khong)*")) return PhraseStep.as("/list");
        if (ask && from != null && !f.matches(".*\\b(?:luu|ghi|nho|hop voi ai)\\b.*")) return showAgenda(user, account, from, to, part, today);
        // "cái họp là lúc mấy giờ ấy nhỉ"
        var when = Pattern.compile("^(?:cai |lich |cuoc |buoi )?(.+?) (?:la |vao )?(?:luc )?(?:may gio|luc nao|khi nao|hom nao|ngay nao)(?: ay| the)?$").matcher(f);
        if (when.matches()) {
            String key = EverydayText.noun(when.group(1));
            var hits = reminders.upcoming(user.getId()).stream().filter(r -> !key.isEmpty() && (" " + ChatLanguage.fold(r.getContent()) + " ").contains(" " + key + " ")).toList();
            if (!hits.isEmpty()) return PhraseStep.say("📅 " + String.join("\n", hits.stream().limit(5).map(r -> r.getContent() + " · " + VnFormat.when(EverydayText.at(r, user), today)).toList()));
        }
        // "cho mình xem các báo thức đã đặt", "lời nhắc tiếp theo là gì", "cuộc họp với Nam mấy giờ"
        if (!f.matches(".*\\b" + ITEM + "\\b.*") || !f.matches(".*\\b(?:xem|hien thi|liet ke|cho (?:toi|minh) biet|dua cho|kiem tra|nhung|cac|tat ca|nao|gi|khi nao|may gio|bao nhieu|tiep theo|ke tiep|sap toi|sap den|chua|khong)\\b.*")
                || f.matches("^(?:(?:hay|lam on|giup|ban|vui long|minh|toi|muon) )*(?:dat|tao|them|cai|huy|xoa|doi|chuyen|sua|bat|tat|len|nhac|ghi|luu)\\b.*") && !f.matches(".*\\b(?:may gio|nao|khi nao|luc nao)\\b.*")
                || f.matches(".*\\b(?:am lich|duong lich|lich su|lich chieu|lich thi dau|lich nghi|du lich)\\b.*")) return null;
        String rest = f.replaceAll("\\b" + ITEM + "\\b", " ").replaceAll("\\b(?:cho|minh|toi|tui|em|biet|xem|hien thi|hien tai|hien|liet ke|danh sach|dua|kiem tra|mo|nhung|cac|tat ca|bat ky|nao|gi|la|khi|luc|may|gio|bao nhieu|bao|nhieu|tiep theo|ke tiep|sap|toi|den|toi day|da|duoc|dang|dat|cai|len|co|con|cua|chua|khong|vui long|lam on|hay|ban|the|trong|vao|ngay|thang|tuan|nay|sau|mai|hom|kia|mot|sang|trua|chieu|dem|thu|hai|ba|tu|nam|bay|chu nhat|cn|t[2-7]|\\d+|/|thi|o|ve|va|reo|keu|bat dau|dien ra|thoi gian|a|nhi|a nhi|roi|xay ra)\\b", " ")
                .replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").strip();
        if (rest.isEmpty()) return from == null ? PhraseStep.as("/list") : showAgenda(user, account, from, to, part, today);
        var hits = reminders.upcoming(user.getId()).stream().filter(r -> (" " + ChatLanguage.fold(r.getContent()) + " ").contains(" " + rest + " ")).toList();
        return hits.isEmpty() ? null : PhraseStep.say("📅 " + String.join("\n", hits.stream().limit(5).map(r -> r.getContent() + " · " + VnFormat.when(EverydayText.at(r, user), today)).toList()));
    }

    private String agendaText(AppUser user, LocalDate from, LocalDate to, String part, LocalDate today) {
        int a = switch (part) { case "trua" -> 11; case "chieu" -> 12; case "toi" -> 18; default -> 0; };
        int b = switch (part) { case "sang" -> 12; case "trua" -> 14; case "chieu" -> 18; default -> 24; };
        var lines = new TreeMap<LocalDateTime, String>();
        for (var r : reminders.upcoming(user.getId())) {
            var at = EverydayText.at(r, user);
            var rule = r.recurrenceRule();
            if (rule != null && at.toLocalDate().isBefore(from)) at = rule.nextAfter(from.atStartOfDay().minusMinutes(1));
            for (int i = 0; i < 40 && !at.toLocalDate().isAfter(to); i++) {
                if (!at.toLocalDate().isBefore(from) && at.getHour() >= a && at.getHour() < b) lines.merge(at, r.getContent(), (x, y) -> x + "; " + y);
                if (rule == null) break;
                at = rule.nextAfter(at);
            }
        }
        String title = "📅 " + (from.equals(to) ? VnFormat.dayName(from.getDayOfWeek()) + " " + EverydayText.DAY.format(from) : EverydayText.DAY.format(from) + " – " + EverydayText.DAY.format(to))
                + switch (part) { case "sang" -> " buổi sáng"; case "trua" -> " buổi trưa"; case "chieu" -> " buổi chiều"; case "toi" -> " buổi tối"; default -> ""; };
        if (lines.isEmpty()) return title + "\nBạn chưa có lịch nào.";
        var out = new StringBuilder(title);
        lines.entrySet().stream().limit(25).forEach(e -> out.append("\n").append(from.equals(to) ? VnFormat.time(e.getKey().toLocalTime()) : VnFormat.when(e.getKey(), today)).append(" — ").append(e.getValue()));
        return out.toString();
    }
}
