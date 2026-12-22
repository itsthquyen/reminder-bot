package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;

import java.time.*;
import java.util.*;

public interface SettingPhraseTranslator {

    PhraseStep settings(String f, String low);
}
