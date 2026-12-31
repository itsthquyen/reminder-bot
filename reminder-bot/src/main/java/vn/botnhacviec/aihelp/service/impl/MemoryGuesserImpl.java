package vn.botnhacviec.aihelp.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.aihelp.constants.AiHelpCodes;
import vn.botnhacviec.aihelp.constants.AiHelpConstants;
import vn.botnhacviec.aihelp.constants.HardPhrasePatterns;
import vn.botnhacviec.aihelp.dto.Suggestion;
import vn.botnhacviec.aihelp.service.PhraseGuesser;
import vn.botnhacviec.aihelp.service.PhraseMemory;
import vn.botnhacviec.aihelp.utils.OutboundMasker;
import vn.botnhacviec.aihelp.utils.PhraseTemplates;
import vn.botnhacviec.debt.dto.DebtView;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.util.Optional;

/** Câu người dùng đã xác nhận trước đây. Không gửi gì ra ngoài, nên vẫn chạy khi AI tắt hoặc hết lượt. */
@Service("memoryGuesser")
public class MemoryGuesserImpl implements PhraseGuesser {

    private final PhraseMemory memory;
    private final DebtLedgerService debts;

    public MemoryGuesserImpl(PhraseMemory memory, DebtLedgerService debts) {
        this.memory = memory;
        this.debts = debts;
    }

    @Override
    public Optional<Suggestion> guess(FeatureMessage message) {
        if (message.text().length() > AiHelpConstants.MAX_TEXT) return Optional.empty();
        var lessons = memory.lessons(message.userId());
        if (lessons.isEmpty()) return Optional.empty();
        var masked = OutboundMasker.mask(message.text(), debts.all(message.userId()).stream().map(DebtView::name).toList());
        return lessons.stream().flatMap(lesson -> PhraseTemplates.apply(lesson, masked.text()).stream()).map(masked::restore)
                .filter(command -> HardPhrasePatterns.ALLOWED.matcher(ChatLanguage.fold(command)).matches()).findFirst()
                .map(command -> Suggestion.of(AiHelpCodes.COMMAND, command));
    }
}
