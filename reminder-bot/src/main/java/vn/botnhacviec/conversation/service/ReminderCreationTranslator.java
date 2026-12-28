package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import java.time.LocalDate;

/** Các cách nhờ nhắc quen thuộc: "đặt báo thức", "6h gọi mình dậy". */
public interface ReminderCreationTranslator {

    PhraseStep reminderCreation(String s, String f, String low, LocalDate today);
}
