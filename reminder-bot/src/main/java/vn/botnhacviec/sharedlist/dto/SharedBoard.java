package vn.botnhacviec.sharedlist.dto;

import vn.botnhacviec.sharedlist.domain.SharedItem;
import vn.botnhacviec.sharedlist.domain.SharedList;

import java.util.List;
import java.util.Objects;

/** Danh sách kèm mọi món, tính cả món đã bỏ. */
public record SharedBoard(SharedList list, List<SharedItem> all) {

    public List<SharedItem> items() {
        return all.stream().filter(i -> i.getRemovedBy() == null).toList();
    }

    public List<SharedItem> open() {
        return all.stream().filter(SharedItem::open).toList();
    }

    public List<SharedItem> removed() {
        return all.stream().filter(i -> i.getRemovedBy() != null).toList();
    }

    public long cost() {
        return items().stream().map(SharedItem::getCost).filter(Objects::nonNull).mapToLong(Long::longValue).sum();
    }
}
