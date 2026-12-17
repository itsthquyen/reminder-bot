package vn.botnhacviec;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

import java.util.TimeZone;

@SpringBootApplication
@ConfigurationPropertiesScan
public class BotApplication {

    public static void main(String[] args) {
        // Server luôn chạy giờ UTC; múi giờ của từng người dùng xử lý riêng khi đọc/hiển thị.
        // (Windows có thể báo múi giờ "Asia/Saigon" mà PostgreSQL không nhận.)
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(BotApplication.class, args);
    }
}
