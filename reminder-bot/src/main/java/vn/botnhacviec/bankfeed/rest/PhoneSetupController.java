package vn.botnhacviec.bankfeed.rest;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.botnhacviec.bankfeed.constants.BankFeedMessages;
import vn.botnhacviec.bankfeed.dto.PhoneSetup;
import vn.botnhacviec.bankfeed.service.PhoneSetupService;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.utils.WebRequests;

import java.util.Map;

/** Trang “Nối điện thoại”: tạo địa chỉ, gửi tệp cài sẵn, xem tin đã tới chưa. */
@RestController
@RequestMapping("/api/app/phone-feed")
public class PhoneSetupController {

    public record AddressBody(String address) {
    }

    public record AutoBody(boolean on) {
    }

    private final PhoneSetupService setup;

    public PhoneSetupController(PhoneSetupService setup) {
        this.setup = setup;
    }

    private static long uid(HttpServletRequest request) {
        return (Long) request.getAttribute(WebRequests.USER_ID);
    }

    @GetMapping
    public PhoneSetup status(HttpServletRequest request) {
        return setup.status(uid(request));
    }

    @PostMapping("/address")
    public Map<String, String> address(HttpServletRequest request) {
        if (!setup.status(uid(request)).available()) throw ApiException.badRequest(BankFeedMessages.DISABLED);
        return Map.of("address", setup.newAddress(uid(request)));
    }

    @PostMapping("/file")
    public void file(HttpServletRequest request, @RequestBody AddressBody body) {
        if (body.address() == null || !setup.sendMacro(uid(request), body.address())) throw ApiException.badRequest(BankFeedMessages.MACRO_NOT_SENT);
    }

    @PostMapping("/auto")
    public PhoneSetup auto(HttpServletRequest request, @RequestBody AutoBody body) {
        setup.turnAuto(uid(request), body.on());
        return setup.status(uid(request));
    }
}
