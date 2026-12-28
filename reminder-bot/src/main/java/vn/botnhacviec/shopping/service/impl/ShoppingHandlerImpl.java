package vn.botnhacviec.shopping.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.utils.ItemWords;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.shopping.constants.ShoppingCodes;
import vn.botnhacviec.shopping.constants.ShoppingMessages;
import vn.botnhacviec.shopping.constants.ShoppingWords;
import vn.botnhacviec.shopping.dto.ShoppingItem;
import vn.botnhacviec.shopping.dto.ShoppingList;
import vn.botnhacviec.shopping.service.ShoppingListService;
import vn.botnhacviec.shopping.utils.ShoppingView;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.shopping.constants.ShoppingPatterns.*;

/** Danh sách đi chợ trong chat riêng. */
@Service
public class ShoppingHandlerImpl implements FeatureHandler {

    private static final String CONFIRM_CLEAR = "CONFIRM_CLEAR";
    private static final String ASK_TOTAL = "ASK_TOTAL";
    private static final String LAST_ITEM = "LAST_ITEM";
    private static final int MAX_ITEM_LENGTH = 60;

    private final ShoppingListService lists;
    private final FeatureContextService contexts;

    public ShoppingHandlerImpl(ShoppingListService lists, FeatureContextService contexts) {
        this.lists = lists;
        this.contexts = contexts;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.SHOPPING;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        if (NOT_SHOPPING.matcher(said).matches()) return Optional.empty();
        if (SHOW_LIST.matcher(said).matches()) return Optional.of(show(message, lists.current(message.userId(), null).orElse(null)));
        if (MoneyWordsReader.first(message.text()).isPresent()) return Optional.empty();
        var ranOut = RAN_OUT.matcher(said);
        if (ranOut.matches()) {
            var items = new ArrayList<>(ItemWords.split(message.original(ranOut, 1)));
            if (ranOut.group(2) != null) items.addAll(ItemWords.split(message.original(ranOut, 2)));
            return Optional.of(add(message, items));
        }
        for (var pattern : List.of(NEED_TO_BUY, WRITE_TO_LIST, ADD_TO_LIST, LIST_IS)) {
            var match = pattern.matcher(said);
            if (match.matches()) return items(message.original(match, 1)).map(found -> add(message, found));
        }
        return Optional.empty();
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        var current = lists.current(message.userId(), null);
        if (current.isEmpty()) return Optional.empty();
        var list = current.get();
        if (context.at(CONFIRM_CLEAR)) {
            contexts.open(message.accountId(), kind());
            if (ItemWordPatterns.YES.matcher(message.folded()).matches()) return Optional.of(clear(message, list));
            if (ItemWordPatterns.NO.matcher(message.folded()).matches())
                return Optional.of(FeatureResult.of(ShoppingCodes.NONE).say(ShoppingView.message(list, ShoppingMessages.KEPT_LIST)));
        }
        if (context.at(ASK_TOTAL)) {
            var total = MoneyWordsReader.only(message.text());
            if (total.isPresent()) return Optional.of(recordTotal(message, list, total.getAsLong()));
            if (NO_RECORD.matcher(message.folded()).matches()) return Optional.of(finish(message, list));
        }
        if (NOT_SHOPPING.matcher(message.folded()).matches()) return Optional.empty();
        if (MoneyWordsReader.first(message.text()).isPresent()) return priced(message, list);
        return aboutList(message, list).or(() -> bought(message, list, context))
                .or(() -> changed(message, list, context)).or(() -> more(message, list));
    }

