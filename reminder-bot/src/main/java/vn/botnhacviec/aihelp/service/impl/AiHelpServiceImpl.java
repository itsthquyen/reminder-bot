package vn.botnhacviec.aihelp.service.impl;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.aihelp.constants.AiHelpConstants;
import vn.botnhacviec.aihelp.domain.AiRequest;
import vn.botnhacviec.aihelp.domain.AiSetting;
import vn.botnhacviec.aihelp.repository.AiRequestRepository;
import vn.botnhacviec.aihelp.repository.AiSettingRepository;
import vn.botnhacviec.aihelp.service.AiHelpService;
import vn.botnhacviec.note.client.ClaudeClient;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

@Service
@Transactional
public class AiHelpServiceImpl implements AiHelpService {

    private final AiSettingRepository settings;
    private final AiRequestRepository requests;
    private final ObjectProvider<ClaudeClient> claude;
    /** Trần cho cả bot mỗi tháng, để hóa đơn không vượt ngoài dự tính. */
    private final int monthlyLimit;

    public AiHelpServiceImpl(AiSettingRepository settings, AiRequestRepository requests, ObjectProvider<ClaudeClient> claude,
            @Value("${app.ai.monthly-limit:" + AiHelpConstants.MONTHLY_LIMIT + "}") int monthlyLimit) {
        this.settings = settings;
        this.requests = requests;
        this.claude = claude;
        this.monthlyLimit = monthlyLimit;
    }

    @Override
    public boolean available() {
        // Chủ bot tắt AI thì không có ClaudeClient nào
        var client = claude.getIfAvailable();
        return client != null && client.available();
    }

    @Override
    @Transactional(readOnly = true)
    public AiSetting setting(long userId) {
        return settings.findById(userId).orElseGet(() -> new AiSetting(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean undecided(long userId) {
        return settings.findById(userId).isEmpty();
    }

    @Override
    public void change(long userId, Consumer<AiSetting> change) {
        var setting = setting(userId);
        change.accept(setting);
        settings.save(setting);
    }

    @Override
    @Transactional(readOnly = true)
    public long usedToday(long userId, LocalDate today) {
        return requests.countByUserIdAndAskedOn(userId, today);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean allowed(long userId, LocalDate today) {
        return usedToday(userId, today) < setting(userId).getDailyLimit()
                && requests.countByAskedOnGreaterThanEqual(today.withDayOfMonth(1)) < monthlyLimit;
    }

    @Override
    public void record(long userId, LocalDate today, String masked, boolean understood) {
        var request = new AiRequest(userId, today, masked);
        request.setUnderstood(understood);
        requests.save(request);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AiRequest> history(long userId) {
        return requests.findByUserIdOrderByIdDesc(userId);
    }

    @Override
    public void clearHistory(long userId) {
        requests.deleteByUserId(userId);
    }
}
