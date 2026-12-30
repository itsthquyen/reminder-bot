package vn.botnhacviec.channel.telegram;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** Bảng, nút màu, mốc giờ và trả lời riêng: Telegram không nhận kiểu mới thì vẫn có chữ thường. */
class TelegramNewLookTest {

    private static final OutgoingMessage REPORT = OutgoingMessage.of("Tổng chi 90k").withTable(
            new OutgoingMessage.Table(List.of("Nhóm", "Kỳ này"), List.of(List.of("Ăn & uống <tối>", "90.000 đ"))));
    private final TelegramApiClient api = Mockito.mock(TelegramApiClient.class);
    private final TelegramAdapter adapter = new TelegramAdapter(api, "https://bot.example.com/");

    @Test
    void sendsTableAndEscapesUserText() {
        adapter.send("42", REPORT);
        verify(api).sendRichMessage(eq("42"), contains("<td>Ăn &amp; uống &lt;tối&gt;</td><td align=\"right\">90.000 đ</td>"), any());
        verify(api, never()).sendMessage(anyString(), anyString(), any(), any());
    }

    @Test
    void fallsBackToPlainTextWhenTablesAreRefused() {
        doThrow(new TelegramApiException(400, "Bad Request", null, false)).when(api).sendRichMessage(anyString(), anyString(), any());
        adapter.send("42", REPORT);
        verify(api).sendMessage(eq("42"), eq("Tổng chi 90k"), any(), any());
    }

    @Test
    void networkErrorIsRetriedLaterInsteadOfSendingTwice() {
        doThrow(new TelegramApiException(0, "timeout", null, true)).when(api).sendRichMessage(anyString(), anyString(), any());
        assertThatThrownBy(() -> adapter.send("42", REPORT)).isInstanceOf(ChannelException.class);
        verify(api, never()).sendMessage(anyString(), anyString(), any(), any());
    }

    @Test
    void coloursOnlyDecidingButtonsAndOpensThePage() {
        var message = new OutgoingMessage("x", List.of(List.of(new Button("Lưu cả 2 khoản", "a"), new Button("🗑️ Xác nhận xóa", "b"),
                new Button("🗑️ Xóa", "c")), List.of(new Button("Web", Button.WEB + "/finance"))));
        assertThat(TelegramFormat.rows(message, "https://bot.example.com")).isEqualTo(List.of(
                List.of(Map.of("text", "Lưu cả 2 khoản", "callback_data", "a", "style", "success"),
                        Map.of("text", "🗑️ Xác nhận xóa", "callback_data", "b", "style", "danger"), Map.of("text", "🗑️ Xóa", "callback_data", "c")),
                List.of(Map.of("text", "Web", "web_app", Map.of("url", "https://bot.example.com/app/?go=%2Ffinance")))));
        assertThat(TelegramFormat.rows(message, null)).hasSize(1);
    }

    @Test
    void marksTheTimeInsideTheText() {
        Instant at = Instant.parse("2026-12-31T02:00:00Z");
        var marks = TelegramFormat.entities("⏰ 09:00 · Thứ Năm", OutgoingMessage.of("⏰ 09:00 · Thứ Năm")
                .withMoments(List.of(new OutgoingMessage.Moment("09:00", at), new OutgoingMessage.Moment("không có", at))));
        assertThat(marks).containsExactly(Map.of("type", "date_time", "offset", 2, "length", 5, "unix_time", at.getEpochSecond(), "date_time_format", ""));
    }

    @Test
    void headlinesOpenTheirPagesAndPlainChannelsShowTheAddress() {
        var message = OutgoingMessage.of("Tin sáng\n• Bão số 9\nBáo A\n• Bão số 9\nBáo B")
                .withLinks(List.of(new OutgoingMessage.Link("Bão số 9", "https://a.vn/1"), new OutgoingMessage.Link("Bão số 9", "https://b.vn/2")));
        assertThat(TelegramFormat.entities(message.text(), message)).containsExactly(
                Map.of("type", "text_link", "offset", 11, "length", 8, "url", "https://a.vn/1"), Map.of("type", "text_link", "offset", 28, "length", 8, "url", "https://b.vn/2"));
        assertThat(message.plainText()).isEqualTo("Tin sáng\n• Bão số 9\nhttps://a.vn/1\nBáo A\n• Bão số 9\nhttps://b.vn/2\nBáo B");
    }

    @Test
    void privateReplyFallsBackToAToast() {
        var press = IncomingMessage.callback(Channel.TELEGRAM, "1", "-100", "Lan", "cb", "team:mine", "5", "x");
        adapter.whisper(press, "Việc của bạn");
        verify(api).sendPrivately("cb", "Việc của bạn");
        doThrow(new TelegramApiException(400, "Bad Request", null, false)).when(api).sendPrivately(anyString(), anyString());
        adapter.whisper(press, "a".repeat(300));
        verify(api).answerCallbackQuery("cb", "a".repeat(190) + "…");
    }
}