    @Override
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        long id = Long.parseLong(data.substring(1));
        if (data.startsWith(ShoppingView.ALL))
            return lists.current(message.userId(), null).filter(l -> l.id() == id).map(l -> checkAll(message, l));
        return lists.owning(message.userId(), id).flatMap(list -> list.items().stream().filter(i -> i.id() == id).findFirst()
                .map(item -> check(message, list, List.of(item))));
    }

    // ------------------------------------------------------------------ cả danh sách

    private Optional<FeatureResult> aboutList(FeatureMessage message, ShoppingList list) {
        String said = message.folded();
        if (WHAT_LEFT.matcher(said).matches()) return Optional.of(show(message, list));
        if (CLEAR.matcher(said).matches()) return Optional.of(askClear(message, list));
        if (CLEAR_DONE.matcher(said).matches()) {
            var done = list.items().stream().filter(i -> !i.open()).map(ShoppingItem::id).toList();
            return Optional.of(FeatureResult.of(ShoppingCodes.SHOPPING_CLEAR).with(ResultFields.STATUS, "done")
                    .say(ShoppingView.message(lists.remove(list, done), null)));
        }
        if (SAVE_TEMPLATE.matcher(said).matches()) {
            lists.saveTemplate(list);
            return Optional.of(FeatureResult.of(ShoppingCodes.SHOPPING_TEMPLATE_SAVE).say(ShoppingMessages.TEMPLATE_SAVED));
        }
        if (USE_TEMPLATE.matcher(said).matches()) return Optional.of(lists.reuse(message.userId(), null)
                .map(l -> FeatureResult.of(ShoppingCodes.SHOPPING_TEMPLATE_USE).say(ShoppingView.message(l, null)))
                .orElseGet(() -> FeatureResult.of(ShoppingCodes.SHOPPING_TEMPLATE_USE).say(ShoppingMessages.NOTHING_TO_REUSE)));
        if (YESTERDAY.matcher(said).matches()) return Optional.of(history(list));
        var sendTo = SEND_TO.matcher(said);
        if (sendTo.matches()) {
            String person = message.original(sendTo, 1);
            return Optional.of(FeatureResult.of(ShoppingCodes.SHOPPING_SHARE).with(ResultFields.PERSON, person)
                    .say(ShoppingMessages.FORWARD_THIS.formatted(person, ShoppingView.text(list, null))));
        }
        var place = BUY_AT.matcher(said);
        if (place.matches()) return Optional.of(FeatureResult.of(ShoppingCodes.SHOPPING_SET).with(ResultFields.PLACE, message.original(place, 1))
                .say(ShoppingMessages.PLACE_SET.formatted(message.original(place, 1))));
        var named = NEW_LIST.matcher(said);
        if (!named.matches()) return Optional.empty();
        return Optional.of(create(message, message.original(named, 1)));
    }

    private FeatureResult show(FeatureMessage message, ShoppingList list) {
        contexts.open(message.accountId(), kind());
        var result = FeatureResult.of(ShoppingCodes.SHOPPING_LIST).with(ResultFields.STATUS, "open");
        return list == null ? result.say(ShoppingMessages.EMPTY) : result.say(ShoppingView.message(list, null));
    }

    private FeatureResult history(ShoppingList list) {
        var done = list.items().stream().filter(i -> !i.open()).map(ShoppingItem::title).collect(Collectors.joining(", "));
        return FeatureResult.of(ShoppingCodes.SHOPPING_HISTORY).with(ResultFields.DATE, "yesterday")
                .say(done.isEmpty() ? ShoppingMessages.NO_HISTORY : ShoppingMessages.HISTORY.formatted(done));
    }

    private FeatureResult askClear(FeatureMessage message, ShoppingList list) {
        contexts.open(message.accountId(), kind(), CONFIRM_CLEAR, "");
        return FeatureResult.ask(ShoppingMessages.CONFIRM_CLEAR.formatted(list.items().size(), list.title()))
                .with(ResultFields.ACTION, ShoppingCodes.SHOPPING_CLEAR);
    }

    private FeatureResult create(FeatureMessage message, String title) {
        lists.create(message.userId(), null, title);
        contexts.open(message.accountId(), kind());
        return FeatureResult.of(ShoppingCodes.SHOPPING_LIST_CREATE).with(ResultFields.NAME, title).say(ShoppingMessages.CREATED.formatted(title));
    }

    private FeatureResult clear(FeatureMessage message, ShoppingList list) {
        lists.close(list);
        contexts.close(message.accountId());
        return FeatureResult.of(ShoppingCodes.SHOPPING_CLEAR).say(ShoppingMessages.CLEARED);
    }

    // ------------------------------------------------------------------ gạch món

    private Optional<FeatureResult> bought(FeatureMessage message, ShoppingList list, FeatureContext context) {
        String said = message.folded();
        if (ALL_BOUGHT.matcher(said).matches()) return Optional.of(checkAll(message, list));
        if (NOT_YET.matcher(said).matches() && context.at(LAST_ITEM)) return byId(list, context.value()).map(item -> {
            var updated = lists.check(list, List.of(item.id()), null);
            return FeatureResult.of(ShoppingCodes.SHOPPING_UNCHECK).with(ResultFields.ITEM, item.title())
                    .say(ShoppingView.message(updated, ShoppingMessages.UNCHECKED.formatted(item.title())));
        });
        var pointed = POINTED_DONE.matcher(said);
        if (pointed.matches()) {
            int count = pointed.group(1) == null ? 1 : pointed.group(1).startsWith(ShoppingWords.HAI) ? 2 : 3;
            int at = ItemWords.ordinal(said, list.items().size());
            if (at >= 0) return Optional.of(check(message, list, list.items().subList(at, Math.min(at + count, list.items().size()))));
        }
        var match = BOUGHT.matcher(said);
        if (!match.matches()) return Optional.empty();
        var items = named(list, message.original(match, 1));
        return items.isEmpty() ? Optional.empty() : Optional.of(check(message, list, items));
    }

    private FeatureResult check(FeatureMessage message, ShoppingList list, List<ShoppingItem> items) {
        var updated = lists.check(list, items.stream().map(ShoppingItem::id).toList(), message.userId());
        String names = names(items);
        var result = FeatureResult.of(ShoppingCodes.SHOPPING_CHECK).with(ResultFields.ITEM, names);
        if (updated.openItems().isEmpty()) {
            contexts.open(message.accountId(), kind(), ASK_TOTAL, "");
            return result.say(ShoppingView.message(updated, ShoppingMessages.ASK_TOTAL));
        }
        contexts.open(message.accountId(), kind(), LAST_ITEM, String.valueOf(items.getLast().id()));
        return result.say(ShoppingView.message(updated, ShoppingMessages.CHECKED.formatted(names)));
    }

    private FeatureResult checkAll(FeatureMessage message, ShoppingList list) {
        return check(message, list, list.items()).with(ResultFields.ITEM, "all");
    }

    /** “cà chua 30k” khi cà chua đang nằm trong danh sách: gạch món và ghi một khoản chi. */
    private Optional<FeatureResult> priced(FeatureMessage message, ShoppingList list) {
        var match = ITEM_PRICE.matcher(message.text());
        if (!match.matches()) return Optional.empty();
        return ItemWords.find(list.openItems(), ShoppingItem::title, match.group(1)).map(item -> {
            lists.check(list, List.of(item.id()), message.userId());
            return FeatureResult.command(ShoppingMessages.RECORD_ITEM_COMMAND.formatted(item.title(), match.group(2)));
        });
    }

    private FeatureResult recordTotal(FeatureMessage message, ShoppingList list, long total) {
        lists.close(list);
        contexts.close(message.accountId());
        return FeatureResult.command(ShoppingMessages.RECORD_COMMAND.formatted(total));
    }

    private FeatureResult finish(FeatureMessage message, ShoppingList list) {
        lists.close(list);
        contexts.close(message.accountId());
        return FeatureResult.of(ShoppingCodes.NONE).say(ShoppingMessages.NOT_RECORDED);
    }

    // ------------------------------------------------------------------ sửa món

    private Optional<FeatureResult> changed(FeatureMessage message, ShoppingList list, FeatureContext context) {
        String said = message.folded();
        var wrong = WRONG_ITEM.matcher(said);
        if (wrong.matches() && context.at(LAST_ITEM)) return byId(list, context.value())
                .map(item -> replace(message, list, item, message.original(wrong, 1)));
        var replace = REPLACE.matcher(said);
        if (replace.matches()) {
            int first = replace.group(1) != null ? 1 : 3;
            var item = ItemWords.find(list.items(), ShoppingItem::title, message.original(replace, first));
            if (item.isPresent()) return Optional.of(replace(message, list, item.get(), message.original(replace, first + 1)));
        }
        return quantity(message, list, context).or(() -> removed(message, list)).or(() -> noted(message, list));
    }

    private FeatureResult replace(FeatureMessage message, ShoppingList list, ShoppingItem item, String title) {
        contexts.open(message.accountId(), kind(), LAST_ITEM, String.valueOf(item.id()));
        return FeatureResult.of(ShoppingCodes.SHOPPING_REPLACE).with(ResultFields.ITEM, item.title()).with(ResultFields.BY, title)
                .say(ShoppingView.message(lists.replace(list, item.id(), title), ShoppingMessages.REPLACED.formatted(item.title(), title)));
    }

    private Optional<FeatureResult> quantity(FeatureMessage message, ShoppingList list, FeatureContext context) {
        var last = LAST_QUANTITY.matcher(message.folded());
        if (last.matches() && context.at(LAST_ITEM)) return byId(list, context.value()).map(i -> setQuantity(message, list, i, message.original(last, 1)));
        var match = ITEM_WITH_QUANTITY.matcher(message.folded());
        if (!match.matches()) return Optional.empty();
        String mention = message.original(match, 1);
        String amount = message.original(match, 2);
        int at = ItemWords.ordinal(match.group(1), list.items().size());
        var known = at >= 0 ? Optional.of(list.items().get(at)) : ItemWords.find(list.items(), ShoppingItem::title, mention);
        if (known.isPresent()) return Optional.of(setQuantity(message, list, known.get(), amount));
        var added = lists.add(message.userId(), null, List.of(mention));
        var item = added.items().getLast();
        return Optional.of(setQuantity(message, added, item, amount).as(ShoppingCodes.SHOPPING_ADD)
                .say(ShoppingView.message(lists.current(message.userId(), null).orElse(added), null)));
    }

    private FeatureResult setQuantity(FeatureMessage message, ShoppingList list, ShoppingItem item, String amount) {
        contexts.open(message.accountId(), kind(), LAST_ITEM, String.valueOf(item.id()));
        return FeatureResult.of(ShoppingCodes.SHOPPING_SET).with(ResultFields.ITEM, item.title()).with(ResultFields.QUANTITY, amount)
                .say(ShoppingView.message(lists.setQuantity(list, item.id(), amount), ShoppingMessages.QUANTITY_SET.formatted(item.title(), amount)));
    }

    private Optional<FeatureResult> removed(FeatureMessage message, ShoppingList list) {
        List<ShoppingItem> items = List.of();
        if (REMOVE_POINTED.matcher(message.folded()).matches()) {
            int at = ItemWords.ordinal(message.folded(), list.items().size());
            if (at >= 0) items = List.of(list.items().get(at));
        } else {
            Matcher match = REMOVE.matcher(message.folded());
            if (match.matches()) items = named(list, message.original(match, 1));
        }
        return items.isEmpty() ? Optional.empty() : Optional.of(remove(message, list, items));
    }

    private FeatureResult remove(FeatureMessage message, ShoppingList list, List<ShoppingItem> items) {
        contexts.open(message.accountId(), kind());
        String names = names(items);
        return FeatureResult.of(ShoppingCodes.SHOPPING_REMOVE).with(ResultFields.ITEM, names).say(ShoppingView.message(
                lists.remove(list, items.stream().map(ShoppingItem::id).toList()), ShoppingMessages.REMOVED.formatted(names)));
    }

    private Optional<FeatureResult> noted(FeatureMessage message, ShoppingList list) {
        var expensive = TOO_EXPENSIVE.matcher(message.folded());
        if (expensive.matches()) return ItemWords.find(list.items(), ShoppingItem::title, message.original(expensive, 1))
                .map(i -> FeatureResult.of(ShoppingCodes.SHOPPING_KEEP).with(ResultFields.ITEM, i.title())
                        .say(ShoppingView.message(list, ShoppingMessages.KEPT.formatted(i.title()))));
        var gone = OUT_OF_STOCK.matcher(message.folded());
        if (gone.matches()) return ItemWords.find(list.items(), ShoppingItem::title, message.original(gone, 1))
                .map(i -> note(list, i, ShoppingMessages.OUT_OF_STOCK, ShoppingCodes.SHOPPING_NOTE));
        var match = NOTE.matcher(message.folded());
        return match.matches() ? ItemWords.find(list.items(), ShoppingItem::title, message.original(match, 1))
                .map(i -> note(list, i, message.original(match, 2), ShoppingCodes.SHOPPING_SET)) : Optional.empty();
    }

    private FeatureResult note(ShoppingList list, ShoppingItem item, String note, String action) {
        return FeatureResult.of(action).with(ResultFields.ITEM, item.title()).with(ResultFields.NOTE, note)
                .say(ShoppingView.message(lists.setNote(list, item.id(), note), ShoppingMessages.NOTED.formatted(item.title(), note)));
    }

    // ------------------------------------------------------------------ thêm món

    private Optional<FeatureResult> more(FeatureMessage message, ShoppingList list) {
        for (var pattern : List.of(MORE_ITEMS, BARE_ITEMS)) {
            var match = pattern.matcher(message.text());
            if (match.matches()) return items(match.group(1)).map(found -> add(message, found));
        }
        return generic(message, list);
    }

    /** Câu nói chung về “danh sách” khi đang mở danh sách đi chợ. */
    private Optional<FeatureResult> generic(FeatureMessage message, ShoppingList list) {
        String said = message.folded();
        if (ANY_LIST_QUERY.matcher(said).matches()) return Optional.of(show(message, list));
        if (ANY_LIST_CLEAR.matcher(said).matches()) return Optional.of(askClear(message, list));
        if (ANY_LIST_NEW.matcher(said).matches()) return Optional.of(create(message, ShoppingMessages.DEFAULT_TITLE));
        var add = ANY_LIST_ADD.matcher(said);
        if (add.matches()) return items(message.original(add, 1)).map(found -> add(message, found));
        var remove = ANY_LIST_REMOVE.matcher(said);
        if (!remove.matches()) return Optional.empty();
        var items = named(list, message.original(remove, 1));
        return Optional.of(items.isEmpty() ? FeatureResult.ask(ShoppingMessages.NOT_IN_LIST.formatted(message.original(remove, 1),
                ShoppingView.text(list, null)))
                : remove(message, list, items));
    }

    private FeatureResult add(FeatureMessage message, List<String> titles) {
        var list = lists.add(message.userId(), null, titles);
        contexts.open(message.accountId(), kind(), LAST_ITEM, String.valueOf(list.items().getLast().id()));
        String names = String.join(",", titles);
        return FeatureResult.of(ShoppingCodes.SHOPPING_ADD).with(ResultFields.ITEM, names)
                .say(ShoppingView.message(list, null));
    }

    /** Rỗng nếu có phần quá dài, vì đó là một câu chứ không phải tên món. */
    private static Optional<List<String>> items(String text) {
        var found = ItemWords.split(text);
        return found.isEmpty() || found.stream().anyMatch(i -> i.length() > MAX_ITEM_LENGTH) ? Optional.empty() : Optional.of(found);
    }

    /** Mọi món được nhắc tới, hoặc rỗng nếu có món không nằm trong danh sách. */
    private static List<ShoppingItem> named(ShoppingList list, String mention) {
        var out = new ArrayList<ShoppingItem>();
        for (String part : ItemWords.split(mention)) {
            var item = ItemWords.find(list.items(), ShoppingItem::title, part);
            if (item.isEmpty()) return List.of();
            out.add(item.get());
        }
        return out;
    }

    private static Optional<ShoppingItem> byId(ShoppingList list, String id) {
        return list.items().stream().filter(i -> String.valueOf(i.id()).equals(id)).findFirst();
    }

    private static String names(List<ShoppingItem> items) {
        return items.stream().map(ShoppingItem::title).collect(Collectors.joining(","));
    }
}
