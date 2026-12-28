package vn.botnhacviec.language.constants;

import java.util.regex.Pattern;

/** Mẫu câu NoteLanguage dùng để nhận ý. Biên dịch sẵn một lần. */
public final class NoteLanguagePatterns {

    public static final String ME="(?:minh|toi|tui|to|em|t|mk)";
    public static final String HELP="(?:giup|dum|gium|ho|cho)";
    public static final String ADDRESS="^(?:(?:e |nay )?bot(?: oi)?[,! ]+)?";
    public static final Pattern LITERAL=Pattern.compile(ADDRESS+"(?:ghi(?: *nho| chu| lai)?|luu(?: lai)?|note|save)\\s*:\\s*");
    public static final Pattern SAVE=Pattern.compile(ADDRESS
            +"(?:(?:hay|lam on|nho ban|ban|giup "+ME+"|"+ME+" muon|ban giup "+ME+"|phien ban) )?"
            +"(?:(?:luu|ghi|note)(?: lai)? "+HELP+" "+ME+" (?:vao (?:so tay|ghi chu)|noi dung sau:|thong tin nay:)|"
            +"(?:ghi|them|viet|chep)(?: lai)? vao (?:so tay|so ghi chu|ghi chu|muc ghi chu)|"
            +"(?:tao|them|luu) (?:mot |1 )?(?:ban note|note moi)|note nhanh|chep lai|"
            +"luu(?: lai)?(?: vao (?:so tay|ghi chu|so ghi chu|muc ghi chu)| thanh ghi chu)?|ghi (?:nho|chu|lai|nhanh)(?: lai)?|"
            +"(?:tao|them|viet) (?:cho "+ME+" )?(?:mot |1 )?ghi chu(?: moi)?|"
            +"(?:note|save)(?: lai)?|nho (?:giup|ho|dum|gium|la|rang)|hay nho|"
            +"ghi (?="+HELP+" ))"
            +"(?: "+HELP+" "+ME+"\\b| (?:giup|gium|dum)\\b|(?<= giup| gium| dum| ho) "+ME+"\\b)?(?: rang\\b)?(?:\\s*[:,-]\\s*|\\s+)");
    public static final Pattern QUESTION=Pattern.compile("(?s).*(?:\\?|\\b(?:da luu gi|luu chua|ghi gi|o dau|la gi|la j|la ai|bao nhieu|may gio|khi nao|con khong|duoc khong|duoc ko|nao nhi|gi vay|hom nao|ngay nao|dang luu gi))\\s*[.!]*$");
    public static final Pattern RELATIVE=Pattern.compile("^(?:ghi chu|note) (?:cua (?:minh|toi)|(?:gan|moi) nhat|(?:vua|moi|da) (?:luu|ghi)|hom (?:nay|qua|kia)|tuan (?:nay|truoc)|thang (?:nay|truoc)|thu (?:nhat|hai|ba|tu|nam|sau|bay|tam|chin|muoi|\\d+)|so \\d+|#\\d+|cuoi cung)(?: ve .+| la gi| co gi)?[.!?]*$");
    public static final Pattern READ=Pattern.compile("^(?:(?:tim|kiem|tim kiem|mo|xem|doc|gui|lay|tra cuu|liet ke|loc|hien thi|dua|luc)(?: lai)?(?: "+HELP+" "+ME+")?(?: trong)?|"
            +"cho "+ME+" (?:xem|doc|xin|coi)(?: lai)?|nhac lai cho "+ME+"|"+ME+" (?:muon|can) (?:tim|xem|doc|coi)(?: lai)?)"
            +" (?:cac |nhung |tat ca |tat ca cac |cai |ban |mau |[1-5] )?(?:ghi chu|note|thong tin da luu|noi dung da luu|danh sach da luu)\\b");
    public static final Pattern FIND_TOPIC=Pattern.compile("^(?:(?:trong )?(?:cac |nhung )?(?:ghi chu|note) (?:nao |gi )?(?:co nhac (?:den|toi)|co noi (?:ve|den)|lien quan (?:den|toi)|chua cum tu|chua tu khoa|chua tu|co chu|co tu|ve)|"
            +"(?:truoc day |hom bua |lan truoc |hoi nay )?(?:"+ME+" )?(?:co |da |tung )?(?:ghi chu|ghi lai|note|luu lai|luu|ghi) (?:nhung )?gi (?:ve|lien quan den)|"
            +"(?:tim|kiem|luc|xem|doc)(?: lai)? (?:trong )?(?:cac |nhung )?(?:ghi chu|note) (?:ve|lien quan den|co nhac den)) +(.+)$");
    public static final Pattern RECENT=Pattern.compile("^(?:[1-5] )?(?:ghi chu|note) (?:moi nhat|gan nhat|vua luu|vua ghi|gan day|moi day|moi luu|moi ghi|gan day nhat)(?: cua "+ME+")?$");
    public static final Pattern COUNT=Pattern.compile("\\b([1-5]) (?:ghi chu|note)\\b");
    public static final Pattern POLITE=Pattern.compile("^(?:(?:e |nay )?bot(?: oi)?[,! ]+)?(?:(?:lam on|phien ban|ban oi,?|ban) )?");
    public static final Pattern SAVED=Pattern.compile("^(?:"+ME+" )?(?:da |vua |moi )?(?:luu|ghi|ghi chu|note) (?:nhung )?(?:gi|cai gi|gi ve .+)(?: .*)?$");
    public static final Pattern PERIOD=Pattern.compile("\\b(?:hom (?:nay|qua|kia)|tuan (?:nay|truoc)|thang (?:nay|truoc)"
            +"|(?<=ghi chu |da luu |note )(?:ngay \\d{1,2}/\\d{1,2}(?:/\\d{4})?|thang \\d{1,2}(?:/\\d{4})?))\\b");
    public static final Pattern FIELD_QUERY=Pattern.compile("^(?:(?:cho (?:toi|minh) (?:xem|xin)|tim lai|doc lai|nhac lai(?: cho (?:toi|minh))?) )?"
            +"(?:ma (?:dat (?:cho|phong|ve)|don hang|don|booking|van don|van chuyen|hop dong|sinh vien)|"
            +"so (?:hop dong|lien he|lien lac|phong)|tracking|booking|pnr|duong dan|link|email|sdt|bienso|diachi|mssv|mst)\\b.*");
    public static final String CONTACT_FIELD="email|e-mail|mail|sdt|so dien thoai|so dt|so lien he|so lien lac|dia chi|dchi|sinh nhat|sn|bien so xe|bsx|ma sinh vien|mssv|mst";
    public static final Pattern CONTACT=Pattern.compile("^("+CONTACT_FIELD+") (?:cua )?([a-z]+(?:[ '-][a-z]+){0,6}?)(?:\\s*[:=]| la | ngay (?=\\d)| (?=\\+?\\d|\\S+@))");
    public static final Pattern NEXT_FIELD=Pattern.compile("^(?:the |vay )?(?:con )?("+CONTACT_FIELD+")(?: (?:cua )?(?:ban ay|nguoi do|anh ay|chi ay|co ay|ban do))?(?: thi sao| nua| la gi| bao nhieu)?$");
    public static final Pattern OTHER=Pattern.compile("^(?:the |vay )?con (?:cua )?([a-z]+(?:[ '-][a-z]+){0,5}?)(?: (thi sao|thi the nao|nua))?$");

