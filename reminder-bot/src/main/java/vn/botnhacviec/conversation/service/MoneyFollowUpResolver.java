package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.service.EverydayPhraseService.*;

import java.time.*;
import java.util.*;

public interface MoneyFollowUpResolver {

    PhraseStep draft(long uid, long account, String s, String g, String f);

    // ------------------------------------------------------------------ bot đang hỏi thêm về tiền
    PhraseStep pendingMoney(long uid, long account, String g, String f);

    // ------------------------------------------------------------------ khoản thu chi
    PhraseStep money(long uid, long account, RecentItem recent, String s, String g, String raw, LocalDate today, boolean talking);
}
