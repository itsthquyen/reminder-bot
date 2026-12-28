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
import vn.botnhacviec.debt.dto.DebtView;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.note.client.ClaudeClient;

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
        var command = ask(masked);
        help.record(message.userId(), message.today(), masked.text(), command.isPresent());
        // AI không được tự nghĩ ra số tiền
        return command.filter(c -> !MONEY_COMMAND.matcher(ChatLanguage.fold(c)).matches() || sameAmount(masked.text(), c))
                .map(c -> Suggestion.of(AiHelpCodes.COMMAND, c));
    }

    private Optional<String> ask(OutboundMasker.Masked masked) {
        try {
            return claude.getObject().answer(AiHelpMessages.PROMPT, AiHelpMessages.QUESTION.formatted(masked.text()), "",
                    AiHelpMessages.NOTHING).map(String::strip)
                    .filter(a -> !a.contains("\n") && a.length() <= AiHelpConstants.MAX_COMMAND
                            && !ChatLanguage.fold(a).startsWith(ChatLanguage.fold(AiHelpMessages.NOTHING)))
                    .map(masked::restore).filter(c -> ALLOWED.matcher(ChatLanguage.fold(c)).matches());
        } catch (RuntimeException e) {
            log.warn("Hỏi AI lỗi: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private static boolean sameAmount(String said, String command) {
        var a = MoneyWordsReader.first(said);
        var b = MoneyWordsReader.first(command);
        return a.isPresent() && b.isPresent() && a.getAsLong() == b.getAsLong();
    }
}
