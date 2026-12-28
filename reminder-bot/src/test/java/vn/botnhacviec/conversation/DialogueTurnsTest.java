package vn.botnhacviec.conversation;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Hội thoại nhiều lượt (corpus/dialogue-turns.txt): kiểm tra câu trả lời và số mục đã ghi sau từng lượt. */
class DialogueTurnsTest extends PhraseCheck {
    private static final Map<Character, String> TABLES = Map.of('R', "reminder", 'N', "note", 'S', "spending_entry", 'D', "debt_event", 'P', "personal_item");

    @TestFactory
    Stream<DynamicTest> turns() throws Exception {
        var talks = new LinkedHashMap<String, List<String>>();
        for (String file : List.of("dialogue-turns.txt", "dialogue-context.txt")) try (var in = Objects.requireNonNull(getClass().getResourceAsStream("/corpus/" + file))) {
            List<String> current = null;
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                if (line.startsWith("## ")) talks.put(line.substring(3), current = new ArrayList<>());
                else if (!line.isBlank() && !line.startsWith("#")) Objects.requireNonNull(current).add(line);
            }
        }
        assertThat(talks).hasSizeGreaterThanOrEqualTo(60);
        // Mỗi hội thoại chạy thêm một lần với dấu tách rời khỏi chữ, như một số bàn phím gửi lên
        return talks.entrySet().stream().flatMap(t -> Stream.of(
                DynamicTest.dynamicTest(t.getKey(), () -> play(t.getValue(), Normalizer.Form.NFC)),
                DynamicTest.dynamicTest(t.getKey() + " (dấu rời)", () -> play(t.getValue(), Normalizer.Form.NFD))));
    }

    private void play(List<String> lines, Normalizer.Form form) {
        clock.set(Instant.parse("2026-12-16T03:00:00Z"));
        String chat = UUID.randomUUID().toString(), said = "", reply = "";
        final String sentTo = chat;
        for (String line : lines) {
            String rest = line.substring(2);
            switch (line.charAt(0)) {
                case '>' -> {
                    int before = tg.sent.size();
                    bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "T", Normalizer.normalize(rest, form)));
                    var all = new StringBuilder();
                    for (int i = before; i < tg.sent.size(); i++)
                        if (tg.sent.get(i).chatId().equals(chat) && !tg.sent.get(i).message().text().startsWith("Chào T!")) all.append(tg.sent.get(i).message().text()).append(' ');
                    said = rest;
                    reply = ChatLanguage.fold(all.toString().replaceAll("\\s+", " "));
                    clock.advance(Duration.ofSeconds(20));
                }
                case '~' -> {
                    int before = tg.sent.size();
                    clock.set(Instant.parse(rest));
                    scheduler.tick();
                    said = "tới " + rest;
                    reply = ChatLanguage.fold(String.join(" ", tg.sent.subList(before, tg.sent.size()).stream().filter(m -> m.chatId().equals(sentTo)).map(m -> m.message().text()).toList()).replaceAll("\\s+", " "));
                }
                case '<' -> assertThat(Pattern.compile(rest).matcher(reply).find()).as("“%s” → %s, cần %s", said, reply, rest).isTrue();
                case '=' -> {
                    for (String want : rest.split(" "))
                        assertThat(db.queryForObject("select count(*) from " + TABLES.get(want.charAt(0)) + " where user_id=(select user_id from channel_account where external_user_id=?)", Long.class, chat))
                                .as("Sau “%s”: %s (%s)", said, want, reply).isEqualTo(Long.parseLong(want.substring(1)));
                }
                default -> throw new IllegalArgumentException(line);
            }
        }
    }
}