    // question
    public static final Pattern NHE_NHI_NHA_VOI = Pattern.compile(",? (?:nhé|nhe|nhỉ|nha|với|dùm mình|giúp mình|hộ mình|giúp tôi|đi bạn|được không)$");
    public static final Pattern QUESTION_PATTERN = Pattern.compile("[?!.]+$");

    // fieldQuestion
    public static final Pattern DAT_LICH_HEN_GIO = Pattern.compile(".*\\b(?:dat lich|hen gio|phut nua|gio nua|tieng nua)\\b.*");
    public static final Pattern LA_GI_SO_MAY = Pattern.compile(".*\\b(?:la gi|la j|so may|may nhi|o dau|bao nhieu|ten gi|dau roi)\\b.*");

    // recall
    public static final Pattern GHI_CHU_NOTE_NAO = Pattern.compile("(?:ghi chu|note) nao\\b.*");
    public static final Pattern GHI_CHU_NOTE_NGAY = Pattern.compile("(?:ghi chu|note) (?:ngay \\d{1,2}/\\d{1,2}|thang \\d{1,2})(?:/\\d{4})?");
    public static final Pattern TIM_LOC_XEM_LIET = 
            Pattern.compile("(?:tim|loc|xem|liet ke) (?:lai )?(?:cac )?(?:ghi chu )?(?:gan nhan |co the |the )?#[a-z][a-z0-9_-]*");
    public static final Pattern HOM_NAY_QUA_KIA = 
            Pattern.compile("(?:hom (?:nay|qua|kia)|tuan (?:nay|truoc)|thang (?:nay|truoc)) (?:toi |minh |tui )?(?:da )?(?:luu|ghi|ghi chu|note) (?:nhung )?gi.*");
    public static final Pattern GHI_CHU_NOTE_DA = 
            Pattern.compile("(?:ghi chu|note) .+ (?:da luu|minh da luu|toi da luu|con khong|o dau|la gi|gi vay)");
    public static final Pattern XEM_GUI_DOC_MO = 
            Pattern.compile("(?:xem|gui|doc|mo|tim) lai (?:cai|muc|thong tin|noi dung) (?:vua|moi|da) (?:luu|ghi).*");

