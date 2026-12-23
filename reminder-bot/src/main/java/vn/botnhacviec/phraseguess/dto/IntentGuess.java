package vn.botnhacviec.phraseguess.dto;

/** Một ý có thể và độ chắc từ 0 tới 1. */
public record IntentGuess(String key, double sure) {
}
