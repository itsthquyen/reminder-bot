package vn.botnhacviec.transferqr.constants;

import vn.botnhacviec.language.utils.ChatLanguage;

import java.util.Arrays;
import java.util.Optional;
import java.util.regex.Pattern;

/** Ngân hàng nhận được chuyển khoản bằng VietQR và mã BIN của NAPAS. */
public enum Bank {
    VIETCOMBANK("970436", "Vietcombank", "vietcombank|vcb"),
    TECHCOMBANK("970407", "Techcombank", "techcombank|tcb"),
    MB("970422", "MB", "mb ?bank|mb|quan doi"),
    BIDV("970418", "BIDV", "bidv"),
    ACB("970416", "ACB", "acb"),
    VIETINBANK("970415", "VietinBank", "vietinbank|vietin|ctg"),
    TPBANK("970423", "TPBank", "tpbank|tp bank|tien phong"),
    AGRIBANK("970405", "Agribank", "agribank|agri"),
    VPBANK("970432", "VPBank", "vpbank|vp bank"),
    SACOMBANK("970403", "Sacombank", "sacombank|stb"),
    VIB("970441", "VIB", "vib"),
    SHB("970443", "SHB", "shb"),
    HDBANK("970437", "HDBank", "hdbank|hd bank"),
    OCB("970448", "OCB", "ocb|phuong dong"),
    MSB("970426", "MSB", "msb|maritime"),
    SEABANK("970440", "SeABank", "seabank"),
    EXIMBANK("970431", "Eximbank", "eximbank"),
    LPBANK("970449", "LPBank", "lpbank|lien viet"),
    NAMABANK("970428", "Nam A Bank", "nam a bank|namabank"),
    PVCOMBANK("970412", "PVcomBank", "pvcombank"),
    BACABANK("970409", "Bac A Bank", "bac a bank|bacabank"),
    BVBANK("970454", "BVBank", "bvbank|ban viet|viet capital"),
    SCB("970429", "SCB", "scb"),
    ABBANK("970425", "ABBANK", "abbank|an binh"),
    NCB("970419", "NCB", "ncb");

    private final String bin;
    private final String label;
    private final Pattern names;

    Bank(String bin, String label, String names) {
        this.bin = bin;
        this.label = label;
        this.names = Pattern.compile("(?<![a-z])(?:" + names + ")(?![a-z])");
    }

    public String bin() {
        return bin;
    }

    public String label() {
        return label;
    }

    /** Ngân hàng được nhắc tới trong câu. */
    public static Optional<Bank> in(String text) {
        String folded = ChatLanguage.fold(text);
        return Arrays.stream(values()).filter(b -> b.names.matcher(folded).find()).findFirst();
    }

    public static Optional<Bank> ofBin(String bin) {
        return Arrays.stream(values()).filter(b -> b.bin.equals(bin)).findFirst();
    }
}
