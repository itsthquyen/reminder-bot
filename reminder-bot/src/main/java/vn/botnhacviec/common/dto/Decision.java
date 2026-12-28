package vn.botnhacviec.common.dto;

import java.util.function.Function;

/**
 * Kết quả của một bước trong chuỗi bước đọc câu: đã quyết xong, hoặc chưa phải việc của bước này.
 *
 * @param decided false thì bước kế tiếp xét tiếp
 * @param value   câu trả lời khi đã quyết, có thể null hoặc rỗng nghĩa là "không thuộc phần này, dừng xét"
 */
public record Decision<T>(boolean decided, T value) {

    /** Chưa phải việc của bước này. */
    public static <T> Decision<T> next() {
        return new Decision<>(false, null);
    }

    public static <T> Decision<T> of(T value) {
        return new Decision<>(true, value);
    }

    /** Chạy lần lượt các bước, dừng ở bước đầu tiên đã quyết. Không bước nào quyết thì trả về otherwise. */
    @SafeVarargs
    public static <I, T> T firstOf(I turn, T otherwise, Function<I, Decision<T>>... steps) {
        for (var step : steps) {
            Decision<T> decision = step.apply(turn);
            if (decision.decided()) return decision.value();
        }
        return otherwise;
    }

    /** Như firstOf nhưng dùng bên trong một bước lớn: chưa ai quyết thì bước lớn cũng chưa quyết. */
    @SafeVarargs
    public static <I, T> Decision<T> tryEach(I turn, Function<I, Decision<T>>... steps) {
        for (var step : steps) {
            Decision<T> decision = step.apply(turn);
            if (decision.decided()) return decision;
        }
        return next();
    }
}
