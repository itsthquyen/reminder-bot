package vn.botnhacviec.note.utils;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Search-only aliases, matched once with the longest whole phrase first. */
public final class NoteVocabulary {
    private NoteVocabulary() {}
    private static final String ALIASES="""
            chuyenbay|so hieu chuyen bay|ma chuyen bay|so chuyen bay|flight number|flight no|chuyen bay
            cuabay|cua len may bay|cong len may bay|cua khoi hanh|cua ra may bay|boarding gate|gate
            ghe|so ghe|ghe so|seat number|seat
            nhaga|nha ga|terminal
            hanhly|hanh ly ky gui|hanh ly ki gui|hanh ly|baggage
            nhanphong|gio nhan phong|check in|check-in|nhan phong
            traphong|gio tra phong|check out|check-out|tra phong
            lichtrinh|lich trinh|itinerary|ke hoach chuyen di
            khachsan|khach san|hotel
            chuyenxe|nha xe|hang xe khach
            diemdon|diem don|noi don|cho don
            duphong|du phong
            dieukhien|dieu khien tu xa|dieu khien|remote
            ocung|o cung roi|o cung di dong|o cung|hard drive
            tainghe|tai nghe|headphones|earbuds
            dangkyxe|giay dang ky xe|giay dang ki xe|ca vet xe|cavet xe|dang ky xe|dang ki xe
            baohiem|bao hiem|insurance
            hopdong|hop dong|contract
            hoadonmh|phieu mua hang|hoadon mua hang
            vanchuyen|don vi van chuyen|hang van chuyen|ben giao hang
            masp|ma san pham|ma mat hang|sku
            kichthuoc|kich thuoc|kich co|size|clothing size
            dongmay|ma may|dong may|model
            seri|so se ri|so seri|serial number|so serial|serial
            hansd|han su dung|han dung|hsd
            baogia|bao gia|bang gia|quotation
            hanchot|han chot|han cuoi|han nop|deadline|due date
            phongvan|phong van|interview
            nhansu|phong nhan su|bo phan nhan su|nhan su|hr
            hoso|ho so ung tuyen|ho so xin viec|cv|resume
            vitriungtuyen|vi tri ung tuyen|vi tri tuyen dung
            thumuc|thu muc|folder
            teptin|tap tin|tep tin|file
            trinhchieu|bai thuyet trinh|slide thuyet trinh|slide|slides
            phanhoi|y kien phan hoi|phan hoi|feedback|gop y
            khachhang|khach hang|client
            duan|du an|project
            nhom|nhom|team
            vanphong|van phong|office
            lamviec|gio lam viec|gio hanh chinh
            phong hop|meeting room
            hocphi|hoc phi|tien hoc
            thoikhoabieu|thoi khoa bieu|tkb|lich hoc
            lichthi|lich thi|ngay thi
            baitap|bai tap ve nha|btvn|bai tap|homework
            tailieu|tai lieu|tai lieu hoc tap|tai lieu hoc|giao trinh
            tuvung|tu vung|vocabulary|vocab
            baihoc|bai hoc|lesson
            tomtat|tom tat|summary
            tacgia|tac gia|nguoi viet sach
            sach|quyen sach|cuon sach|sach
            sotrang|so trang|trang so
            congthuc|cong thuc|recipe
            nguyenlieu|nguyen lieu|thanh phan
            thucdon|thuc don|menu
            dicho|di cho|do di cho
            sieuthi|sieu thi|supermarket
            cuahang|cua hang|shop
            nhahang|nha hang|restaurant
            quancafe|quan ca phe|quan cafe|quan cf|tiem ca phe
            monkhoai|mon khoai khau|mon yeu thich|mon an yeu thich
            mausac|mau sac|mau yeu thich|mau ua thich
            quatang|qua tang|mon qua
            kieutoc|kieu toc|mau toc
            dichvu|dich vu|service
            nhatre|nha tre|truong mam non
            bimsua|bim sua|ta sua
            dungcu|dung cu|do nghe
            baotri|bao tri|bao duong
            matbang|mat bang|so do nha
            sukien|su kien|event
            vevao|ve vao cong|ve vao cua|ve tham du
            piano|dan piano|piano
            nhacphim|nhac phim|ost
            danhsachphat|danhsach phat|playlist
            tacpham|tac pham|san pham sang tao
            """;
    private static final Map<String,String> TERMS=new HashMap<>();
    private static final Pattern PHRASE;
    static {
        ALIASES.lines().forEach(line->{
            var parts=line.split("\\|");
            for(int i=1;i<parts.length;i++) {
                if(TERMS.putIfAbsent(parts[i],parts[0])!=null)
                    throw new IllegalArgumentException("Trùng cụm từ ghi chú "+parts[i]);
            }
        });
        PHRASE=Pattern.compile("\\b(?:"+TERMS.keySet().stream()
                .sorted(Comparator.comparingInt(String::length).reversed())
                .map(Pattern::quote).collect(Collectors.joining("|"))+")\\b");
    }
    public static String normalize(String text) {
        return PHRASE.matcher(text).replaceAll(m->TERMS.get(m.group()));
    }
}
