package vn.botnhacviec.voicereply.constants;

import java.nio.file.Path;

public final class VoiceConstants {

    public static final Path RUNTIME = Path.of("media-runtime");
    public static final String SCRIPT = "speak.mjs";
    public static final String MODEL = "models/vais1000/vi_VN-vais1000-medium.onnx";
    /** Dài quá thì đọc phần đầu, để máy chủ không bị giữ lâu. */
    public static final int MAX_LENGTH = 600;
    public static final int SHORT_LENGTH = 200;
    public static final int TIMEOUT_SECONDS = 40;
    public static final int MAX_AUDIO = 5 * 1024 * 1024;
    public static final int NORMAL = 100;
    public static final int FAST = 125;
    public static final int SLOW = 80;
    public static final int LOUD = 150;
    public static final int QUIET = 60;
    public static final int MORNING_UNTIL_HOUR = 12;
    public static final int REMEMBERED = 500;

    /** Giá trị ngữ cảnh là thứ vừa đọc. */
    public static final String TALK_STEP = "TALK";

    private VoiceConstants() {
    }
}
