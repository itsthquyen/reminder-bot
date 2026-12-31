package vn.botnhacviec.usualentry.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Các nút ghim mà người dùng đã được báo.
 *
 * @param toldOn ngày báo gần nhất, null là chưa báo lần nào
 * @param hidden người dùng đã tắt các nút này
 */
public record ShownButtons(List<String> texts, LocalDate toldOn, boolean hidden) {

    public static final ShownButtons NONE = new ShownButtons(List.of(), null, false);
}
