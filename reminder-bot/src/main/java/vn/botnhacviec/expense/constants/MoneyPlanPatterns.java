package vn.botnhacviec.expense.constants;

import java.util.regex.Pattern;

/** Mẫu câu MoneyPlanService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class MoneyPlanPatterns {

    public static final Pattern CREATE=Pattern.compile("^(?:tao|mo|them) vi (.+)$");
    public static final Pattern TRANSFER=Pattern.compile("^chuyen (.+?) tu (?:vi )?(.+?) (?:sang|den|vao) (?:vi )?(.+?)(?:,? phi (.+))?$");
    public static final Pattern SPLIT=Pattern.compile("^(?:(?:toi|minh|tui) )?(?:da |vua )?(?:tra|chi|ung|thanh toan) (.+?)[, ]+chia(?: deu)? (?:cho )?(.+)$");
    public static final Pattern FRONT=Pattern.compile("^(?:(?:toi|minh|tui) )?(?:da |vua )?(?:ung (?:ho|cho)|tra (?:ho|giup)) (.+)$");

    // price
    public static final Pattern PRICE_PATTERN_0 = Pattern.compile("[1-9]\\d{3,7}|0");

    // parse
    public static final Pattern PARSE_PATTERN = Pattern.compile("[.!?]+$");
    public static final Pattern HOAN_TAC_HUY_HOA = 
            Pattern.compile("^(?:hoan tac|huy) (?:hoa don chung|hoa don ung ho|ung ho)(?: #?([0-9]{1,18})| vua roi| gan nhat)?$");
    public static final Pattern DANH_SACH_VI_CAC = Pattern.compile("danh sach vi|cac vi|so du vi|tong tien cac vi|toi co nhung vi nao|/vi");
    public static final Pattern SO_DU_VI_XEM = Pattern.compile("(?:so du vi|xem vi) .+|vi .+ (?:con|co) bao nhieu(?: tien)?");
    public static final Pattern CON_CO_BAO_NHIEU = Pattern.compile(" (?:con|co) bao nhieu(?: tien)?$");
    public static final Pattern SO_DU_VI_XEM_2 = Pattern.compile("^(?:so du vi|xem vi|vi) ");
    public static final Pattern GHI_CHU_LUU_TIM = Pattern.compile("(?s)^(?:ghi:|ghi chu |luu |tim |nhac |note:|dat lich ).*");
    public static final Pattern TAO_VI_MO_THEM = 
            Pattern.compile("^(?:tao vi|mo vi|them vi|chuyen |ung ho |tra ho |tra giup |tôi tra |toi tra |chi ).*");
    public static final Pattern NGAY_MAI_DU_DINH = 
            Pattern.compile(".*\\b(?:ngay mai|du dinh|du kien|tuan sau|se|dinh|sap|cho hoi|neu|gia su|huy|khong|ko|chua)\\b.*");
    public static final Pattern DUNG_VI_CHON_MAC = 
            Pattern.compile("^(?:dung vi|chon vi|vi mac dinh|dat vi mac dinh|luu tru vi|doi ten vi) (.+?)(?: thanh (.+))?$");
    public static final Pattern SO_DU_BAN_DAU = Pattern.compile("(?iuU) (?:số dư|so du|ban đầu|ban dau|có|co)$");
    public static final Pattern CHIA_DEU_CHO_UNG = 
            Pattern.compile(".*\\b(?:chia deu|chia cho|ung ho|ung cho|tra ho|tra giup|chia toi|chia minh)\\b.*");
    public static final Pattern CHIA_DEU_NGUOI = Pattern.compile(".*chia deu [0-9]+ nguoi.*");
    public static final Pattern VA_VOI = Pattern.compile("(?iuU)\\s*[,;]\\s*|\\s+(?:và|va|với|voi|&)\\s+");
    public static final Pattern TOI_MINH_TUI_TO = Pattern.compile("(?iuU)^(tôi|toi|mình|tui|tớ|t)$");
    public static final Pattern PARSE_PATTERN_2 = Pattern.compile("[\\p{L}]+(?:[ '-][\\p{L}]+)*");
    public static final Pattern NGUOI_CA_TOI_TINH = 
            Pattern.compile(".*\\b(?:nguoi|ca toi|tinh|khong|roi|het|them|cho|tra|vi|chua|ngay|nhac|mai nay|hom qua)\\b.*");
    public static final Pattern NHAC_DU_KIEN_TINH = Pattern.compile(".*\\b(?:nhac|du kien|du tinh|neu|chua|mai se|sap|hom qua|hom kia)\\b.*");

    private MoneyPlanPatterns() {
    }
}
