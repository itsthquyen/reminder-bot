package vn.botnhacviec.keeping.constants;

import java.util.List;

/** Các tên gọi khác nhau của cùng một món, viết không dấu. Mỗi dòng là một nhóm. */
public final class KeepingSynonyms {

    public static final List<List<String>> GROUPS = List.of(
            List.of("ho chieu", "passport"),
            List.of("chia khoa xe", "chia xe", "khoa xe", "chia khoa o to"),
            List.of("chia khoa nha", "chia nha", "khoa nha"),
            List.of("bao hiem y te", "bhyt", "the bhyt", "the bao hiem y te", "the bao hiem"),
            List.of("giay khai sinh", "khai sinh", "giay to cua con"),
            List.of("so do", "so hong", "giay to nha", "giay to dat"),
            List.of("may khoan", "khoan tuong", "khoan be tong"),
            List.of("day sac dien thoai", "cuc sac", "bo sac", "sac dien thoai", "day sac", "cu sac"),
            List.of("sac laptop", "sac may tinh", "adapter laptop"),
            List.of("can cuoc", "cccd", "cmnd", "chung minh thu", "chung minh nhan dan"),
            List.of("bang lai", "giay phep lai xe", "gplx", "bang lai xe"),
            List.of("dang ky xe", "ca vet", "cavet", "giay to xe"),
            List.of("bang dai hoc", "bang tot nghiep", "bang cap"),
            List.of("may anh", "may chup hinh", "may chup anh"),
            List.of("dieu khien", "remote", "dieu khien tivi"),
            List.of("tai nghe", "headphone", "airpod"),
            List.of("kinh mat", "kinh ram", "kinh"),
            List.of("o", "cai o", "du"),
            List.of("tuoc no vit", "tua vit"));

    private KeepingSynonyms() {
    }
}
