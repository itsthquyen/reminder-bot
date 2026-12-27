package vn.botnhacviec.planner.constants;

/** Năm nhóm chức năng trong menu /plan. */
public enum PlannerArea {
    LICH("📅 Lịch"), VIEC("✅ Việc"), TIEN("💰 Tiền"), NHA("🏠 Nhà"), NHOM("👥 Nhóm");

    public final String label;

    PlannerArea(String label) {
        this.label = label;
    }
}
