package vn.botnhacviec.aihelp.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import vn.botnhacviec.aihelp.constants.AiHelpCodes;
import vn.botnhacviec.aihelp.constants.AiHelpConstants;
import vn.botnhacviec.aihelp.constants.AiHelpMessages;
import vn.botnhacviec.aihelp.dto.Suggestion;
import vn.botnhacviec.aihelp.service.AiHelpService;
import vn.botnhacviec.aihelp.service.PhraseGuesser;
import vn.botnhacviec.aihelp.utils.OutboundMasker;
import vn.botnhacviec.aihelp.utils.PhraseTemplates;
import vn.botnhacviec.debt.dto.DebtView;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.note.client.ClaudeClient;
import vn.botnhacviec.note.dto.AiTask;

import java.util.Optional;

import static vn.botnhacviec.aihelp.constants.HardPhrasePatterns.*;

/**
 * Hỏi Claude khi mọi cách khác đều chịu. Chỉ chạy khi chủ bot và chính người dùng cùng bật, còn lượt,
 * và câu không có mật khẩu. AI chỉ trả về một câu lệnh trong danh sách cho phép, người dùng đồng ý mới chạy.
 */
@Service("aiGuesser")
public class AiGuesserImpl implements PhraseGuesser {

    private static final Logger log = LoggerFactory.getLogger(AiGuesserImpl.class);

    private final AiHelpService help;
    private final ObjectProvider<ClaudeClient> claude;
    private final DebtLedgerService debts;

    public AiGuesserImpl(AiHelpService help, ObjectProvider<ClaudeClient> claude, DebtLedgerService debts) {
        this.help = help;
        this.claude = claude;
        this.debts = debts;
    }

    @Override
    public Optional<Suggestion> guess(FeatureMessage message) {
        if (!help.available() || message.text().length() > AiHelpConstants.MAX_TEXT || ChatLanguage.sensitive(message.text())
                || SECRET.matcher(message.folded()).matches()) return Optional.empty();
        var setting = help.setting(message.userId());
        boolean money = MoneyWordsReader.first(message.text()).isPresent();
        if (!setting.isEnabled() || setting.isExcludeMoney() && money || !help.allowed(message.userId(), message.today())) return Optional.empty();
        var masked = OutboundMasker.mask(message.text(), debts.all(message.userId()).stream().map(DebtView::name).toList());
        var answer = ask(masked);
        help.record(message.userId(), message.today(), masked.text(), answer.isPresent());
        // AI không được tự nghĩ ra số tiền
        return answer.filter(a -> !MONEY_COMMAND.matcher(ChatLanguage.fold(a)).matches() || knownAmount(masked.text(), a))
                .map(a -> Suggestion.of(AiHelpCodes.COMMAND, masked.restore(a)).learning(PhraseTemplates.of(masked.text(), a)));
    }

    /** Câu lệnh AI trả về, tên vẫn còn che. Rỗng khi không phải một câu lệnh được phép. */
    private Optional<String> ask(OutboundMasker.Masked masked) {
        try {
            return claude.getObject().ask(new AiTask(null, AiHelpMessages.PROMPT, AiHelpMessages.QUESTION.formatted(masked.text()))).map(String::strip)
                    .filter(a -> !a.contains("\n") && a.length() <= AiHelpConstants.MAX_COMMAND
                            && !ChatLanguage.fold(a).startsWith(ChatLanguage.fold(AiHelpMessages.NOTHING)))
                    .filter(a -> ALLOWED.matcher(ChatLanguage.fold(masked.restore(a))).matches());
        } catch (RuntimeException e) {
            log.warn("Hỏi AI lỗi: {}", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    /** “200 cành” thì bộ đọc tiền chỉ thấy số 200; khi đó ít nhất con số AI trả về phải có trong câu, và người dùng còn xác nhận lại. */
    private static boolean knownAmount(String said, String command) {
        var a = MoneyWordsReader.first(said);
        var b = MoneyWordsReader.first(command);
        if (a.isPresent() && a.getAsLong() >= AiHelpConstants.CLEAR_AMOUNT) return b.isPresent() && a.getAsLong() == b.getAsLong();
        return PhraseTemplates.numbersWithin(command, said);
    }
}
