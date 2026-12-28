package vn.botnhacviec.account.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Mọi API của trang web phải qua bước kiểm tra phiên đăng nhập. */
@Configuration
public class AuthConfig implements WebMvcConfigurer {

    private final AuthInterceptor auth;

    public AuthConfig(AuthInterceptor auth) {
        this.auth = auth;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(auth).addPathPatterns("/api/app/**");
    }
}
