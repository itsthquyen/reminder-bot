package vn.botnhacviec.healthmetric.constants;

import java.math.BigDecimal;

/** Loại số đo, đơn vị và khoảng nhập hợp lý. Khoảng này chỉ để bắt lỗi gõ, không phải mức tốt xấu. */
public enum HealthMetricKind {
    WEIGHT("weight", "Cân nặng", "kg", 2, 300),
    BLOOD_PRESSURE("blood_pressure", "Huyết áp", "mmHg", 40, 260),
    HEART_RATE("heart_rate", "Nhịp tim", "nhịp/phút", 25, 240),
    WATER("water", "Nước uống", "ml", 10, 5000);

    private final String code;
    private final String label;
    private final String unit;
    private final BigDecimal min;
    private final BigDecimal max;

    HealthMetricKind(String code, String label, String unit, int min, int max) {
        this.code = code;
        this.label = label;
        this.unit = unit;
        this.min = BigDecimal.valueOf(min);
        this.max = BigDecimal.valueOf(max);
    }

    public String code() { return code; }

    public String label() { return label; }

    public String unit() { return unit; }

    public boolean plausible(BigDecimal value) {
        return value.compareTo(min) >= 0 && value.compareTo(max) <= 0;
    }
}
