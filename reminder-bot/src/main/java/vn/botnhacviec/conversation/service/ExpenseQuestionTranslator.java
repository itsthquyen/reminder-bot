package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.user.domain.AppUser;

import java.time.*;
import java.util.*;

public interface ExpenseQuestionTranslator {

    PhraseStep questions(AppUser user, long account, String s, String f, String low, LocalDate today);

    PhraseStep biggest(long uid, long account, String when, LocalDate today);
}
