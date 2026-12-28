package vn.botnhacviec.voicereply.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.voicereply.constants.VoiceConstants;
import vn.botnhacviec.voicereply.constants.VoicePatterns;
import vn.botnhacviec.voicereply.domain.VoiceSetting;
import vn.botnhacviec.voicereply.repository.VoiceSettingRepository;
import vn.botnhacviec.voicereply.service.SpeechSynthesisService;
import vn.botnhacviec.voicereply.service.VoiceReplyService;
import vn.botnhacviec.voicereply.utils.SpokenTextFormatter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Service
public class VoiceReplyServiceImpl implements VoiceReplyService {

    private static final Logger log = LoggerFactory.getLogger(VoiceReplyServiceImpl.class);

    private final VoiceSettingRepository settings;
    private final SpeechSynthesisService speech;
    private final TimeProvider time;
    /** Chỉ nằm trong bộ nhớ, để “đọc lại” và “gửi chữ cái đó”. */
    private final Map<Long, String> lastReplies = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, String> eldest) {
            return size() > VoiceConstants.REMEMBERED;
        }
    };

    public VoiceReplyServiceImpl(VoiceSettingRepository settings, SpeechSynthesisService speech, TimeProvider time) {
        this.settings = settings;
        this.speech = speech;
        this.time = time;
    }

    @Override
    @Transactional(readOnly = true)
    public VoiceSetting setting(long userId) {
        return settings.findById(userId).orElseGet(() -> new VoiceSetting(userId));
    }

    @Override
    @Transactional
    public void change(long userId, Consumer<VoiceSetting> change) {
        var setting = setting(userId);
        change.accept(setting);
        settings.save(setting);
    }

    @Override
    public boolean ready() {
        return speech.ready();
    }

    @Override
    public String last(long accountId) {
        synchronized (lastReplies) {
            return lastReplies.getOrDefault(accountId, "");
        }
    }

    @Override
    public void afterReply(UserContext context, ChannelAdapter adapter, String chatId, List<String> replies, boolean spoken) {
        if (replies.isEmpty()) return;
        String text = String.join("\n", replies);
        var setting = setting(context.user().getId());
        if (!setting.isEnabled()) return;
        synchronized (lastReplies) {
            lastReplies.put(context.account().getId(), text);
        }
        if (!speech.ready() || !wanted(context, setting, spoken)
                || VoicePatterns.SENSITIVE.matcher(ChatLanguage.fold(text).replace('\n', ' ')).matches()) return;
        speech.speak(SpokenTextFormatter.spoken(text, setting.isHideAmount(), setting.isShortOnly()), setting.getSpeed(),
                setting.getVolume()).ifPresent(audio -> {
            try {
                adapter.sendVoice(chatId, audio);
            } catch (RuntimeException e) {
                log.warn("Gửi tin thoại lỗi: {}", e.getMessage());
            }
        });
    }

    private boolean wanted(UserContext context, VoiceSetting setting, boolean spoken) {
        return switch (setting.getMode()) {
            case ALWAYS -> true;
            case REPLY_TO_VOICE -> spoken;
            case MORNING -> time.nowIn(context.user().zone()).getHour() < VoiceConstants.MORNING_UNTIL_HOUR;
        };
    }
}