    // save
    public static final Pattern DUNG_LUU_KHOI_CHUA = 
            Pattern.compile(".*\\b(?:dung luu|khoi luu|chua can luu|luu chua|luu (?:dung|duoc|xong|lai|roi|het|du|gi)(?: roi)? chua|da ghi chua|hay khong|chua nhi|co khong)\\b[.!?]*$");
    public static final Pattern SAVED_YET = Pattern.compile("(?:(?:đúng|được|xong|rồi|lại|đủ|hết) )*chưa(?!\\p{L}).*");
    public static final Pattern NHO_RANG = Pattern.compile("(?s).*\\b(?:nhổ|nhỏ|nhỡ|răng)\\b.*");
    public static final Pattern KHON_HAM_SUA_SAU = Pattern.compile("^(?:khon|ham|sua|sau|het|\\d+).*");
    public static final Pattern SAU_LAI_GIUP_HO = Pattern.compile("sau|lai|giup|ho|dum|gium|chua|gi|gi nhi|gi khong|nham\\b.*|(?:la |cho )?(?:ngay )?(?:hom qua|hqua|hom kia|bua qua|hom nay)(?: nhe| nha| di| giup)*");
    public static final Pattern GHI_GIUP_HO_DUM = Pattern.compile("^ghi (?:giup|ho|dum|gium) .*");
    public static final Pattern KHOAN_THU_CHI_NO = Pattern.compile("^(?:khoan )?(?:thu|chi|no|vay|tra|nhac)\\b.*");
    public static final Pattern NHE_NHA_BOT_GIUM = 
            Pattern.compile("(?iuU)(?:,? (?:nhé|nha|nhe|nha bot|giùm mình|giúp mình|hộ mình|giúp tôi|hộ tôi|nhé bot))[.!]*$");

    // topic
    public static final Pattern XEM_GUI_DOC_MO_2 = 
            Pattern.compile("(?:xem|gui|doc|mo|tim) lai (?:cai|muc|thong tin|noi dung) (?:vua|moi) (?:luu|ghi)");
    public static final Pattern MOI_NHAT_GAN_VAY = Pattern.compile(" (?:moi nhat|gan nhat|vay|khong)$");
    public static final Pattern GAN_DAY_MOI_GHI = Pattern.compile("^(?:gan day|moi day|moi ghi|moi nhat|gan nhat)(?: cua "+ME+")?$");
    public static final Pattern TOPIC_PATTERN = Pattern.compile(".*#[a-z][a-z0-9_-]*");
    public static final Pattern TIM_LOC_XEM_LIET_2 = Pattern.compile("^(?:(?:tim|loc|xem|liet ke) (?:lai )?)?(?:gan nhan |co the |the )?(?=#)");
    public static final Pattern MOI_NHAT_GAN_CUOI = Pattern.compile(" (?:moi nhat|gan nhat|cuoi cung|(?:minh |toi )?da luu|da ghi|vay|khong|nhe)$");
    public static final Pattern VE_LIEN_QUAN_DEN = 
            Pattern.compile("^(?:ve|lien quan (?:den|toi)|co tu khoa|chua cum tu|chua tu khoa|chua tu|co chu|co tu|co nhac den|tu khoa|co noi ve|voi tu khoa) ");
    public static final Pattern LA_GI_CO = Pattern.compile("^(?:la gi|co gi)$");
    public static final Pattern MOI_NHAT_GAN_CUOI_2 = Pattern.compile("^(?:moi nhat|gan nhat|cuoi cung|(?:vua|moi|da) (?:luu|ghi))\\b");
    public static final Pattern TOI_MINH_TUI_EM = 
            Pattern.compile("^(?:(?:toi|minh|tui|em) )?(?:(?:da|vua|moi) )?(?:luu|ghi chu|ghi|note) (?:nhung )?gi\\b");
    public static final Pattern GHI_CHU_NOTE = Pattern.compile("^(?:ghi chu|note)\\b");

    // newest
    public static final Pattern MOI_NHAT_GAN_CUOI_3 = Pattern.compile(".*\\b(?:moi nhat|gan nhat|cuoi cung|vua luu|vua ghi|moi luu|moi ghi)\\b.*");

    // protectNames
    public static final Pattern NHU = Pattern.compile("(?U)\\bNhư\\b");
    public static final Pattern NHI = Pattern.compile("(?U)\\bNhi\\b");
    public static final Pattern HONG = Pattern.compile("(?iuU)\\bHồng\\b");
    public static final Pattern MINH = Pattern.compile("(?U)\\bMinh\\b");

    // contact
    public static final Pattern SO_LIEN_HE_LAC = Pattern.compile("so lien (he|lac)");

    // continueFrom
    public static final Pattern BAO_NHIEU_HOM_QUA = 
            Pattern.compile("(?:bao nhieu|hom qua|hom nay|lai|tuan .*|thang .*|no .*|ai|gi|may|bao gio|lich .*)");

    private NoteLanguagePatterns() {
    }
}
