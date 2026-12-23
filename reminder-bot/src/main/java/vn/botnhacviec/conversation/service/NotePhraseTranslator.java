package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;

import java.time.*;
import java.util.*;

public interface NotePhraseTranslator {

    // ------------------------------------------------------------------ sổ cá nhân, tài liệu, ghi chú
    PhraseStep notebook(long uid, String s, String f, String low);
}
