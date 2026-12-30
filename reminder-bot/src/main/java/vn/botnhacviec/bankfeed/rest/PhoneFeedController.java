package vn.botnhacviec.bankfeed.rest;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import vn.botnhacviec.bankfeed.constants.BankFeedConstants;
import vn.botnhacviec.bankfeed.service.PhoneInbox;
import vn.botnhacviec.common.constants.HttpCodes;

import java.util.Map;

/** Nơi điện thoại của người dùng chuyển tin báo của ngân hàng tới. Địa chỉ của mỗi người là bí mật, không cần đăng nhập. */
@RestController
@ConditionalOnProperty(name = "app.bank-feed.phone-enabled", havingValue = "true", matchIfMissing = true)
public class PhoneFeedController {

    private static final String OK = "ok";

    private final PhoneInbox inbox;

    public PhoneFeedController(PhoneInbox inbox) {
        this.inbox = inbox;
    }

    @PostMapping(BankFeedConstants.PHONE_PATH)
    public ResponseEntity<Map<String, Boolean>> receive(@PathVariable String token,
            @RequestHeader(value = HttpHeaders.CONTENT_TYPE, required = false) String contentType, @RequestBody(required = false) byte[] body) {
        return switch (inbox.receive(token, contentType, body)) {
            case ACCEPTED -> ResponseEntity.ok(Map.of(OK, true));
            case REFUSED -> ResponseEntity.status(HttpCodes.NOT_FOUND).body(Map.of(OK, false));
            case TOO_LONG -> ResponseEntity.badRequest().body(Map.of(OK, false));
            case TOO_MANY -> ResponseEntity.status(HttpCodes.TOO_MANY_REQUESTS).body(Map.of(OK, false));
        };
    }
}
