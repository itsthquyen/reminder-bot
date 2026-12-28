package vn.botnhacviec.conversation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage.Mention;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;
import vn.botnhacviec.team.domain.Task;
import vn.botnhacviec.team.repository.TaskRepository;
import vn.botnhacviec.user.repository.ChannelAccountRepository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;

/** Nói thường với bot trong nhóm: chỉ phản hồi khi được gọi tên, và giữ nguyên quyền như các lệnh. */
class GroupTalkTest extends FlowTestBase {
    @Autowired ConversationService bot;
    @Autowired FakeChannelAdapter tg;
    @Autowired MutableClock clock;
    @Autowired TaskRepository tasks;
    @Autowired ChannelAccountRepository accounts;

    private String group, minh, nam, handle;

    @BeforeEach
    void setUp() {
        clock.set(Instant.parse("2026-12-16T03:00:00Z"));
        long base = ThreadLocalRandom.current().nextLong(1_000_000, 1_000_000_000);
        group = "-200" + base;
        minh = String.valueOf(base + 1);
        nam = String.valueOf(base + 2);
        handle = "nam" + nam;
        say(minh, "/tiendo"); // người nhắn đầu tiên là trưởng nhóm
        say(nam, "/tiendo");
    }

    /** Trả về câu bot nói (không dấu), hoặc chuỗi rỗng nếu bot im lặng. */
    private String say(String who, String text) {
        var mentions = new ArrayList<Mention>();
        int at = text.indexOf("@" + handle);
        if (at >= 0) mentions.add(new Mention(at, handle.length() + 1, handle, null, null));
        int before = tg.sent.size();
        bot.handle(new IncomingMessage(Channel.TELEGRAM, who, group, false, who.equals(minh) ? "Minh" : "Nam", who.equals(minh) ? "minh" + minh : handle, "Nhóm BTL",
                text, mentions, null, null, null, null, IncomingMessage.Event.MESSAGE));
        return tg.sent.size() == before ? "" : ChatLanguage.fold(tg.sent.getLast().message().text());
    }

    private List<Task> open(String who) {
        return tasks.findByAssigneeIdAndStatusOrderByDeadlineAscIdAsc(accounts.findByChannelAndExternalUserId(Channel.TELEGRAM, who).orElseThrow().getUserId(), Task.Status.TODO);
    }

    @Test
    void staysSilentUnlessCalled() {
        assertThat(say(minh, "mai 8h họp nhé mọi người")).isEmpty();
        assertThat(say(minh, "giao @" + handle + " làm slide mai 9h")).isEmpty();
        assertThat(say(minh, "robot ơi")).isEmpty();
        assertThat(open(nam)).isEmpty();
    }

    @Test
    void assignsMovesAsksAndCompletes() {
        assertThat(say(minh, "bot ơi giao cho @" + handle + " làm slide thứ 5 20h nhé")).contains("da giao", "lam slide", "20:00 · thu nam 17/12");
        var task = open(nam).getFirst();
        assertThat(task.getTitle()).isEqualTo("Làm slide");

        assertThat(say(minh, "bot ơi dời hạn sang thứ 6 9h")).contains("da doi han #" + task.getId(), "09:00 18/12/2026");
        assertThat(say(minh, "bot ơi dời slide sang thứ 7 10h")).contains("da doi han #" + task.getId(), "10:00 19/12/2026");
        assertThat(say(minh, "bot ơi slide xong chưa?")).contains("#" + task.getId(), "10:00");
        assertThat(say(minh, "bot ơi @" + handle + " làm tới đâu rồi")).contains("lam slide");
        assertThat(say(nam, "bot ơi ai làm slide")).contains("lam slide", handle);
        assertThat(say(nam, "bot ơi tiến độ thế nào rồi")).contains("tien do nhom");
        assertThat(say(nam, "bot ơi còn việc gì")).contains("tien do nhom");

        assertThat(say(nam, "bot ơi mình chưa làm xong slide")).contains("chua doi gi");
        assertThat(open(nam)).hasSize(1);
        assertThat(say(nam, "bot ơi mình làm xong slide rồi")).contains("da xong #" + task.getId());
        assertThat(open(nam)).isEmpty();
    }

    @Test
    void takesOwnTaskAndCancelsOnlyByNumber() {
        assertThat(say(minh, "bot ơi giao cho mình viết báo cáo mai 9h")).contains("da giao", "viet bao cao");
        var task = open(minh).getFirst();
        assertThat(task.getTitle()).isEqualTo("Viết báo cáo");
        assertThat(say(minh, "bot ơi hủy báo cáo")).contains("huy viec " + task.getId(), "chua doi gi");
        assertThat(open(minh)).hasSize(1);
        assertThat(say(nam, "bot ơi hủy việc " + task.getId())).contains("chi nguoi giao viec");
        assertThat(open(minh)).hasSize(1);
        assertThat(say(minh, "bot ơi hủy việc " + task.getId())).contains("da huy");
        assertThat(open(minh)).isEmpty();
    }

    @Test
    void asksWhenUnclear() {
        // Tên lạ thì vẫn đòi @; người bot đã biết tên thì giao được bằng tên thường (kế hoạch 18, mục 26 và 27)
        assertThat(say(minh, "bot ơi giao Tèo làm slide mai 9h")).contains("nhac ten nguoi nhan bang @", "chua giao");
        say(minh, "bot ơi giao cho mình làm slide mở đầu mai 9h");
        say(minh, "bot ơi giao cho mình làm slide kết luận mai 10h");
        assertThat(say(minh, "bot ơi xong slide rồi")).contains("mo dau", "ket luan", "chua doi gi");
        assertThat(open(minh)).hasSize(2);
        assertThat(say(minh, "bot ơi xong poster rồi")).contains("khong thay viec nay");
        assertThat(say(minh, "bot ơi thời tiết sao")).contains("chua hieu");
        assertThat(say(minh, "bot ơi")).contains("/giao");
    }
}
