package vn.botnhacviec.bankstatement.constants;

import java.util.regex.Pattern;

/** Cột cần tìm trong sao kê, nhận theo tên tiêu đề đã bỏ dấu. */
public enum StatementColumn {
    DATE("ngay (?:giao dich|gd|hach toan|hieu luc|phat sinh|ghi so)|^ngay$|^ngay[ ,/]|(?:transaction|tnx|trans|posting|value|effective) ?date|^date"),
    OUT("ghi no|phat sinh no|(?:^|/ ?)no(?:$|[ /(])|rut ra|debit|tien ra|so tien no|chi ra|withdraw"),
    IN("ghi co|phat sinh co|(?:^|/ ?)co(?:$|[ /(])|gui vao|credit|tien vao|so tien co|deposit"),
    AMOUNT("^so tien(?: gd| giao dich)?(?: ?[(/].*)?$|^amount|gia tri giao dich|transaction amount"),
    CONTENT("noi dung|dien giai|mo ta|description|chi tiet|remark|details|narrative");

    private final Pattern title;

    StatementColumn(String title) {
        this.title = Pattern.compile(title);
    }

    public boolean titled(String folded) {
        return title.matcher(folded).find();
    }
}
