package vn.botnhacviec.conversation.dto;

import java.time.*;
import java.util.*;

/** Chủ đề vừa hỏi: Q thu chi, A lịch, W thời tiết, T tin tức, B ngân sách, G bản tin. */
public record TalkTopic(String kind, String detail) {}
