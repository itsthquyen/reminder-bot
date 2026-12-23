package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.dto.ChoiceOption;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.time.*;
import java.util.*;

public interface ChoicePromptService {

    /** Đưa các lựa chọn: bấm nút, nhắn số thứ tự, hoặc nhắn tên lựa chọn đều được. */
    OutgoingMessage ask(long account, String question, String template, ChoiceOption... options);

    /** Câu ứng với nút vừa bấm, null nếu nút đã cũ. */
    String option(long account, String data);

    /** Có việc nhưng chưa có giờ: gợi ý vài giờ hay dùng. */
    OutgoingMessage askTime(UserContext ctx, String task);

    /** Không hiểu câu này: thay vì chỉ báo lỗi, hỏi người dùng muốn làm gì với nó. */
    OutgoingMessage unsure(long account, String text, boolean question, OutgoingMessage plain);

    /** Thêm nút chọn vào câu bot hỏi lại về tiền. */
    OutgoingMessage choices(long uid, long account, String text, OutgoingMessage reply);

    OutgoingMessage propose(UserContext ctx, String text, ParseResult parsed);

    OutgoingMessage propose(AppUser user, long account, String text, ParseResult parsed);

    /** Câu này có phải là câu trả lời cho danh sách lựa chọn đang chờ không. */
    boolean waiting(long account, String text);
}
