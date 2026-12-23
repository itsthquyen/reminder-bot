package vn.botnhacviec.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor auth;

    public WebConfig(AuthInterceptor auth) {
        this.auth = auth;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(auth).addPathPatterns("/api/app/**");
    }

    /** Dashboard (React) nằm ở /app/ — trang gốc chuyển hướng tới đó. */
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addRedirectViewController("/", "/app/");
        registry.addRedirectViewController("/app", "/app/");
        // Cho phép nhập trực tiếp URL đăng nhập của giao diện dùng hash.
        registry.addRedirectViewController("/app/login", "/app/#/login");
        registry.addRedirectViewController("/app/login/", "/app/#/login");
        registry.addViewController("/app/").setViewName("forward:/app/index.html");
    }
}
