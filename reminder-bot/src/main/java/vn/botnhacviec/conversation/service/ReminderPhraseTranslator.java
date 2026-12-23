package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.time.*;
import java.util.*;

public interface ReminderPhraseTranslator {

    PhraseStep changed(AppUser user, long account, Reminder r, LocalDateTime at, Recurrence rule, boolean setRule, Integer before, String content);

    PhraseStep reminderEdits(UserContext ctx, long account, String s, String f, LocalDateTime now, boolean question);

    /** Một thứ trong tuần sang giờ riêng, các thứ còn lại giữ nguyên. */
    PhraseStep split(UserContext ctx, Reminder item, DayOfWeek day, LocalTime clock);

    /** Dời đúng lịch này theo cụm chỉ thời gian: chỉ nói giờ thì giữ ngày, chỉ nói ngày thì giữ giờ. */
    PhraseStep moveTo(AppUser user, long account, Reminder item, String words, LocalDateTime now);

    PhraseStep reminderCreation(String s, String f, String low, LocalDate today);
}
