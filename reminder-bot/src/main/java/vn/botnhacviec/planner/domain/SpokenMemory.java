package vn.botnhacviec.planner.domain;

import java.util.Map;

/** Lệnh nói gần nhất, để hiểu câu nói tiếp theo. */
public record SpokenMemory(long user, String chat, String key, long scope, Map<Integer, String> fields, String code, boolean askGroup) {
}
