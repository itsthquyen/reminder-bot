package vn.botnhacviec.webpush.rest;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.botnhacviec.common.utils.WebRequests;
import vn.botnhacviec.webpush.dto.PushDevice;
import vn.botnhacviec.webpush.service.WebPushService;

import java.util.Map;

/** Bật, tắt thông báo đẩy cho trình duyệt đang mở. */
@RestController
@RequestMapping("/api/app/push")
public class WebPushController {

    private final WebPushService push;

    public WebPushController(WebPushService push) {
        this.push = push;
    }

    private static long uid(HttpServletRequest request) {
        return (Long) request.getAttribute(WebRequests.USER_ID);
    }

    @GetMapping("/key")
    public Map<String, String> key() {
        return Map.of("key", push.publicKey());
    }

    @PostMapping("/on")
    public void on(HttpServletRequest request, @RequestBody PushDevice device) {
        push.subscribe(uid(request), device);
    }

    @PostMapping("/off")
    public void off(HttpServletRequest request, @RequestBody PushDevice device) {
        push.unsubscribe(uid(request), device.endpoint());
    }
}
