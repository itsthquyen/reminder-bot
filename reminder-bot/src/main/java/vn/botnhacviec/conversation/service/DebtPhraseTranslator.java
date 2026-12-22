package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;

import java.time.*;
import java.util.*;

public interface DebtPhraseTranslator {

    PhraseStep debts(long uid, String s, String g);

    /** "Nam trả hết rồi", "trả Huy một nửa rồi", "xóa nợ cho Nam" */
    PhraseStep debtWithoutAmount(long uid, long account, String s, String f);

    PhraseStep splits(String s, String g);
}
