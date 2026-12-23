package vn.botnhacviec.support;

import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.service.ConversationService;

import java.text.Normalizer;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

/** Diễn lại đoạn hội thoại trong nhóm: “[nhóm] …” mở đầu, “[Lan] …” là Lan nói, câu trơn là người mở đầu nói. */
public class GroupTalkPlayer {

    private static final String GROUP = "[nhóm] ";
    private static final Pattern PERSON = Pattern.compile("^\\[(\\p{L}+)] (.*)$", Pattern.DOTALL);
    /** Tên dùng trong khung hội thoại. Nền tảng chỉ cho bot biết người đã từng nhắn, nên ai có tên trong đoạn thì chào bot trước. */
    private static final List<String> NAMES = List.of("Lan", "Nam", "Huy", "Trang", "Hoa", "Yến", "Mai", "Sơn", "Quân", "Thảo", "Bình", "Vy", "Linh", "Hùng", "Dũng", "Khoa", "Phong", "Tuấn", "Hạnh", "Ngọc", "Minh");

    private final ConversationService bot;
    private final FakeChannelAdapter telegram;
    private final String owner;
    private final String script;
    private final String chat;
    private int before;

    public GroupTalkPlayer(ConversationService bot, FakeChannelAdapter telegram, String owner, String script) {
        this.bot = bot;
        this.telegram = telegram;
        this.owner = owner;
        this.script = script;
        this.chat = "-" + owner;
    }

    public boolean inGroup() {
        return script.startsWith(GROUP);
    }

    public void introduce() {
        send(owner, "An", "/help");
        // Có đoạn gõ không dấu: “giao Binh đặt bánh”
        String plain = Normalizer.normalize(script, Normalizer.Form.NFD).replaceAll("\\p{M}", "").replace('Đ', 'D');
        NAMES.stream().filter(n -> Pattern.compile("\\b" + Normalizer.normalize(n, Normalizer.Form.NFD).replaceAll("\\p{M}", "") + "\\b").matcher(plain).find()).forEach(n -> send(owner + "-" + n, n, "/help"));
    }

    public void lastTurn() {
        before = telegram.sent.size();
    }

    public void say(String turn) {
        String text = turn.startsWith(GROUP) ? turn.substring(GROUP.length()) : turn;
        var person = PERSON.matcher(text);
        if (person.matches()) send(owner + "-" + person.group(1), person.group(1), person.group(2));
        else send(owner, "An", text);
    }

    private void send(String user, String name, String text) {
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, user, chat, false, name, text).withSourceId(UUID.randomUUID().toString()));
    }

    /** Bot nói gì sau câu cuối; rỗng là bot im lặng. */
    public String reply() {
        return telegram.sent.subList(before, telegram.sent.size()).stream().filter(s -> s.chatId().equals(chat)).map(s -> s.message().text()).reduce("", (a, b) -> b);
    }
}
