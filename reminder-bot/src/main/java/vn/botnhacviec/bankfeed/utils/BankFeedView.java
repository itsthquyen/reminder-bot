package vn.botnhacviec.bankfeed.utils;

import vn.botnhacviec.bankfeed.constants.BankFeedConstants;
import vn.botnhacviec.bankfeed.constants.BankFeedMessages;
import vn.botnhacviec.bankfeed.constants.BankFeedPatterns;
import vn.botnhacviec.bankfeed.domain.BankFeedConnection;
import vn.botnhacviec.bankfeed.domain.BankFeedEvent;
import vn.botnhacviec.bankstatement.utils.MerchantReader;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.FeatureRouterService;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

import static vn.botnhacviec.language.utils.SpendingText.money;

public final class BankFeedView {

    public static final String ACCEPT = "A";
    public static final String SKIP = "S";
    private static final String BUTTON = FeatureRouterService.BUTTON_PREFIX + FeatureKind.BANK_FEED.key() + ":";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM");

    private BankFeedView() {
    }

    public static String day(BankFeedEvent event) {
        return DAY.format(event.getDay());
    }

    /** Nội dung ngân hàng ghi, bỏ số tài khoản và mã giao dịch dài. */
    public static String label(BankFeedEvent event) {
        String text = MerchantReader.category(event.getContent()) != null ? MerchantReader.merchant(event.getContent())
                : MerchantReader.withoutNumbers(event.getContent());
        return text.isBlank() ? MerchantReader.merchant(event.getContent()) : text;
    }

    public static String sender(BankFeedEvent event) {
        var sender = BankFeedPatterns.SENDER.matcher(MerchantReader.withoutNumbers(event.getContent()));
        return sender.matches() ? sender.group(1) : label(event);
    }

    public static OutgoingMessage ask(BankFeedConnection connection, BankFeedEvent event, String category) {
        String text = (event.isOutgoing() ? BankFeedMessages.EVENT_OUT.formatted(connection.getBank(), money(event.getAmount()),
                label(event), category == null ? BankFeedMessages.UNKNOWN_CATEGORY : category)
                : BankFeedMessages.EVENT_IN.formatted(connection.getBank(), money(event.getAmount()), label(event)));
        var skip = new Button(BankFeedMessages.SKIP_BUTTON, BUTTON + SKIP + event.getId());
        if (event.isOutgoing() && category == null) return new OutgoingMessage(text, List.of(List.of(skip)));
        String accept = event.isOutgoing() ? BankFeedMessages.ACCEPT_BUTTON.formatted(category) : BankFeedMessages.ACCEPT_ANY_BUTTON;
        return new OutgoingMessage(text, List.of(List.of(new Button(accept, BUTTON + ACCEPT + event.getId()), skip)));
    }

    public static String lines(List<BankFeedEvent> events) {
        return events.stream().limit(BankFeedConstants.LISTED)
                .map(e -> BankFeedMessages.PENDING_LINE.formatted(day(e), e.isOutgoing() ? "−" : "+", money(e.getAmount()), label(e)))
                .collect(Collectors.joining());
    }
}
