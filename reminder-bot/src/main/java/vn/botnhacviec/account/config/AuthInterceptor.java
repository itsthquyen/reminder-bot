package vn.botnhacviec.account.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import vn.botnhacviec.account.constants.AccountLimits;
import vn.botnhacviec.account.constants.AuthApiMessages;
import vn.botnhacviec.account.rest.AccountController;
import vn.botnhacviec.account.service.WebAuthService;
import vn.botnhacviec.common.constants.HttpCodes;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.utils.SessionTokens;
import vn.botnhacviec.common.utils.WebRequests;
import vn.botnhacviec.guard.service.AccountGuardService;

import java.util.Optional;
import java.util.Set;

/** Bảo vệ /api/app/**: phải có header "Authorization: Bearer <token phiên>". */
@Component
public class AuthInterceptor implements HandlerInterceptor {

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
        Optional<Long> uid = auth.authenticate(WebRequests.bearer(req));
        if (uid.isEmpty()) {
            res.setStatus(HttpCodes.UNAUTHORIZED);
            res.setContentType("application/json;charset=UTF-8");
            res.getWriter().write(AuthApiMessages.SESSION_EXPIRED_JSON);
            return false;
        }
        req.setAttribute(WebRequests.USER_ID, uid.get());
        if (guard.suspended(uid.get())) throw ApiException.forbidden(AuthApiMessages.ACCOUNT_SUSPENDED);
        if (guard.take("web/" + uid.get(), AccountLimits.WEB_REQUESTS_PER_MINUTE) != 0) throw new ApiException(HttpCodes.TOO_MANY_REQUESTS,
                AuthApiMessages.TOO_MANY_REQUESTS);
        boolean bootstrap = handler instanceof HandlerMethod h
                && h.getBeanType() == AccountController.class
                && Set.of("state","unlock","lock","configurePassword").contains(h.getMethod().getName());
        if (!bootstrap && !guard.unlocked(uid.get(), SessionTokens.sha256(WebRequests.bearer(req).strip())))
            throw new ApiException(HttpCodes.LOCKED,AuthApiMessages.UNLOCK_WITH_PIN);
        return true;
    }
}
