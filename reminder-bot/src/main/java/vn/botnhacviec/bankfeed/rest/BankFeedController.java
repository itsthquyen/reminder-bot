package vn.botnhacviec.bankfeed.rest;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import vn.botnhacviec.bankfeed.constants.BankFeedConstants;
import vn.botnhacviec.bankfeed.service.SepayInbox;
import vn.botnhacviec.common.constants.HttpCodes;

import java.util.Map;

/** Nhận tin của SePay. Chỉ có khi chủ bot bật app.bank-feed.enabled. */
@RestController
@ConditionalOnProperty("app.bank-feed.enabled")
public class BankFeedController {

    private final SepayInbox inbox;

    public BankFeedController(SepayInbox inbox) {
        this.inbox = inbox;
    }

    @PostMapping(BankFeedConstants.PATH)
    public ResponseEntity<Map<String, Boolean>> receive(@PathVariable String token,
            @RequestHeader(value = BankFeedConstants.SIGNATURE_HEADER, required = false) String signature,
                                                        @RequestHeader(value = BankFeedConstants.TIMESTAMP_HEADER,
                                                                required = false) String timestamp, @RequestBody byte[] body) {
        return switch (inbox.receive(token, signature, timestamp, body)) {
            case ACCEPTED -> ResponseEntity.ok(Map.of("success", true));
            case REFUSED -> ResponseEntity.status(HttpCodes.FORBIDDEN).body(Map.of("success", false));
            case UNREADABLE -> ResponseEntity.badRequest().body(Map.of("success", false));
        };
    }
}
