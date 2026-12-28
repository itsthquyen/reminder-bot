package vn.botnhacviec.planner.constants;

/** Số hiệu các tính năng /plan. Người dùng gõ được số này, và nó nằm trong dữ liệu đã lưu, nên không được đổi. */
public final class PlannerFeature {

    private PlannerFeature() {
    }

    /** Lịch sắp tới. */
    public static final int UPCOMING = 67;
    /** Đặt cuộc hẹn. */
    public static final int APPOINTMENT = 68;
    /** Kiểm tra trùng lịch. */
    public static final int CHECK_CLASH = 69;
    /** Tìm giờ trống. */
    public static final int FREE_TIME = 70;
    /** Khoảng đệm trước giờ hẹn. */
    public static final int BUFFER = 71;
    /** Dời một lịch. */
    public static final int MOVE = 72;
    /** Dời cả ngày. */
    public static final int MOVE_DAY = 73;
    /** Đổi giờ riêng buổi kế tiếp của lịch lặp. */
    public static final int MOVE_OCCURRENCE = 74;
    /** Lịch làm theo chu kỳ. */
    public static final int WORK_CYCLE = 75;
    /** Kỳ nghỉ. */
    public static final int HOLIDAY = 76;
    /** Việc quá hạn. */
    public static final int OVERDUE = 77;
    /** Danh sách việc. */
    public static final int JOBS = 78;
    /** Có ít phút thì làm gì. */
    public static final int SPARE_TIME = 79;
    /** Chia việc lớn thành buổi. */
    public static final int SPLIT_SESSIONS = 80;
    /** Việc này sau việc kia. */
    public static final int DEPENDENCY = 81;
    /** Mẫu dự án. */
    public static final int TEMPLATE = 82;
    /** Tính ngược từ hạn. */
    public static final int BACKWARD_PLAN = 83;
    /** Chờ người khác trả lời. */
    public static final int WAIT_FOR = 84;
    /** Bấm giờ tập trung. */
    public static final int FOCUS_TIMER = 85;
    /** Việc lâu hơn dự tính. */
    public static final int OVERRUN = 86;
    /** Có kịp hạn không. */
    public static final int WORKLOAD = 87;
    /** Tiền đặt cọc. */
    public static final int DEPOSIT = 88;
    /** Hoàn tiền một khoản. */
    public static final int REFUND = 89;
    /** Tách hóa đơn. */
    public static final int SPLIT_ORDER = 90;
    /** Đối chiếu và ghép khoản trùng. */
    public static final int RECONCILE = 91;
    /** Kiểm kê ví. */
    public static final int COUNT_CASH = 92;
    /** Tiền ứng cho công ty. */
    public static final int COMPANY_ADVANCE = 93;
    /** Quyết toán chuyến đi. */
    public static final int TRIP_RECEIPTS = 94;
    /** Dòng tiền dự kiến. */
    public static final int CASH_FLOW = 95;
    /** Nếu mua thì còn bao nhiêu. */
    public static final int IF_BUY = 96;
    /** Khóa sổ tháng. */
    public static final int CLOSE_MONTH = 97;
    /** Kho đồ trong nhà. */
    public static final int STOCK = 98;
    /** Ngưỡng báo sắp hết. */
    public static final int MINIMUM_STOCK = 99;
    /** Công thức. */
    public static final int RECIPE = 100;
    /** Thực đơn cần mua gì. */
    public static final int MENU = 101;
    /** So giá. */
    public static final int COMPARE_PRICES = 102;
    /** Chỉ số điện, nước. */
    public static final int METER = 103;
    /** Thùng đồ. */
    public static final int BOXES = 104;
    /** Hành lý. */
    public static final int LUGGAGE = 105;
    /** Chăm thú cưng. */
    public static final int PET_CARE = 106;
    /** Đón trẻ. */
    public static final int CHILD_PICKUP = 107;
    /** Ca trực. */
    public static final int SHIFT = 108;
    /** Đổi ca. */
    public static final int SWAP_SHIFT = 109;
    /** Xếp hàng chờ ca. */
    public static final int SHIFT_QUEUE = 110;
    /** Chốt bình chọn. */
    public static final int DECISION = 111;
    /** Giao việc sau họp. */
    public static final int MEETING_TASKS = 112;
    /** Chi quỹ có người duyệt. */
    public static final int FUND_PAYMENT = 113;
    /** Chia sẻ danh sách. */
    public static final int SHARE_LIST = 114;
    /** Tiến độ nhóm. */
    public static final int TEAM_PROGRESS = 115;
    /** Lịch sử thay đổi. */
    public static final int HISTORY = 116;
    /** Thiết bị xem lịch. */
    public static final int DEVICE = 117;

    /** Lệnh đầu và lệnh cuối trong bảng ví dụ. */
    public static final int FIRST = APPOINTMENT;
    public static final int LAST = DEVICE;

    public static boolean known(int id) {
        return id >= FIRST && id <= LAST;
    }

    /** Dùng được trong nhóm: chăm sóc, ca trực, quỹ và kho chung. */
    public static boolean forGroup(int id) {
        return id >= PET_CARE && id <= HISTORY || id >= STOCK && id <= MENU;
    }

    /** Chỉ có nghĩa khi biết đang nói về nhóm nào. */
    public static boolean needsGroup(int id) {
        return id >= PET_CARE && id < HISTORY;
    }
}
