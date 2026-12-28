package vn.botnhacviec.language.constants;

import java.util.regex.Pattern;

/** Mẫu câu SpokenAmount dùng để nhận ý. Biên dịch sẵn một lần. */
public final class SpokenAmountPatterns {

    public static final Pattern END=Pattern.compile("(?iuU)(?:^| )((?:(?:một|hai|ba|bốn|tư|năm|lăm|sáu|bảy|tám|chín|mốt|mười|mươi|trăm|linh|lẻ|triệu|củ|ngàn|nghìn|rưỡi) ){1,14}(?:ngàn|nghìn|triệu|củ|rưỡi))(?: đồng)?$");
    public static final Pattern INTENT=Pattern.compile("\\b(?:an|uong|mua|chi|thu|tra|vay|muon|thieu|no|luong|thuong|nhan|taxi|ca phe|cf|do xang|grab|tieu|xai|phi|com|bun|pho|banh|doi|sua|nham|het|gia)\\b");

    // expand
    public static final Pattern HAS_DIGIT_OR_HASH = Pattern.compile(".*[\\d#].*");

    private SpokenAmountPatterns() {
    }
}
