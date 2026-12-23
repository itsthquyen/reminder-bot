package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu PhraseTeachingService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class PhraseTeachingPatterns {

    public static final String HELP = """
            🎓 Dạy mình cách bạn thường nói
            • học: đi gym = nhắc tôi mỗi tối 7h tập gym
            • học: đỗ xe {x} = ghi: xe mình để ở {x}
            • học: xe đâu = tìm xe
            Bấm “Học cách này” rồi dùng câu bên trái. {x} là phần bạn tự điền.
            /thu đỗ xe B2 — xem thử, không lưu hay đặt lịch
            /dahoc — xem các mẫu · /quen 12 — quên mẫu #12
            Dạy lại cùng câu để đổi nghĩa. Không dùng mật khẩu làm ví dụ.""";
    public static final Pattern TEACH = Pattern.compile("^(?:/(?:hoc|day|train)(?:\\s+|$)|(?:hoc|day bot|day ban)\\s*:\\s*)");
    public static final Pattern CONTROL = Pattern.compile("^(?:/|xoa\\b|sua\\b|huy\\b|xac nhan\\b|doi (?:lai|thanh|sang)\\b|cap nhat\\b|quen mau\\b|da hoc gi\\b|bot da hoc gi\\b)");

    // reserved
    public static final Pattern DONG_CO_OK_HOAN = 
            Pattern.compile("dong y|co|ok|hoan tac|quen ngu canh|(?:toi |minh )?(?:da tra|vua tra|no|vay them) .*");

    // control
    public static final Pattern DAHOC_BOT_DA_HOC = Pattern.compile("/dahoc(?: \\d{1,5})?|(?:bot )?da hoc gi[?]?");
    public static final Pattern QUEN_MAU = Pattern.compile("/quen(?: .*)?|quen mau .+");
    public static final Pattern QUEN_MAU_2 = Pattern.compile("^(?:/quen|quen mau)\\s*#?");
    public static final Pattern CONTROL_PATTERN = Pattern.compile("\\d{1,18}");
    public static final Pattern HUY_THOI_BO_QUA = Pattern.compile("huy|thoi|bo qua|cancel");

    // teach
    public static final Pattern TEACH_PATTERN = Pattern.compile("[^{}]+ \\{x}");
    public static final Pattern TEACH_PATTERN_2 = Pattern.compile(".*[{}].*");

    // answer
    public static final Pattern ANSWER_PATTERN = Pattern.compile("[.!]+$");
    public static final Pattern DONG_OK_OKE_UH = Pattern.compile("dong y|ok|oke|u|uh|xac nhan|dung roi|hoc di|luu|luu di");
    public static final Pattern HUY_THOI_KHONG_BO = Pattern.compile("huy|thoi|khong|bo qua");

    private PhraseTeachingPatterns() {
    }
}
