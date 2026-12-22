package vn.botnhacviec.conversation.dto;

import java.time.*;
import java.util.*;

/** template: câu có chỗ trống {} để điền ngày giờ người dùng tự gõ. */
public record ChoiceList(String token, List<ChoiceOption> items, String template) {}
