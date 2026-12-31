package vn.botnhacviec.bankfeed.utils;

import vn.botnhacviec.bankfeed.constants.BankFeedConstants;
import vn.botnhacviec.bankfeed.constants.BankFeedMessages;
import vn.botnhacviec.bankfeed.constants.BankFeedPatterns;
import vn.botnhacviec.bankfeed.constants.FeedChannel;
import vn.botnhacviec.bankfeed.domain.BankFeedConnection;
import vn.botnhacviec.bankfeed.domain.BankFeedEvent;
import vn.botnhacviec.bankstatement.utils.MerchantReader;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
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

    /** Tên ngân hàng để nói với người dùng. Tin từ điện thoại có thể không rõ ngân hàng nào. */
    public static String bank(BankFeedConnection connection, BankFeedEvent event) {
        if (event.getBank() != null) return event.getBank();
        return connection.getChannel() == FeedChannel.PHONE ? BankFeedMessages.SOME_BANK : connection.getBank();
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

    /** Tên khoản trong sổ. Tin không ghi nội dung thì gọi theo tên ngân hàng. */
    public static String entryLabel(BankFeedConnection connection, BankFeedEvent event) {
        String label = event.getContent().isBlank() ? "" : label(event);
        return label.isBlank() ? BankFeedMessages.PLAIN_LABEL.formatted(bank(connection, event)) : label;
    }

    public static OutgoingMessage ask(BankFeedConnection connection, BankFeedEvent event, String category) {
        String text = (event.isOutgoing() ? BankFeedMessages.EVENT_OUT.formatted(bank(connection, event), money(event.getAmount()),
                label(event), category == null ? BankFeedMessages.UNKNOWN_CATEGORY : category)
                : BankFeedMessages.EVENT_IN.formatted(bank(connection, event), money(event.getAmount()), label(event)));
        var skip = new Button(BankFeedMessages.SKIP_BUTTON, BUTTON + SKIP + event.getId());
        if (event.isOutgoing() && category == null) return new OutgoingMessage(text, List.of(List.of(skip)));
        String accept = event.isOutgoing() ? BankFeedMessages.ACCEPT_BUTTON.formatted(category) : BankFeedMessages.ACCEPT_ANY_BUTTON;
        return new OutgoingMessage(text, List.of(List.of(new Button(accept, BUTTON + ACCEPT + event.getId()), skip)));
    }

    // ------------------------------------------------------------------ nối

    /** Hỏi nối bằng cách nào. bank null là chưa nói ngân hàng nào. */
    public static OutgoingMessage choose(String intro, boolean phone, boolean sepay) {
        List<List<Button>> rows = new ArrayList<>();
        if (phone) rows.add(List.of(button(BankFeedMessages.ANDROID_BUTTON, BankFeedConstants.ANDROID),
                button(BankFeedMessages.IPHONE_BUTTON, BankFeedConstants.IPHONE)));
        if (sepay) rows.add(List.of(button(BankFeedMessages.SEPAY_BUTTON, BankFeedConstants.SEPAY)));
        return new OutgoingMessage(intro + (sepay ? BankFeedMessages.CHOOSE_SEPAY : ""), rows);
    }

    /** Hướng dẫn cài trên điện thoại. file là đã gửi được tệp cài sẵn, khi đó không cần chép địa chỉ. */
    public static OutgoingMessage phoneGuide(boolean android, boolean file, String url, boolean auto) {
        String guide = file ? BankFeedMessages.ANDROID_FILE + BankFeedMessages.FILE_SECRET
                : (android ? BankFeedMessages.ANDROID : BankFeedMessages.IPHONE).formatted(url) + BankFeedMessages.PHONE_SECRET;
        List<List<Button>> rows = new ArrayList<>();
        if (!file) rows.add(List.of(new Button(BankFeedMessages.COPY_BUTTON, Button.COPY + url)));
        rows.add(List.of(new Button(BankFeedMessages.STEPS_BUTTON, Button.WEB + BankFeedConstants.SETUP_PAGE)));
        if (!auto) rows.add(List.of(button(BankFeedMessages.AUTO_ON_BUTTON, BankFeedConstants.AUTO_KEEP_GUIDE)));
        return new OutgoingMessage(guide, rows);
    }

    public static OutgoingMessage works(boolean auto) {
        String text = BankFeedMessages.PHONE_WORKS.formatted(auto ? BankFeedMessages.WORKS_AUTO : BankFeedMessages.WORKS_ASK);
        return auto ? OutgoingMessage.of(text)
                : new OutgoingMessage(text, List.of(List.of(button(BankFeedMessages.AUTO_ON_BUTTON, BankFeedConstants.AUTO_ON))));
    }

    public static List<List<Button>> autoChoice() {
        return List.of(List.of(button(BankFeedMessages.AUTO_ON_BUTTON, BankFeedConstants.AUTO_ON),
                button(BankFeedMessages.AUTO_OFF_BUTTON, BankFeedConstants.AUTO_OFF)));
    }

    private static Button button(String label, String data) {
        return new Button(label, BUTTON + data);
    }

    /** “rút tiền mặt 2.000.000 đ; chuyển giữa hai tài khoản của bạn 500.000 đ”. Một lần chuyển có hai vế thì chỉ kể một. */
    public static String moved(List<BankFeedEvent> events) {
        return events.stream().filter(e -> e.isOutgoing() || reason(e) != null)
                .map(e -> BankFeedMessages.MOVED_PART.formatted(reason(e) == null ? BankFeedMessages.MOVED_OWN : reason(e), money(e.getAmount())))
                .collect(Collectors.joining("; "));
    }

    private static String reason(BankFeedEvent event) {
        String said = ChatLanguage.fold(event.getContent());
        if (BankFeedPatterns.CASH.matcher(said).find()) return BankFeedMessages.MOVED_CASH;
        if (BankFeedPatterns.SAVING.matcher(said).find()) return BankFeedMessages.MOVED_SAVING;
        return BankFeedPatterns.TOP_UP.matcher(said).find() ? BankFeedMessages.MOVED_WALLET : null;
    }

    public static String lines(List<BankFeedEvent> events) {
        return events.stream().limit(BankFeedConstants.LISTED)
                .map(e -> BankFeedMessages.PENDING_LINE.formatted(day(e), e.isOutgoing() ? "−" : "+", money(e.getAmount()), label(e)))
                .collect(Collectors.joining());
    }
}
