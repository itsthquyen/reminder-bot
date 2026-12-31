package vn.botnhacviec.briefing;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import vn.botnhacviec.briefing.service.BriefingService;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.daily.service.DailyInfoService;
import vn.botnhacviec.marketprice.service.MarketNewsService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/** Mặc định sáng nào cũng có thời tiết, tin nóng, giá vàng, chứng khoán, không cần bật gì. */
class MorningBriefingTest extends FlowTestBase {

    @Autowired private ConversationService bot;
    @Autowired private BriefingService digest;
    @Autowired private FakeChannelAdapter telegram;
    @Autowired private MutableClock clock;
    @MockitoBean private DailyInfoService daily;
    @MockitoBean private MarketNewsService market;

    private String chat;

    @BeforeEach
    void yesterdayEvening() {
        chat = UUID.randomUUID().toString();
        clock.set(Instant.parse("2026-12-15T13:00:00Z"));
        when(daily.reply(anyLong(), any(), any())).thenReturn(Optional.empty());
        when(daily.morning(anyLong(), any(), anyBoolean())).thenReturn("🌤 Thời tiết Hà Nội\n📰 Tin nóng hôm nay");
        when(market.morning(any())).thenReturn("💰 Giá vàng\n📈 Chứng khoán");
        say("chào");
    }

    private void say(String text) {
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "An", text).withSourceId(UUID.randomUUID().toString()));
    }

    private void morning() {
        clock.set(Instant.parse("2026-12-16T00:01:00Z")); // 07:01 giờ Việt Nam
        digest.run();
    }

    @Test
    void newPeopleGetTheNewsEvenWithNothingToDo() {
        morning();
        assertThat(telegram.last(chat).text()).contains("Chào buổi sáng", "chưa có việc nào", "Thời tiết Hà Nội", "Tin nóng", "Giá vàng", "Chứng khoán");
        int sent = telegram.to(chat).size();
        clock.advance(Duration.ofMinutes(1));
        digest.run();
        assertThat(telegram.to(chat)).hasSize(sent);
    }

    @Test
    void remindersComeFirst() {
        say("nhắc tôi mai 9h họp nhóm");
        morning();
        assertThat(telegram.last(chat).text()).containsSubsequence("09:00 — Họp nhóm", "Thời tiết Hà Nội", "Giá vàng");
    }

    @Test
    void whoeverTurnedItOffStaysQuiet() {
        say("/tomtat tat");
        int sent = telegram.to(chat).size();
        morning();
        assertThat(telegram.to(chat)).hasSize(sent);
    }

    @Test
    void nothingToSayMeansNoMessage() {
        when(daily.morning(anyLong(), any(), anyBoolean())).thenReturn("");
        when(market.morning(any())).thenReturn("");
        int sent = telegram.to(chat).size();
        morning();
        assertThat(telegram.to(chat)).hasSize(sent);
    }
}
