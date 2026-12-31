package vn.botnhacviec.newswatch.dto;

import vn.botnhacviec.newswatch.constants.NewsTopic;

import java.util.List;

/**
 * Lựa chọn của một người đọc cho một chủ đề.
 *
 * @param since      lúc bật
 * @param digestSlot bản gom gần nhất đã gửi, null khi vừa bật và chưa nhận bản nào
 */
public record Reader(long userId, NewsTopic topic, boolean enabled, boolean everything, boolean atNight, boolean incidents, List<String> words, long since,
        String digestSlot) {

    public static Reader fresh(long userId, NewsTopic topic, long now) {
        return new Reader(userId, topic, false, false, false, false, List.of(), now, null);
    }

    public boolean justOn() {
        return digestSlot == null;
    }

    public Reader withEnabled(boolean value, long from) {
        return new Reader(userId, topic, value, everything, atNight, incidents, words, from, digestSlot);
    }

    public Reader withEverything(boolean value) {
        return new Reader(userId, topic, enabled, value, atNight, incidents, words, since, digestSlot);
    }

    public Reader withAtNight(boolean value) {
        return new Reader(userId, topic, enabled, everything, value, incidents, words, since, digestSlot);
    }

    public Reader withIncidents(boolean value) {
        return new Reader(userId, topic, enabled, everything, atNight, value, words, since, digestSlot);
    }

    public Reader withWords(List<String> value) {
        return new Reader(userId, topic, enabled, everything, atNight, incidents, List.copyOf(value), since, digestSlot);
    }
}
