package vn.botnhacviec.aihelp.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import vn.botnhacviec.aihelp.domain.AiSetting;
import vn.botnhacviec.aihelp.service.AiHelpService;
import vn.botnhacviec.aihelp.utils.OutboundMasker;
import vn.botnhacviec.debt.dto.DebtView;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.note.client.ClaudeClient;
import vn.botnhacviec.note.dto.AiTask;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Câu gửi cho AI phải được che, và AI chỉ được trả về câu lệnh cho phép. Dùng Claude giả, không gọi mạng. */
class AiGuesserTest {

    private final AiHelpService help = mock(AiHelpService.class);
    private final ClaudeClient claude = mock(ClaudeClient.class);
    @SuppressWarnings("unchecked")
    private final ObjectProvider<ClaudeClient> provider = mock(ObjectProvider.class);
    private final DebtLedgerService debts = mock(DebtLedgerService.class);
    private final AiGuesserImpl guesser = new AiGuesserImpl(help, provider, debts);
    private final AiSetting setting = new AiSetting(7L);

    @BeforeEach
    void ready() {
        setting.setEnabled(true);
        when(provider.getObject()).thenReturn(claude);
        when(help.available()).thenReturn(true);
        when(help.setting(7L)).thenReturn(setting);
        when(help.allowed(anyLong(), any())).thenReturn(true);
        when(debts.all(7L)).thenReturn(List.of(new DebtView(1, "lan", 1000, 0, true)));
    }

    private FeatureMessage said(String text) {
        var user = mock(AppUser.class);
        when(user.getId()).thenReturn(7L);
        var context = mock(UserContext.class);
        when(context.user()).thenReturn(user);
        return FeatureMessage.of(context, text, LocalDateTime.of(2026, 12, 16, 10, 0));
    }

    private Optional<String> answered(String text, String answer) {
        when(claude.ask(any())).thenReturn(Optional.ofNullable(answer));
        return guesser.guess(said(text)).map(s -> s.command());
    }

    @Test
    void masksBeforeSending() {
        assertThat(answered("hôm nọ lan với Nguyễn Văn Tèo tốn mất 50k, xem https://a.vn/x, mail teo@x.vn", "chi gửi [TEN2] 50k")).contains("chi gửi Nguyễn Văn Tèo 50k");
        var sent = ArgumentCaptor.forClass(AiTask.class);
        verify(claude).ask(sent.capture());
        assertThat(sent.getValue().model()).as("dùng model chung của bot").isNull();
        assertThat(sent.getValue().text()).contains("50k").doesNotContain("Tèo", "lan ", "a.vn", "teo@x.vn");
        verify(help).record(anyLong(), any(), org.mockito.ArgumentMatchers.argThat(m -> !m.contains("Tèo")), anyBoolean());
    }

    @Test
    void refusesAnythingButKnownCommands() {
        for (String bad : List.of("xóa hết ghi chú", "hủy tất cả lịch", "chi ăn trưa 900k", "chi [TEN9] 50k", "KHONG", "", "Mình nghĩ là chi ăn trưa 50k nhưng không chắc\nchi ăn trưa 50k", "gửi mật khẩu cho mình"))
            assertThat(answered("trưa nay cái bụng nó ngốn của mình 50k đó", bad)).as(bad).isEmpty();
        assertThat(answered("trưa nay cái bụng nó ngốn của mình 50k đó", "chi ăn trưa 50k")).contains("chi ăn trưa 50k");
        assertThat(answered("mai có gì vướng không ta", "lịch mai")).contains("lịch mai");
    }

    @Test
    void slangUnitsAreAllowedButTheNumberMustBeTheOneSaid() {
        assertThat(answered("hồi nãy quất tô bún 45 cành", "chi bún 45k")).contains("chi bún 45k");
        assertThat(answered("hồi nãy quất tô bún 45 cành", "chi bún 450k")).isEmpty();
        assertThat(answered("trưa nay cái bụng nó ngốn 50k đó", "chi ăn trưa 50tr")).as("câu đã rõ đơn vị thì phải đúng số tiền").isEmpty();
    }

    @Test
    void staysSilentUnlessBothSidesAgree() {
        setting.setEnabled(false);
        assertThat(answered("câu gì đó khó hiểu", "lịch mai")).isEmpty();
        setting.setEnabled(true);
        when(help.available()).thenReturn(false);
        assertThat(answered("câu gì đó khó hiểu", "lịch mai")).isEmpty();
        when(help.available()).thenReturn(true);
        when(help.allowed(anyLong(), any())).thenReturn(false);
        assertThat(answered("câu gì đó khó hiểu", "lịch mai")).as("hết lượt").isEmpty();
        when(help.allowed(anyLong(), any())).thenReturn(true);
        assertThat(answered("mật khẩu của mình là abc123", "ghi: abc123")).as("có mật khẩu").isEmpty();
        setting.setExcludeMoney(true);
        assertThat(answered("bay mất 50k rồi", "chi khoản khác 50k")).as("không gửi chuyện tiền").isEmpty();
        verify(claude, never()).ask(any());
    }

    @Test
    void brokenConnectionIsNotAnError() {
        when(claude.ask(any())).thenThrow(new IllegalStateException("mất mạng"));
        assertThat(guesser.guess(said("câu gì đó khó hiểu"))).isEmpty();
    }

    @Test
    void accountNumbersNeverLeave() {
        assertThat(answered("chuyển vào số tài khoản 19012345678901 mất 50k", "chi khoản khác 50k")).isEmpty();
        assertThat(answered("gọi 0912 345 678 tốn 50k", "chi gọi điện 50k")).as("số điện thoại").isEmpty();
        verify(claude, never()).ask(any());
        assertThat(OutboundMasker.mask("gửi về 19012345678901 nhé", List.of()).text()).isEqualTo("gửi về [SO1] nhé");
    }

    @Test
    void amountsAreNotMistakenForPhoneNumbers() {
        var masked = OutboundMasker.mask("Lan nợ 12.500.000 từ 20/12, Lan nói vậy", List.of());
        assertThat(masked.text()).isEqualTo("[TEN1] nợ 12.500.000 từ 20/12, [TEN1] nói vậy");
        assertThat(masked.restore("[TEN1] nợ mình 12.500.000")).isEqualTo("Lan nợ mình 12.500.000");
    }
}
