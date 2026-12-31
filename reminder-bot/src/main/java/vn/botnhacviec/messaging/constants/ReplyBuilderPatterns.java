package vn.botnhacviec.messaging.constants;

/** Mẫu câu ReplyBuilder dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ReplyBuilderPatterns {

    public static final String HELP = """
            🤖 Mình là bot nhắc việc. Cứ nhắn bình thường, ví dụ:
            • nhắc tôi mai 8h nộp bài
            • nhắc tôi chiều nay 3h họp nhóm
            • nhắc tôi thứ 6 tuần sau 14h30 thi
            • nhắc tôi 30 phút nữa gọi mẹ
            • nhắc tôi 20/12 8h thi, nhắc trước 1 ngày
            • nhắc tôi mỗi sáng 7h uống thuốc
            • nhắc tôi thứ 2, 4, 6 lúc 18h học tiếng Anh
            • nhắc tôi ngày 5 hàng tháng đóng tiền nhà
            • nhắc tôi sau 1 tiếng 15 phút lấy đồ
            • cứ 2 tiếng nhắc tôi đứng dậy
            • nhắc tôi từ thứ hai đến thứ sáu 8h chấm công
            • nhắc tôi 17h cuối mỗi tháng chốt sổ
            • nhắc tôi ngày 12/8 hằng năm sinh nhật mẹ

            🧠 Trợ lý cá nhân — lưu thông tin, hỏi lại bất cứ lúc nào:
            • xe mình để tầng B2 → hỏi “xe mình để đâu?”
            • sđt Lan là 0900000000 → hỏi “số điện thoại Lan là gì?”
            • lưu lại màu yêu thích của An là xanh
            • vừa lưu hoặc tìm thấy một ghi chú? Nhắn “sửa lại” hoặc “sửa lại thành …”
            • vừa đặt lịch? Nhắn “đổi sang 9h” để giữ ngày và đổi giờ
            • khi đang sửa, nhắn “hủy” để giữ nguyên
            • “xóa đi”, /xoa và /xoaghichu đều hỏi lại. Bấm 🗑️ Xác nhận xóa hoặc ❌ Hủy trong 5 phút.
            • nhắc tôi ngmai 8h nộp bt → hỏi “mai có việc gì?”
            • ăn trưa ngày 16/12 50k → hỏi “ăn trưa ngày 16/12 hết bao nhiêu?”
            • gửi ảnh (kèm chú thích càng tốt): hóa đơn, giấy tờ…
            • hỏi: pass wifi nhà Nam là gì? · gửi lại ảnh hóa đơn điện
            /ghichu – xem ghi chú · /tim wifi – tìm · /xoaghichu 5 – xóa

            Lệnh:
            /dangnhap hoặc /login – mở trang cá nhân để quản lý, xuất hoặc xóa dữ liệu
            /pin – bảo vệ tài khoản · /khoa – khóa ngay · /privacy – quyền riêng tư
            /id – xem mã tài khoản của bạn trên kênh này
            /chitieu – “ăn sáng 35k”, “mẹ cho 500k”, “thu chi tháng này” hoặc “bắt đầu chuyến Đà Lạt”
            “khoản quen” hoặc “ghi như hôm qua” – bấm nút để ghi lại, khỏi gõ
            /sotay – bộ nhớ, sinh nhật, dự án, hóa đơn, tiết kiệm và thói quen
            /hieusai – các lý do bot hỏi lại trong 7 ngày qua
            /hoc – dạy cách nói riêng, ví dụ “học: đi gym = nhắc tôi mỗi tối 7h tập gym”
            /thu – thử một câu · /dahoc – xem mẫu · /quen 12 – quên mẫu #12
            /list – xem việc sắp tới
            /xoa 2 – xóa việc số 2
            /sua 2 9h – đổi giờ việc số 2
            /caidat – xem cài đặt
            /tomtat 07:00 – giờ tóm tắt buổi sáng (/tomtat tat để tắt)
            /bantin 07:00 21:00 – lịch, hóa đơn, thói quen, sinh nhật; bản sáng kèm thời tiết và tin (/bantin tat để tắt)
            /thoitiet Đà Nẵng – xem thời tiết, chọn nơi · /tintuc – tin mới
            /taichinh – phân tích chi tiêu, dự báo và cảnh báo ngân sách
            Xếp lịch mai đọc sách · Tìm giờ trống mai
            Ảnh kèm /ocr hoặc /ocr thu, /ocr chi · Gửi thoại để xem trước lệnh
            /yenlang 23:00-06:00 – giờ không làm phiền (/yenlang tat để tắt)
            /cuatoi – việc nhóm được giao cho bạn · /xong 12 – xong việc #12
            /lienket – dùng chung với Zalo/Telegram
            /tudong – những việc bot tự gửi · “góp ý: …” – nhắn người làm bot
            /help – xem lại hướng dẫn này

            👥 Làm nhóm: thêm mình vào nhóm Telegram rồi gõ /help trong nhóm.""";

    private ReplyBuilderPatterns() {
    }
}
