package vn.botnhacviec.journal.service.impl;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.journal.constants.JournalConstants;
import vn.botnhacviec.journal.constants.JournalMessages;
import vn.botnhacviec.journal.domain.JournalEntry;
import vn.botnhacviec.journal.domain.JournalSetting;
import vn.botnhacviec.journal.repository.JournalEntryRepository;
import vn.botnhacviec.journal.repository.JournalSettingRepository;
import vn.botnhacviec.journal.service.JournalService;
import vn.botnhacviec.user.dto.AccountsMerged;
import vn.botnhacviec.user.repository.AppUserRepository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

@Service
@Transactional
public class JournalServiceImpl implements JournalService {

    private final JournalEntryRepository entries;
    private final JournalSettingRepository settings;
    private final UserNotificationService notifications;
    private final AppUserRepository users;
    private final TimeProvider time;
    private final List<String> prompts;

    public JournalServiceImpl(JournalEntryRepository entries, JournalSettingRepository settings, UserNotificationService notifications,
            AppUserRepository users, TimeProvider time) {
        this.entries = entries;
        this.settings = settings;
        this.notifications = notifications;
        this.users = users;
        this.time = time;
        try {
            prompts = new ClassPathResource(JournalConstants.PROMPTS).getContentAsString(StandardCharsets.UTF_8).lines().map(String::strip)
                    .filter(l -> !l.isEmpty()).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private JournalEntry save(JournalEntry entry) {
        entry.setUpdatedAt(time.now().getEpochSecond());
        return entries.save(entry);
    }

    @Override
    public JournalEntry write(long userId, LocalDate day, String text) {
        String clean = text.strip();
        var known = on(userId, day);
        if (known.isEmpty()) return save(new JournalEntry(userId, day, clean));
        String old = known.get().getContent();
        String joined = old.isBlank() ? clean : old + "\n" + clean;
        known.get().setContent(joined.length() > JournalConstants.MAX_LENGTH ? joined.substring(0, JournalConstants.MAX_LENGTH) : joined);
        return save(known.get());
    }

    @Override
    public JournalEntry mood(long userId, LocalDate day, int score) {
        var entry = on(userId, day).orElseGet(() -> new JournalEntry(userId, day, ""));
        entry.setMood(score);
        return save(entry);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<JournalEntry> on(long userId, LocalDate day) {
        return entries.findByUserIdAndDay(userId, day);
    }

    @Override
    @Transactional(readOnly = true)
    public List<JournalEntry> all(long userId) {
        return entries.findByUserIdOrderByDayDesc(userId);
    }

    @Override
    public void change(JournalEntry entry, Consumer<JournalEntry> change) {
        change.accept(entry);
        save(entry);
    }

    @Override
    public void move(long userId, JournalEntry entry, LocalDate day) {
        if (on(userId, day).isEmpty()) {
            change(entry, e -> e.setDay(day));
            return;
        }
        write(userId, day, entry.getContent());
        entries.delete(entry);
    }

    @Override
    public void remove(JournalEntry entry) {
        entries.delete(entry);
    }

    @Override
    public void clear(long userId) {
        entries.deleteByUserId(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public JournalSetting setting(long userId) {
        return settings.findById(userId).orElseGet(() -> new JournalSetting(userId));
    }

    @Override
    public JournalSetting changeSetting(long userId, Consumer<JournalSetting> change) {
        var setting = setting(userId);
        change.accept(setting);
        return settings.save(setting);
    }

    @Override
    public String nextPrompt(long userId) {
        var setting = changeSetting(userId, s -> s.setPromptNo((s.getPromptNo() + 1) % prompts.size()));
        return prompts.get(Math.floorMod(setting.getPromptNo() - 1, prompts.size()));
    }

    /** Gộp hai tài khoản mà cùng viết một ngày thì nối hai trang lại, không bỏ trang nào. */
    @EventListener
    @Order(1)
    public void merged(AccountsMerged accounts) {
        for (var entry : all(accounts.from())) {
            if (on(accounts.to(), entry.getDay()).isEmpty() || entry.getContent().isBlank()) continue;
            write(accounts.to(), entry.getDay(), entry.getContent());
            entries.delete(entry);
        }
        entries.flush();
    }

    @Override
    public int askDue() {
        int sent = 0;
        for (var setting : settings.findByAskAtIsNotNull()) {
            var user = users.findById(setting.getUserId());
            if (user.isEmpty()) continue;
            LocalDateTime now = time.nowIn(user.get().zone());
            LocalDate today = now.toLocalDate();
            LocalDateTime due = today.atTime(setting.getAskAt());
            boolean weekend = now.getDayOfWeek().getValue() > DayOfWeek.FRIDAY.getValue();
            if (today.equals(setting.getAskedOn()) || setting.isWeekendOnly() && !weekend || now.isBefore(due)
                    || now.isAfter(due.plusMinutes(JournalConstants.ASK_WINDOW_MINUTES))) continue;
            if (ask(setting, today)) sent++;
        }
        return sent;
    }

    private boolean ask(JournalSetting setting, LocalDate today) {
        long userId = setting.getUserId();
        if (setting.getSkipped() >= JournalConstants.MAX_SKIPPED) {
            String at = VnFormat.time(setting.getAskAt());
            changeSetting(userId, s -> {
                s.setAskAt(null);
                s.setSkipped(0);
            });
            return notifications.send(userId, OutgoingMessage.of(JournalMessages.GAVE_UP.formatted(at)));
        }
        // Hôm nay đã tự viết rồi thì không hỏi nữa
        boolean wrote = on(userId, today).filter(e -> !e.getContent().isBlank()).isPresent();
        changeSetting(userId, s -> {
            s.setAskedOn(today);
            if (!wrote) {
                s.setAskedAt(time.now().getEpochSecond());
                s.setSkipped(s.getSkipped() + 1);
            }
        });
        return !wrote && notifications.send(userId, OutgoingMessage.of(JournalMessages.ASK.formatted(nextPrompt(userId))),
                FeatureKind.JOURNAL, JournalConstants.ASKED_STEP, today.toString());
    }
}
