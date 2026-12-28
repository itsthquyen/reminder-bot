package vn.botnhacviec.transferqr.dto;

import vn.botnhacviec.transferqr.constants.Bank;

import java.util.ArrayList;
import java.util.List;

/**
 * Mã đang làm dở hoặc vừa tạo.
 *
 * @param amount  0 là để người chuyển tự nhập
 * @param person  người sẽ chuyển, rỗng nếu không nói
 * @param debt    mã này để đòi khoản nợ của person
 * @param bank    khác null thì chỉ dùng ngân hàng này
 */
public record QrRequest(long amount, String note, String person, boolean debt, boolean polite, Bank bank) {

    private static final String SEPARATOR = "\u001f";

    public static QrRequest of(long amount, String note) {
        return new QrRequest(amount, note == null ? "" : note, "", false, false, null);
    }

    public QrRequest amount(long value) {
        return new QrRequest(value, note, person, debt, polite, bank);
    }

    public QrRequest note(String value) {
        return new QrRequest(amount, value, person, debt, polite, bank);
    }

    public QrRequest from(String name, boolean owes) {
        return new QrRequest(amount, note, name, owes, polite, bank);
    }

    public QrRequest politely() {
        return new QrRequest(amount, note, person, debt, true, bank);
    }

    public QrRequest bank(Bank value) {
        return new QrRequest(amount, note, person, debt, polite, value);
    }

    /** Một dòng để nhớ trong ngữ cảnh. */
    public String encode() {
        return String.join(SEPARATOR, List.of(Long.toString(amount), note, person, Boolean.toString(debt), Boolean.toString(polite),
                bank == null ? "" : bank.name()));
    }

    public static QrRequest decode(String text) {
        var p = new ArrayList<>(List.of(text.split(SEPARATOR, -1)));
        return new QrRequest(Long.parseLong(p.get(0)), p.get(1), p.get(2), Boolean.parseBoolean(p.get(3)), Boolean.parseBoolean(p.get(4)),
                p.get(5).isEmpty() ? null : Bank.valueOf(p.get(5)));
    }
}
