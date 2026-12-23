package vn.botnhacviec.conversation.constants;

import vn.botnhacviec.phraseguess.constants.PhraseIntent;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Những ý không mâu thuẫn với việc quy tắc sắp ghi. */
public final class LearnedPhraseIntents {

    private static final String OUTSIDE = "none";
    private static final Pattern MONEY_KEY = Pattern.compile("(?:expense|income|report|budget|debt|household|wallet|trip|gift|rent|export|unusual|bank|statement|find|car|bot|pick|fund)\\..*");

    public static final List<String> NOTES = keys(PhraseIntent.NOTE_ADD, PhraseIntent.NOTE_EDIT, PhraseIntent.PLACE_ADD, PhraseIntent.PLACE_MOVE, PhraseIntent.JOURNAL_ADD, PhraseIntent.BANK_SAVE, PhraseIntent.CARD_ADD);
    public static final List<String> REMINDERS = keys(PhraseIntent.REMIND_ADD, PhraseIntent.REMIND_REPEAT, PhraseIntent.REMIND_BEFORE, PhraseIntent.REMIND_NAG, PhraseIntent.REMIND_SNOOZE, PhraseIntent.REMIND_MOVE,
            PhraseIntent.MED_ADD, PhraseIntent.WEATHER_RULE, PhraseIntent.WEATHER_RAINALERT, PhraseIntent.SLOT_ADD, PhraseIntent.TEAM_ASSIGN, PhraseIntent.BRIEFING_SET, PhraseIntent.CAR_INSPECT, PhraseIntent.HEALTH_WATER);

    /** Mọi ý dính tới tiền, kể cả câu ngoài phạm vi vì hỏi “tháng này sao rồi” có thể là hỏi tiền. */
    public static final List<String> MONEY = Stream.concat(Stream.of(OUTSIDE), Stream.of(PhraseIntent.values()).map(PhraseIntent::key).filter(k -> MONEY_KEY.matcher(k).matches())).toList();

    /** Mọi ý trừ những ý đổi lịch: chỉ khi chắc là muốn hủy, dời thì mới không đọc lịch ra. */
    public static final List<String> AGENDA = Stream.concat(Stream.of(OUTSIDE), Stream.of(PhraseIntent.values()).filter(i -> i != PhraseIntent.REMIND_CANCEL && i != PhraseIntent.REMIND_MOVE && i != PhraseIntent.REMIND_CLEAR).map(PhraseIntent::key)).toList();

    private LearnedPhraseIntents() {
    }

    private static List<String> keys(PhraseIntent... intents) {
        return Stream.of(intents).map(PhraseIntent::key).toList();
    }
}
