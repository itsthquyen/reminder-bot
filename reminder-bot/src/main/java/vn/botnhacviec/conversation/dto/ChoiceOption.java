package vn.botnhacviec.conversation.dto;

import java.time.*;
import java.util.*;

/** Một lựa chọn bot đưa ra khi chưa rõ ý: chữ trên nút và câu sẽ chạy khi chọn. */
public record ChoiceOption(String label, String text) {}
