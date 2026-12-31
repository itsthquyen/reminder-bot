package vn.botnhacviec.briefing;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.briefing.service.MorningInfoService;
import vn.botnhacviec.briefing.service.MorningPart;
import vn.botnhacviec.briefing.service.impl.BriefingServiceImpl;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.personalitem.service.PersonalItemService;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.repository.AppUserRepository;
import vn.botnhacviec.user.repository.ChannelAccountRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Tin buổi sáng hỏng giữa chừng thì phải trả lại bản gom tin nóng, không thì sáng đó mất luôn. */
class MorningPartFailureTest {

    private final List<String> heard = new ArrayList<>();

    private final MorningPart news = new MorningPart() {
        @Override
        public boolean replacesNews(long userId) {
            return true;
        }

        @Override
        public Optional<Held> hold(AppUser user, Instant now) {
            return Optional.of(new Held(OutgoingMessage.of("📰 Tin nóng"), () -> heard.add("đã gửi"), () -> heard.add("trả lại")));
        }
    };

    @Test
    void theDigestIsGivenBackWhenTheMorningMessageBreaks() {
        var an = new AppUser("An", "Asia/Ho_Chi_Minh", LocalTime.of(7, 0), Instant.EPOCH);
        ReflectionTestUtils.setField(an, "id", 1L);
        var users = mock(AppUserRepository.class);
        when(users.findByDigestTimeIsNotNullOrBriefingMorningIsNotNull()).thenReturn(List.of(an));
        var info = mock(MorningInfoService.class);
        when(info.text(any(), anyBoolean())).thenReturn("");
        var reminders = mock(ReminderService.class);
        when(reminders.today(an)).thenThrow(new IllegalStateException("cơ sở dữ liệu đang khởi động lại"));
        var time = new TimeProvider(Clock.fixed(Instant.parse("2026-12-16T00:01:00Z"), ZoneOffset.UTC));
        var briefing = new BriefingServiceImpl(users, mock(ChannelAccountRepository.class), reminders, mock(ChannelRegistry.class), time,
                mock(TransactionTemplate.class), mock(AccountGuardService.class), mock(PersonalItemService.class), info, List.of(news));

        assertThat(briefing.run()).isZero();
        assertThat(heard).containsExactly("trả lại");
    }
}
