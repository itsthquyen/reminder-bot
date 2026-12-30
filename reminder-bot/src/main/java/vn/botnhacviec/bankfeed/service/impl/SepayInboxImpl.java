package vn.botnhacviec.bankfeed.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.bankfeed.constants.BankFeedConstants;
import vn.botnhacviec.bankfeed.dto.BankTransaction;
import vn.botnhacviec.bankfeed.dto.EventTrace;
import vn.botnhacviec.bankfeed.dto.SepayTransaction;
import vn.botnhacviec.bankfeed.service.BankFeedService;
import vn.botnhacviec.bankfeed.service.BankIntakeService;
import vn.botnhacviec.bankfeed.service.SepayInbox;
import vn.botnhacviec.common.TimeProvider;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@Service
public class SepayInboxImpl implements SepayInbox {

    private static final Logger log = LoggerFactory.getLogger(SepayInboxImpl.class);
    private static final int DATE_LENGTH = 10;
    /** SePay ghi giờ Việt Nam. */
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final BankFeedService feed;
    private final BankIntakeService intake;
    private final TimeProvider time;
    private final ObjectMapper json;

    public SepayInboxImpl(BankFeedService feed, BankIntakeService intake, TimeProvider time, ObjectMapper json) {
        this.feed = feed;
        this.intake = intake;
        this.time = time;
        this.json = json;
    }

    @Override
    public Outcome receive(String token, String signature, String timestamp, byte[] body) {
        if (body.length > BankFeedConstants.MAX_BODY) return Outcome.UNREADABLE;
        var connection = feed.byToken(token);
        if (connection.isEmpty() || !signed(connection.get().getSecret(), signature, timestamp, body) || !fresh(timestamp)) return Outcome.REFUSED;
        try {
            var t = json.readValue(body, SepayTransaction.class);
            if (t.id() == null || t.transferAmount() == null || t.transferAmount() <= 0
                    || t.transferAmount() > BankFeedConstants.MAX_AMOUNT || t.transferType() == null) return Outcome.UNREADABLE;
            boolean outgoing = !BankFeedConstants.IN.equals(t.transferType());
            intake.receive(connection.get(), new BankTransaction(t.id().toString(), t.transferAmount(), outgoing, t.content() == null ? "" : t.content(),
                    day(t.transactionDate()), EventTrace.NONE));
            return Outcome.ACCEPTED;
        } catch (JacksonException e) {
            log.warn("Tin SePay không đọc được");
            return Outcome.UNREADABLE;
        }
    }

    private LocalDate day(String date) {
        try {
            return LocalDate.parse(date.substring(0, DATE_LENGTH));
        } catch (DateTimeException | IndexOutOfBoundsException | NullPointerException e) {
            return time.nowIn(ZONE).toLocalDate();
        }
    }

    /** sha256=HMAC(khóa, "{timestamp}.{nội dung gốc}"), so theo thời gian cố định. */
    private static boolean signed(String secret, String signature, String timestamp, byte[] body) {
        if (signature == null || timestamp == null || !signature.startsWith(BankFeedConstants.SIGNATURE_PREFIX)) return false;
        try {
            var mac = Mac.getInstance(BankFeedConstants.HMAC);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), BankFeedConstants.HMAC));
            mac.update((timestamp + ".").getBytes(StandardCharsets.UTF_8));
            String expected = HexFormat.of().formatHex(mac.doFinal(body));
            return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                    signature.substring(BankFeedConstants.SIGNATURE_PREFIX.length()).getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private boolean fresh(String timestamp) {
        try {
            return Math.abs(time.now().getEpochSecond() - Long.parseLong(timestamp)) <= BankFeedConstants.MAX_AGE.toSeconds();
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
