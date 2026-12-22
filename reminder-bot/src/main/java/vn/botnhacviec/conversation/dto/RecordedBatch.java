package vn.botnhacviec.conversation.dto;

import java.time.*;
import java.util.*;

/** Các khoản vừa lưu trong cùng một lần đồng ý. */
public record RecordedBatch(List<Long> ids) {}
