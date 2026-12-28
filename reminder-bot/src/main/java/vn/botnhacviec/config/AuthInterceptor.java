package vn.botnhacviec.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import vn.botnhacviec.account.rest.AccountController;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.account.service.WebAuthService;
import vn.botnhacviec.account.utils.SessionTokens;
import vn.botnhacviec.common.constants.HttpCodes;
import vn.botnhacviec.common.exception.ApiException;

import java.util.Optional;
import java.util.Set;

/** Bảo vệ /api/app/**: phải có header "Authorization: Bearer <token phiên>". */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String USER_ID = "webUserId";

    private final WebAuthService auth;
    private final AccountGuardService guard;

    public AuthInterceptor(WebAuthService auth, AccountGuardService guard) {
        this.guard = guard;
        this.auth = auth;
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) return true;
        res.setHeader("Cache-Control","no-store");
        Optional<Long> uid = auth.authenticate(bearer(req));
        if (uid.isEmpty()) {
            res.setStatus(HttpCodes.UNAUTHORIZED);
            res.setContentType("application/json;charset=UTF-8");
            res.getWriter().write("{\"error\":\"Chưa đăng nhập hoặc phiên đã hết hạn\"}");
            return false;
        }
        req.setAttribute(USER_ID, uid.get());
        if (guard.suspended(uid.get())) throw ApiException.forbidden("Tài khoản đã bị khóa.");
        if (guard.take("web/"+uid.get(),180) != 0) throw new ApiException(HttpCodes.TOO_MANY_REQUESTS,"Quá nhiều yêu cầu. Hãy thử lại sau một phút.");
        boolean bootstrap = handler instanceof HandlerMethod h
                && h.getBeanType() == AccountController.class
                && Set.of("state","unlock","lock","configurePassword").contains(h.getMethod().getName());
        if (!bootstrap && !guard.unlocked(uid.get(), SessionTokens.sha256(bearer(req).strip())))
            throw new ApiException(HttpCodes.LOCKED,"Hãy mở khóa bằng PIN.");
        return true;
    }

    public static String bearer(HttpServletRequest req) {
        String h = req.getHeader("Authorization");
        return h != null && h.regionMatches(true, 0, "Bearer ", 0, 7) ? h.substring(7) : null;
    }
}
