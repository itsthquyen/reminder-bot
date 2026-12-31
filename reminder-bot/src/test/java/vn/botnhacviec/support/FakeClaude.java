package vn.botnhacviec.support;

import vn.botnhacviec.note.client.ClaudeClient;
import vn.botnhacviec.note.dto.AiTask;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/** AI giả cho test: không gọi API thật, trả lời theo kịch bản. Mặc định TẮT (giống chưa có API key). */
public class FakeClaude implements ClaudeClient {

    public volatile boolean enabled;
    public volatile String imageText = "Hóa đơn tiền điện tháng 11/2026\nSố tiền: 486.000đ";
    public volatile Function<String, String> answerer = q -> "Mình không thấy bạn lưu thông tin này.";
    public final List<String> knowledgeSeen = new CopyOnWriteArrayList<>();
    public final List<String> questions = new CopyOnWriteArrayList<>();

    @Override
    public boolean available() {
        return enabled;
    }

    @Override
    public Optional<String> describeImage(byte[] image, String mediaType, String caption) {
        return Optional.ofNullable(imageText);
    }

    @Override
    public Optional<String> answer(String system, String knowledge, String conversation, String question) {
        knowledgeSeen.add(knowledge);
        questions.add(question);
        return Optional.ofNullable(answerer.apply(knowledge));
    }

    /** Các việc nhỏ đã nhờ, để kiểm tra đã che tên chưa và dùng model nào. */
    public final List<AiTask> tasks = new CopyOnWriteArrayList<>();
    public volatile Function<AiTask, String> worker = t -> null;

    @Override
    public Optional<String> ask(AiTask task) {
        tasks.add(task);
        return Optional.ofNullable(worker.apply(task));
    }

    public void reset() {
        tasks.clear();
        worker = t -> null;
        enabled = false;
        imageText = "Hóa đơn tiền điện tháng 11/2026\nSố tiền: 486.000đ";
        answerer = q -> "Mình không thấy bạn lưu thông tin này.";
        knowledgeSeen.clear();
        questions.clear();
    }
}
