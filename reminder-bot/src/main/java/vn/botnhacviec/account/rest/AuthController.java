package vn.botnhacviec.account.rest;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.botnhacviec.account.constants.AuthApiMessages;
import vn.botnhacviec.account.dto.CredentialsDto;
import vn.botnhacviec.account.service.PasswordService;
import vn.botnhacviec.account.service.WebAuthService;
import vn.botnhacviec.common.constants.HttpCodes;
import vn.botnhacviec.config.AuthInterceptor;

import java.util.Map;

/** Đăng nhập / đăng xuất dashboard. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final WebAuthService auth;

    private final PasswordService passwords;

    public AuthController(WebAuthService auth, PasswordService passwords) {
        this.passwords = passwords;
        this.auth = auth;
    }

    @PostMapping("/password")
    public Map<String,String> password(@RequestBody CredentialsDto body,HttpServletRequest request) {
        return Map.of("token",passwords.login(body,request.getRemoteAddr()));
    }

    @PostMapping("/register")
    public Map<String,String> register(@RequestBody CredentialsDto body,HttpServletRequest request) {
        return Map.of("token",passwords.register(body,request.getRemoteAddr()));
    }

    public record LoginRequest(String token) {
    }

    public record TelegramRequest(String initData) {
    }

    /** Đổi link đăng nhập (từ bot) lấy token phiên. */
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody LoginRequest req) {
        return auth.exchange(req.token())
                .map(t -> ResponseEntity.ok(Map.of("token", t)))
                .orElse(ResponseEntity.status(HttpCodes.UNAUTHORIZED).body(Map.of("error",
                        AuthApiMessages.LINK_DANG_NHAP_KHONG_DUNG)));
    }

    /** Đăng nhập tự động khi mở trong Telegram (Mini App). */
    @PostMapping("/telegram")
    public ResponseEntity<Map<String, String>> telegram(@RequestBody TelegramRequest req) {
        return auth.telegram(req.initData())
                .map(t -> ResponseEntity.ok(Map.of("token", t)))
                .orElse(ResponseEntity.status(HttpCodes.UNAUTHORIZED).body(Map.of("error", AuthApiMessages.KHONG_XAC_THUC_DUOC_TU)));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest req) {
        auth.logout(AuthInterceptor.bearer(req));
        return ResponseEntity.noContent().build();
    }
}
