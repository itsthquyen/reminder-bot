package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.user.domain.AppUser;

import java.time.*;
import java.util.*;

public interface AgendaPhraseTranslator {

    // ------------------------------------------------------------------ xem lịch, giờ trống
    PhraseStep showAgenda(AppUser user, long account, LocalDate from, LocalDate to, String part, LocalDate today);

    PhraseStep agenda(AppUser user, long account, String s, String f, String low, LocalDateTime now);
}
