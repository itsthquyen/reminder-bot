package vn.botnhacviec.expense.constants;

import java.util.regex.Pattern;

/** Mẫu câu ExpenseConversationService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ExpenseConversationPatterns {

    public static final Pattern START = Pattern.compile("^(?:/chuyen|(?:bat dau|mo|tao) chuyen(?: di choi| di)?)(?:\\s*:\\s*|\\s+)");
    public static final Pattern TRIP_ID = Pattern.compile("(?<!\\S)#(\\d{1,18})\\b");
    public static final String HELP = """
            💰 Sổ thu chi · VND
            • Tạo ví Tiền mặt 2tr · Dùng ví Tiền mặt · Ăn sáng 35k từ ví Tiền mặt
            • Chuyển 500k từ ví A sang ví B · Danh sách ví · Lịch sử chuyển ví
            • Tôi trả 900k tiền ăn chia đều tôi, Nam, Lan · Ứng hộ Nam 200k, Lan 100k
            • /ai ăn sáng 30k, nhận lương 12tr · Chỉ ghi sau khi xác nhận
            • Tôi đang nợ Nam 2tr · Đã trả Nam 500k · Lịch sử nợ Nam · Đã trả hết nợ Nam
            • Vay của Nam 2tr · Nam mượn tôi 500k · Đã trả 300k cho Nam · Công nợ
            • Tháng này đã trả nợ bao nhiêu? · Đã thu hồi nợ tháng trước bao nhiêu?
            • Nam nợ tôi 500k · Nam trả tôi 100k · Ai nợ tôi? · Lịch sử phải thu Nam
            • Đặt ngân sách ăn uống 3tr · Ngân sách ăn uống còn bao nhiêu? · Nếu chi thêm 200k?
            • Lần nào Grab cũng xếp Đi lại · Quy tắc chi tiêu · Bỏ quy tắc #1
            • Trong đó 800k khách sạn, 600k vé xe · Còn lại là ăn uống
            • Sửa thành 80k · Được hoàn 50k tiền áo · Tổng tiền ra hôm nay
            • Gửi lại cùng tên để cập nhật số còn nợ. Nợ được lưu riêng với thu chi.
            • Trưa nay mình ăn mì Indo 20k nhé
            • Mẹ cho 500k · Lương về 12tr
            • Chạy Shopee 350k · Chạy Grab 250k · Thưởng 1tr · Freelance 800k
            • Thu Shopee tháng này · Tiền vào khi chạy Grab tháng 11 và 12 · Còn lương thì sao?
            • Thu chi hôm nay · Tổng thu tháng này · Còn bao nhiêu tiền?
            • Tổng chi theo danh mục tháng này · Tiền xăng tháng 11 · Còn gửi xe thì sao?
            • Sửa xe 250k · Đi chợ 180k · Tiền điện 450k · Mừng cưới 1tr
            • Mai 8h nhắc mua đồ 100k → chỉ đặt lịch
            • Bắt đầu chuyến Đà Lạt
            • “Cơm và trà đá 50k” ghi chung 1 khoản 50.000 đ.
            • “Cơm 40k và trà đá 10k” tách thành 2 khoản. Có thể xuống dòng thay cho “và”. Xem trước rồi bấm lưu.
            • Hôm qua 50k cà phê
            • Hôm nay tiêu bao nhiêu? · Tổng chi tháng này
            • Thu chi từ 15/12 đến 16/12 · Chi tiết thu chi 15/12 - 16/12
            • Tổng hợp theo ngày · Tổng hợp theo tháng
            • Kết thúc chuyến · Danh sách chuyến
            • Tổng chi chuyến #1 · Mở chuyến #1
            • Ngoài chuyến, gửi “ăn sáng 30k”. Dùng +50k hoặc -50k nếu chỉ có số tiền.
            • Tổng thu, tổng chi và chênh lệch chỉ tính các khoản đã ghi.
            • Tổng chi tất cả tháng này · Chi tiết chi tiêu hôm nay
            • Sửa khoản #12 45k (hoặc “đổi #12 thành 45k”) · Xóa khoản #12""";
    public static final Pattern RECENT_CORRECTION = Pattern.compile(
            "^(?:sua|doi)(?: lai)? (?:cai|khoan|giao dich) (?:vua roi|vua ghi|hoi nay|luc nay) (?:thanh|sang) (\\d+(?:k|tr|d))$");

    // handle
    public static final Pattern HIEUSAI_BOT_CHUA_HIEU = Pattern.compile("/hieusai|bot chua hieu gi|thong ke cau chua hieu");
    public static final Pattern NHAC_GHI_LUU_TIM = Pattern.compile("(?s).*(?:\\bnhac\\b|^ghi:|^luu |^tim ).*");
    public static final Pattern NO_TRA_CHI_THU = Pattern.compile(".*\\b(?:no|tra|chi|thu|chuyen|dong y|xac nhan)\\b.*");
    public static final Pattern HANDLE_PATTERN = Pattern.compile("[.!?]+$");
    public static final Pattern XAC_NHAN_6 = Pattern.compile("xac nhan [0-9]{6}");
    public static final Pattern NHAC_GHI_CHU_LUU = 
            Pattern.compile("(?s).*(?:\\b(?:nhac|ghi chu|luu|tim|ngay mai|bao nhieu|tong chi|tong thu)\\b|^ghi:|^/).*");
    public static final Pattern QUAY_LAI_TIEP_TUC = 
            Pattern.compile("(?:quay lai|tiep tuc)(?: khoan no| so no| phai thu| thu chi| bao cao| giao dich)");
    public static final Pattern THU_CHI_BAO_CAO = Pattern.compile(".*(thu chi|bao cao|giao dich)$");
    public static final Pattern THOI_SUA_DOI_THANH = Pattern.compile("(?:\\d+.* thoi|(?:sua |doi thanh |trong do |bao gom |con lai la ).*)");

    // withWallet
    public static final Pattern WITH_WALLET_PATTERN = Pattern.compile("[ \\t]+");
    public static final Pattern WITH_WALLET_PATTERN_2 = Pattern.compile("[.!]+$");
    public static final Pattern NHAC_DAT_LICH_HEN = Pattern.compile("(?s).*(?:\\b(?:nhac|dat lich|hen gio|ghi chu|luu|tim)\\b|^ghi:|^note:|^/).*");
    public static final Pattern DONG_XAC_NHAN_OK = Pattern.compile("dong y|xac nhan|ok|co");
    public static final Pattern HUY_THOI_KHONG_BO = 
            Pattern.compile("huy|thoi|khong|bo qua|.*\\b(?:thu chi|tong|hom nay|hom qua|thang nay|thang truoc|ghi chu|nhac|so du|ngan sach|danh sach|bao nhieu|lich su|tuan nay|tai khoan|no ai|ai no)\\b.*");
    public static final Pattern WITH_WALLET_PATTERN_1 = Pattern.compile("[\\p{L} ,;&'-]{1,300}");
    public static final Pattern VA_VOI = Pattern.compile("(?iuU)\\s*[,;]\\s*|\\s+(?:và|va|với|voi|&)\\s+");
    public static final Pattern HUY_THOI_KHONG_BO_2 = Pattern.compile("huy|thoi|khong|bo qua");
    public static final Pattern GHI_CHU_LUU_TIM = Pattern.compile("(?s)^(?:ghi:|ghi chu |luu |tim |note:|nhac |dat lich |hen gio ).*");
    public static final Pattern NHAC_DAT_LICH_HEN_2 = Pattern.compile("(?s).*\\b(?:nhac|dat lich|hen gio)\\b.*");
    public static final Pattern LICH_SU_CHUYEN_VI = Pattern.compile("lich su (?:chuyen vi|ung ho)\\??");
    public static final Pattern DA_TRA_ROI_THEM = 
            Pattern.compile("da tra roi|u da tra roi|tra them|vay them|nhan lai|cho vay them|giu tong|doi tong|k|tr|d");
    public static final Pattern PEOPLE_UNIT_WHO_PAY = Pattern.compile("PEOPLE|UNIT|WHO|PAY_AMOUNT|DIRECTION|BONUS");
    public static final Pattern TONG_CHI_THU_THONG = Pattern.compile(".*\\b(?:tong chi|tong thu|thu chi|thong ke|bao cao|bao nhieu)\\b.*");

    // route
    public static final Pattern THOI_DUNG_SUA_KHOAN = 
            Pattern.compile("(?:thoi |a )?(?:dung sua|khoan sua|khoi sua|huy sua|giu lai|giu nguyen|bo qua|khong sua|ko sua|cai vua roi huy)(?: nua| di| dau)?");
    public static final Pattern THOI_DUNG_XOA_KHOAN = 
            Pattern.compile("(?:thoi )?(?:dung xoa|khoan xoa|giu lai|huy xoa|khong xoa|ko xoa|giu nguyen|huy)(?: nua| di)?");
    public static final Pattern XOA_KHOAN_GIAO_DICH = 
            Pattern.compile("^xoa (?:khoan|giao dich) (dau tien|cuoi|cuoi cung|thu (?:nhat|hai|ba|[1-9][0-9]?))(?: di)?$");
    public static final Pattern XOA_BO_HUY_KHOAN = 
            Pattern.compile("(?:xoa|bo|huy) (?:khoan(?: chi| thu)?|giao dich|cai) (?:nay|do|vua roi|vua ghi|hoi nay|luc nay)(?: di)?"
                + "|(?:cai|khoan|giao dich) (?:vua roi|luc nay|hoi nay|nay) (?:huy|xoa)(?: di)?");
    public static final Pattern NAY_AN_CHI_THU = Pattern.compile("^nay (?:an|chi|thu|mua|di|uong|tieu|het|ton) .*");
    public static final Pattern DONG_XAC_NHAN = Pattern.compile("dong y|xac nhan");
    public static final Pattern CAI_KHOAN_GIAO_DICH = Pattern.compile("(?:cai |khoan |giao dich )?(?:hoi nay|vua roi|luc nay)(?: a)?|khoan gan nhat");
    public static final Pattern NO = Pattern.compile(".*\\bno\\b.*");
    public static final Pattern DONG_XAC_NHAN_OK_2 = Pattern.compile("^(?:dong y|xac nhan|ok|co|sua .*|doi .*|xoa khoan .*)");
    public static final Pattern HUY_THOI_BO_QUA = Pattern.compile("huy|thoi|bo qua|khong");
    public static final Pattern GHI_CHU_NOTE_LUU = Pattern.compile("(?s)^(?:ghi:|ghi chu |note:|luu |tim |nhac |dat lich |hen gio ).*");
    public static final Pattern TRA_VAY_NO = Pattern.compile(".*\\b(?:tra|vay|no)\\b.*");
    public static final Pattern NGHIN_NGAN_TR_TRIEU = Pattern.compile("k|nghin|ngan|tr|trieu|d|dong");
    public static final Pattern LIT_XI_CHAI_THOI = Pattern.compile(".*\\b\\d+ *(?:lit|xi|chai)(?: thoi| nha| nhe)?[.!?]*$");
    public static final Pattern LIT_XI_CHAI = Pattern.compile("(?iuU)\\b\\d+ *(?:lít|lit|xị|xi|chai)\\b.*$");
    public static final Pattern LIT_XI_CHAI_2 = Pattern.compile("^.*\\b(\\d+ *(?:lit|xi|chai)).*$");
    public static final Pattern MUA_CHI_TIEU_DO = 
            Pattern.compile(".*\\b(?:mua|chi|tieu|do xang|an|uong|tra|vay|no|luong|nhan|taxi|grab)\\b.* \\d{1,3}$");
    public static final Pattern NEU_GIA_SU_TOI = Pattern.compile("^(?:neu |gia su )(?:toi |minh )?(?:mua|chi|dong|tieu) .*");
    public static final Pattern TOI_MINH_DA_VUA = Pattern.compile("^(?:toi |minh )?(?:da |vua )?rut (?:tien |atm ).*\\bphi .*");
    public static final Pattern CHUA_NHAC_MAI_KHONG = Pattern.compile(".*\\b(?:chua|nhac|mai|khong|se|du tinh)\\b.*");
    public static final Pattern CHI_TIEU = Pattern.compile(".*\\b(?:chi tieu|chi) \\d+.*");
    public static final Pattern LUONG_THU_NHAP_CHAY = Pattern.compile(".*\\b(?:luong|thu nhap|chay|doanh thu)\\b.*\\btru\\b.*\\bnhan\\b.*");
    public static final Pattern MAI_CHUA_SE_NEU = Pattern.compile(".*\\b(?:mai|chua|se|neu|khong|hom qua|hom kia|thang|tuan|qua|\\d+/\\d+)\\b.*");
    public static final Pattern TR_CHIA_DEU_NGUOI = Pattern.compile(".*?([0-9]+)(k|tr)\\b.*?chia deu ([1-9][0-9]?) nguoi.*(?:ca toi|ca minh).*");
    public static final Pattern TOI_MINH_TUI_DA = Pattern.compile("^(?:toi |minh |tui )?(?:da |vua )?(?:tra|chi|ung) .*");
    public static final Pattern DU_DINH_SAP_TRA = 
            Pattern.compile("(?s).*\\b(?:du dinh|sap tra|dinh tra|chua tra|neu toi|gia su|neu minh|neu tra|co nen|gia bao nhieu)\\b.*");
    public static final Pattern CHUYEN_KHOAN_NOI_BO = 
            Pattern.compile("(?s).*\\b(?:chuyen khoan noi bo|rut (?:tien|atm)|chuyen .*sang vi|chia deu|chi tieu toi da|ngan sach|han muc|du tinh|neu mua|neu tra|neu dong|chua tra|khong tra)\\b.*");
    public static final Pattern CHI_THU_TIEN_VAO = Pattern.compile("(?:chi|thu|tien vao|tien ra)(?: .*)?");
    public static final Pattern THU_CHI_THANG_TUAN = 
            Pattern.compile(".*\\b(thu chi|thang|tuan|bao nhieu|tong|khong|chua|nhac|mai|theo ngay|hom qua|hom nay)\\b.*");
    public static final Pattern THU_TIEN_VAO = Pattern.compile("^(thu|tien vao).*");
    public static final Pattern THU_CHI_TIEN_VAO = Pattern.compile("(?iu)^(thu|chi|tiền vào|tiền ra|tien vao|tien ra) *");
    public static final Pattern CUNG_HOM_QUA_NAY = Pattern.compile("(?:cung )?hom (qua|nay)");
    public static final Pattern CON_THUONG_THEM = Pattern.compile("con thuong them .*");

    // normal
    public static final Pattern HUY_THOI_GIU_NGUYEN = Pattern.compile("huy|thoi|giu nguyen|khong");
    public static final Pattern XOA_KHOAN_CHI = Pattern.compile("^xoa khoan(?: chi)? #?(\\d{1,18})$");

    // respond
    public static final Pattern THE_SO_VOI_THANG = Pattern.compile("(?:the )?so (?:voi )?thang truoc(?: thi sao)?");
    public static final Pattern THE_VAY_CON_HOM = 
            Pattern.compile("(?:the |vay )?(?:con )?(?:hom nay|hom qua|hom kia|thang nay|thang truoc|ca thang|tuan nay|tuan truoc|thang \\d{1,2}(?:/\\d{4})?|(?:chia |tong hop )?theo (?:ngay|thang))(?: thi sao)?");
    public static final Pattern DU_BAO_NHIEU_CON = Pattern.compile(".*(?:du bao nhieu|con bao nhieu trong vi).*");
    public static final Pattern HOM_NAY_QUA_THANG = 
            Pattern.compile(".*\\b(?:hom nay|hom qua|thang nay|thang truoc|tuan nay|tuan truoc) (?:co )?thu (?:duoc )?(?:bao nhieu|bn).*");
    public static final Pattern GHI_CHU_LUU_NOTE = 
            Pattern.compile("^(?:ghi:|ghi chu|luu|note:|nhac|tim|mk |mat khau|pass |dat lich|sua lai|doi sang|huy).*");
    public static final Pattern KET_THUC_DONG_CHUYEN = Pattern.compile("(?:ket thuc|dong) chuyen(?: di| nay| di choi)?");
    public static final Pattern XEM_DANH_SACH_CHUYEN = Pattern.compile("(?:xem )?(?:danh sach chuyen|cac chuyen|chuyen dang mo)(?: di)?");
    public static final Pattern NHAC_GHI_NHO_DAT = Pattern.compile(".*\\b(?:nhac|ghi nho|dat lich|hen gio)\\b.*");
    public static final Pattern BAO_NHIEU_NHIU_BN = 
            Pattern.compile(".*\\b(?:bao nhieu|bao nhiu|bn|may tien|thong ke|bao cao|tong thu|tong hop|xem lai|chi tiet)\\b.*");
    public static final Pattern TONG_BAO_CAO_THONG = 
            Pattern.compile(".*\\b(?:tong|bao cao|thong ke|bao nhieu|bn|may tien|chi tiet|theo|xem|het nhiu|het may|het bao nhieu)\\b.*");
    public static final Pattern TONG_HOP_THONG_KE = Pattern.compile("(?:tong hop|thong ke|bao cao|chia) theo (?:ngay|thang).*");
    public static final Pattern CHI_TIEU_TON_HET = 
            Pattern.compile(".*\\b(?:chi|tieu|ton|het) (?:het )?(?:bn|bao nhieu|bao nhieu tien|bao nhiu|may tien)\\b.*");
    public static final Pattern TONG_KET_HOP_THONG = Pattern.compile("(?:tong ket|tong hop|thong ke) chuyen(?: di| nay)?");
    public static final Pattern THU_CHI_TONG_TIEU = Pattern.compile(".*\\b(?:thu chi|tong chi|tong thu|chi tieu|da chi|da tieu|thu nhap)\\b.*");
    public static final Pattern RESPOND_PATTERN = Pattern.compile(".*\\d{1,2}/\\d{1,2}.*\\d{1,2}/\\d{1,2}.*");
    public static final Pattern MAI_NGAY_KIA_TUAN = Pattern.compile(".*\\b(?:mai|ngay kia|tuan sau|moi ngay|hang ngay|hang thang|\\d+[hg]\\d*)\\b.*");
    public static final Pattern RESPOND_PATTERN_2 = Pattern.compile("\\d{1,8}");
    public static final Pattern RESPOND_PATTERN_3 = Pattern.compile("#(?!\\d{1,18}$).*");
    public static final Pattern RESPOND_PATTERN_4 = Pattern.compile("^,? *");
    public static final Pattern CHUYEN_NAY_DI_DANG = Pattern.compile(".*\\bchuyen (?!nay|di |dang mo).*");
    public static final Pattern VAY_MUON_CHUYEN_KHOAN = Pattern.compile(".*\\b(?:vay|muon|chuyen khoan|tra no|rut tien)\\b.*");
    public static final Pattern DI = Pattern.compile("di [a-z ]+");

    /** Câu trả lời là danh sách nợ. Danh sách có nhiều người thì “sửa thành 90k” không còn rõ là của ai. */
    public static final Pattern DEBT_BOOK = Pattern.compile("Công nợ ·|(?:Người đang nợ bạn|Sổ nợ)\\n");

    private ExpenseConversationPatterns() {
    }
}
