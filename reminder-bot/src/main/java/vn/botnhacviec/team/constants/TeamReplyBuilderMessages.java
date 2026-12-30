package vn.botnhacviec.team.constants;

/** Câu trả lời của TeamReplyBuilder. Chỗ %s được điền bằng formatted(). */
public final class TeamReplyBuilderMessages {

    // groupHelp
    public static final String MINH = "mình";
    public static final String CHE_DO_NHOM_GIAO_VIEC = 
            """
                👥 Chế độ nhóm — giao việc và theo dõi tiến độ:
                • /giao @Nam làm slide thứ 5 20h – giao việc có hạn
                • /giao viết báo cáo mai 9h – tự nhận việc
                • /doi_han mai 15h – dời hạn việc bạn vừa giao trong 15 phút
                • /tiendo – xem tiến độ nhóm
                • /xong 12 – đánh dấu xong việc #12
                • /huyviec 12 – hủy việc #12 (người giao / trưởng nhóm)
                • /web – link xem tiến độ trên trình duyệt
                Gọi tên mình rồi nói thường cũng được, ví dụ “bot ơi slide xong chưa?”

                Người được giao sẽ được nhắc trước hạn 1 ngày và 2 giờ.
                📩 Mỗi người nên nhắn /start riêng với %s để nhận nhắc riêng; chưa nhắn thì mình nhắc trong nhóm.""";

    // assigned
    public static final String DA_GIAO = "📌 Đã giao #";
    public static final String HAN = "\n⏰ Hạn: ";
    public static final String SE_NHAC = "\n🔔 Sẽ nhắc ";
    public static final String TRUOC_1_NGAY_VA_2 = " trước 1 ngày và 2 giờ";
    public static final String TRUOC_HAN = " trước hạn";
    public static final String KHONG_CO_HAN = "\n(không có hạn)";
    public static final String WARNING_MARK = "\n⚠️ ";
    public static final String CHUA_NHAN_RIENG_VOI = " chưa nhắn riêng với ";
    public static final String NEN_MINH_SE_NHAC_TRONG = " nên mình sẽ nhắc trong nhóm. Nhắn /start riêng với mình để nhận nhắc riêng nhé!";
    public static final String XONG = "✔️ Xong";

    // progress
    public static final String TIEN_DO_NHOM = "📊 Tiến độ nhóm ";
    public static final String XONG_7_NGAY = " xong (7 ngày) · ⏳ ";
    public static final String DANG_LAM = " đang làm · 🔴 ";
    public static final String TRE_HAN = " trễ hạn\n";
    public static final String CHUA_CO_VIEC_NAO_GIAO = "\nChưa có việc nào. Giao việc: /giao @ten việc thứ 5 20h";
    public static final String OPEN_TASK_MARK = "🔴 #";
    public static final String HAN_2 = " — hạn ";
    public static final String DONE_TASK_MARK = "\n✅ #";
    public static final String XONG_VIEC_NAO_THI_GO = "\n\nXong việc nào thì gõ /xong <số>, vd /xong ";

    // myTasks
    public static final String BAN_KHONG_CO_VIEC_NHOM = "🎉 Bạn không có việc nhóm nào đang chờ.";
    public static final String VIEC_NHOM_CUA_BAN = "🗂️ Việc nhóm của bạn (%s):\n";
    public static final String XONG_VIEC_NAO_THI_GO_2 = "\n\nXong việc nào thì gõ /xong <số>";

    // done
    public static final String DA_XONG = "✅ %s đã xong #%s: %s";

    // overdue
    public static final String VIEC_CUA_DA_QUA_HAN = "🔴 Việc #%s \"%s\" của %s đã quá hạn (%s).";
    public static final String DA_XONG_ROI = "✔️ Đã xong rồi";

    // weekly
    public static final String TONG_KET_TUAN_NHOM = "📅 Tổng kết tuần — nhóm ";
    public static final String DA_XONG_2 = "✅ Đã xong: ";
    public static final String VIEC = " việc\n";
    public static final String CON_LAI = "⏳ Còn lại: ";
    public static final String VIEC_2 = " việc (🔴 ";
    public static final String TRE_HAN_2 = " trễ hạn)";
    public static final String DONG_GOP = "\n\n🏆 Đóng góp:";
    public static final String VIEC_3 = " việc";
    public static final String CHUC_CA_NHOM_TUAN_MOI = "\n\nChúc cả nhóm tuần mới hiệu quả! 💪 Xem chi tiết: /tiendo";
    public static final String MY_TASKS = "👤 Việc của tôi";


    private TeamReplyBuilderMessages() {
    }
}
