package vn.botnhacviec.keeping.constants;

import vn.botnhacviec.phraseguess.constants.PhraseIntent;

import java.util.List;

public final class KeepingConstants {

    /** Bộ đoán nghĩ câu thuộc một trong các ý này thì vẫn lưu chỗ để đồ; chắc là ý khác thì không lưu. */
    public static final List<String> CLOSE_INTENTS = List.of(PhraseIntent.PLACE_ADD.key(), PhraseIntent.PLACE_MOVE.key(), PhraseIntent.PLACE_QUERY.key(), PhraseIntent.NOTE_ADD.key(), PhraseIntent.NOTE_EDIT.key());

    private KeepingConstants() {
    }
}
