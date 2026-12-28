package vn.botnhacviec.voicereply.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import vn.botnhacviec.voicereply.constants.VoiceConstants;
import vn.botnhacviec.voicereply.service.SpeechSynthesisService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

@Service
public class SpeechSynthesisServiceImpl implements SpeechSynthesisService {

    private static final Logger log = LoggerFactory.getLogger(SpeechSynthesisServiceImpl.class);
    private static final String LIBRARIES = "LD_LIBRARY_PATH";

    private final boolean enabled;
    /** Mỗi lúc đọc một câu để máy chủ nhỏ không quá tải. */
    private final Semaphore slot = new Semaphore(1);

    public SpeechSynthesisServiceImpl(@Value("${app.voice-reply.enabled:false}") boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    public boolean ready() {
        return enabled && Files.isRegularFile(VoiceConstants.RUNTIME.resolve(VoiceConstants.SCRIPT))
                && Files.isRegularFile(VoiceConstants.RUNTIME.resolve(VoiceConstants.MODEL));
    }

    @Override
    public Optional<byte[]> speak(String text, int speed, int volume) {
        if (text.isBlank() || !ready() || !slot.tryAcquire()) return Optional.empty();
        Path dir = null;
        Process process = null;
        try {
            dir = Files.createTempDirectory("bot-speak-");
            Path in = dir.resolve("text.txt");
            Path out = dir.resolve("voice.ogg");
            Files.writeString(in, text);
            Path runtime = VoiceConstants.RUNTIME.toAbsolutePath();
            var builder = new ProcessBuilder(List.of("node", runtime.resolve(VoiceConstants.SCRIPT).toString(), in.toString(),
                    out.toString(), Integer.toString(speed), Integer.toString(volume)))
                    .redirectError(ProcessBuilder.Redirect.DISCARD).redirectOutput(ProcessBuilder.Redirect.DISCARD);
            String arch = System.getProperty("os.arch").contains("aarch64") ? "arm64" : "x64";
            builder.environment().merge(LIBRARIES, runtime.resolve("node_modules").resolve("sherpa-onnx-linux-" + arch).toString(),
                    (old, mine) -> mine + ":" + old);
            process = builder.start();
            boolean done = process.waitFor(VoiceConstants.TIMEOUT_SECONDS, TimeUnit.SECONDS) && process.exitValue() == 0
                    && Files.isRegularFile(out) && Files.size(out) <= VoiceConstants.MAX_AUDIO;
            return done ? Optional.of(Files.readAllBytes(out)) : Optional.empty();
        } catch (IOException e) {
            log.warn("Không đọc được thành tiếng: {}", e.getMessage());
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } finally {
            slot.release();
            if (process != null && process.isAlive()) process.destroyForcibly();
            clean(dir);
        }
    }

    private static void clean(Path dir) {
        if (dir == null) return;
        try (var files = Files.list(dir)) {
            for (Path file : files.toList()) Files.deleteIfExists(file);
            Files.deleteIfExists(dir);
        } catch (IOException e) {
            log.debug("Chưa dọn được thư mục tạm {}", dir);
        }
    }
}
