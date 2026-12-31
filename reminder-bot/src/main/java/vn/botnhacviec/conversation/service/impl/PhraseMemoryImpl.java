package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.aihelp.dto.PhraseLesson;
import vn.botnhacviec.aihelp.service.PhraseMemory;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.domain.ChatLesson;
import vn.botnhacviec.conversation.repository.ChatLessonRepository;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.util.List;

/** Cất chung bảng với các câu người dùng tự dạy, nên /dahoc xem được và /quen bỏ được. */
@Service
public class PhraseMemoryImpl implements PhraseMemory {

    private final ChatLessonRepository repository;
    private final CryptoService crypto;

    public PhraseMemoryImpl(ChatLessonRepository repository, CryptoService crypto) {
        this.repository = repository;
        this.crypto = crypto;
    }

    @Override
    @Transactional
    public void remember(long userId, PhraseLesson lesson) {
        if (lesson.phrase().length() > ConversationLimits.MAX_AI_PHRASE || lesson.command().length() > ConversationLimits.MAX_MEANING
                || ChatLanguage.password(lesson.phrase())) return;
        var known = byAi(userId);
        known.stream().filter(l -> crypto.decryptText(l.triggerEnc()).equals(lesson.phrase())).forEach(l -> repository.deleteById(l.id()));
        if (known.size() >= ConversationLimits.MAX_AI_PHRASES) repository.deleteById(known.getLast().id());
        repository.save(new ChatLesson(userId, crypto.encryptText(lesson.phrase()), crypto.encryptText(lesson.command()), true));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PhraseLesson> lessons(long userId) {
        return byAi(userId).stream().map(l -> new PhraseLesson(crypto.decryptText(l.triggerEnc()), crypto.decryptText(l.meaningEnc()))).toList();
    }

    private List<ChatLesson> byAi(long userId) {
        return repository.findByUserIdOrderByIdDesc(userId).stream().filter(ChatLesson::byAi).toList();
    }
}
