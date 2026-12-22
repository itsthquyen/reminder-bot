package vn.botnhacviec.personalitem.service;

import java.time.*;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;
import static vn.botnhacviec.personalitem.service.PersonalItemService.*;

public interface PersonalItemConversationService {

    void expire();

    /** Mã của mục có đúng loại và tên này. */
    java.util.Optional<Long> lookup(long uid,String kind,String title);

    /** Mục đang nói tới trong chat này: loại và tên, ví dụ PROJECT|website. Trống nếu không có. */
    String focused(long uid,long account);

    /** Tên các việc của dự án đang mở, theo thứ tự hiện cho người dùng. */
    List<String> taskTitles(long uid,String project);

    void clear(long account);

    String handle(long uid,long account,String source,String raw);
}
