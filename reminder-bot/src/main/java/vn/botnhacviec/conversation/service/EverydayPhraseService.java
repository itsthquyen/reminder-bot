package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.user.dto.UserContext;

import java.time.*;
import java.util.*;

/**
 * Lớp hiểu câu đời thường, đứng trước các bộ xử lý. Việc chính là dịch câu sang lệnh mà bot đã hiểu, nên mọi quy tắc
 * kiểm tra quyền, xem trước và xác nhận phía sau vẫn giữ nguyên. Chỉ trả lời trực tiếp khi câu không ghi dữ liệu,
 * hoặc khi sửa đúng mục vừa tạo.
 */
public interface EverydayPhraseService {













    PhraseStep early(UserContext ctx, String raw);

    /** quoted: người dùng trả lời đúng một tin cũ, nên không suy ra từ việc vừa làm. */
    PhraseStep early(UserContext ctx, String raw, boolean quoted);

    // ------------------------------------------------------------------ bước cuối: khi không bộ nào hiểu
    PhraseStep late(UserContext ctx, String raw);
}
