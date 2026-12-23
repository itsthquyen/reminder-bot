package vn.botnhacviec.conversation.dto;

import java.time.*;
import java.util.*;

/** Câu có ngày giờ nhưng không có từ "nhắc": bot đề nghị đặt lịch, chỉ đặt khi người dùng đồng ý. */
public record ProposedReminder(String text, String task, String at) {}
