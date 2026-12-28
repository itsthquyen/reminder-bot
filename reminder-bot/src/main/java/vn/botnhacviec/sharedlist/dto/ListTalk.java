package vn.botnhacviec.sharedlist.dto;

import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * Một câu nói về danh sách chung, dùng chung cho nhóm chat và chat riêng.
 *
 * @param speaker  tên người nói
 * @param people   những người bot biết là đang dùng danh sách này
 * @param open     nói món chưa có trong danh sách thì nhận luôn; trong nhóm phải chặt hơn vì mọi người đang trò chuyện
 * @param remember nhớ bước và giá trị cho câu sau
 */
public record ListTalk(FeatureMessage said, String speaker, List<String> people, SharedBoard board, FeatureContext context, boolean open,
        BiConsumer<String, String> remember) {
}
