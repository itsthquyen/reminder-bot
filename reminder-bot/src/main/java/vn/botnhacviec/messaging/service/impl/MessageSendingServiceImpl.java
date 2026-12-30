package vn.botnhacviec.messaging.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.messaging.constants.MessageSendingMessages;
import vn.botnhacviec.messaging.constants.MessageSendingPatterns;
import vn.botnhacviec.messaging.domain.PendingChoice;
import vn.botnhacviec.messaging.repository.PendingChoiceRepository;
import vn.botnhacviec.messaging.service.MessageSendingService;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class MessageSendingServiceImpl implements MessageSendingService {

    private static final Duration CHOICE_TTL = Duration.ofHours(24);

    private final PendingChoiceRepository choices;
    private final TimeProvider time;
    private final TransactionTemplate tx;

    public MessageSendingServiceImpl(PendingChoiceRepository choices, TimeProvider time, TransactionTemplate tx) {
        this.choices = choices;
        this.time = time;
        this.tx = tx;
    }

    @Override
    public void send(ChannelAdapter adapter, String chatId, Long accountId, OutgoingMessage m) {
        if (adapter.supportsButtons() || m.buttons().isEmpty() || accountId == null || onlyShortcuts(m)) {
            adapter.send(chatId, adapter.supportsButtons() ? m : OutgoingMessage.of(m.text()));
            return;
        }
        List<String> data = new ArrayList<>();
        StringBuilder sb = new StringBuilder(m.text()).append(MessageSendingMessages.TRA_LOI_BANG_SO);
        int i = 1;
        for (List<OutgoingMessage.Button> row : m.buttons()) {
            for (OutgoingMessage.Button b : row) {
                if (b.data().startsWith(OutgoingMessage.Button.WEB)) continue;
                if (i > 1) {
                    sb.append(" · ");
                }
                sb.append(i++).append(" = ").append(b.label());
                data.add(b.data());
            }
        }
        adapter.send(chatId, OutgoingMessage.of(sb.toString()));
        tx.executeWithoutResult(s -> choices.save(new PendingChoice(accountId, data, time.now()
                .plus(data.stream()
                .anyMatch(d->d.startsWith("batch:")||d.startsWith("spend:")||d.startsWith("del:"))?Duration.ofMinutes(5):CHOICE_TTL))));
    }

    /** Nút sửa nhanh chỉ để tiện tay; hiện thành “1 = …” dưới mỗi khoản thì rối. */
    private static boolean onlyShortcuts(OutgoingMessage m) {
        return m.buttons().stream().flatMap(List::stream).allMatch(b -> b.data().startsWith(MessageSendingPatterns.SHORTCUT_PREFIX)
                || b.data().startsWith(OutgoingMessage.Button.WEB));
    }

    @Override
    public void clearChoices(Long accountId) {
        tx.executeWithoutResult(s->choices.deleteById(accountId));
    }

    @Override
    public Optional<String> resolveChoice(Long accountId, String text) {
        if (text == null || !MessageSendingPatterns.ONE_DIGIT.matcher(text.strip()).matches()) {
            return Optional.empty();
        }
        int n = Integer.parseInt(text.strip());
        return tx.execute(s -> choices.findById(accountId).flatMap(c -> {
            var selected=c.pick(n,time.now());
            choices.delete(c);
            return selected;
        }));
    }
}
