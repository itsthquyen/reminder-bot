package vn.botnhacviec.common.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import vn.botnhacviec.common.constants.HttpCodes;

import java.util.Map;

/** Lỗi trả về cho dashboard: {@code {"error": "thông báo tiếng Việt"}}. */
public class ApiException extends RuntimeException {

    private final int status;

    public ApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public static ApiException badRequest(String m) {
        return new ApiException(HttpCodes.BAD_REQUEST, m);
    }

    public static ApiException notFound(String m) {
        return new ApiException(HttpCodes.NOT_FOUND, m);
    }

    public static ApiException forbidden(String m) {
        return new ApiException(HttpCodes.FORBIDDEN, m);
    }

    public int status() {
        return status;
    }

    @RestControllerAdvice
    public static class Handler {
        @ExceptionHandler(ApiException.class)
        public ResponseEntity<Map<String, String>> handle(ApiException e) {
            return ResponseEntity.status(e.status()).body(Map.of("error", e.getMessage()));
        }
    }
}
