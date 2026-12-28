package vn.botnhacviec.sharedlist.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.feature.utils.ItemWords;
import vn.botnhacviec.feature.utils.PersonNames;
import vn.botnhacviec.sharedlist.constants.SharedListCodes;
import vn.botnhacviec.sharedlist.constants.SharedListConstants;
import vn.botnhacviec.sharedlist.constants.SharedListMessages;
import vn.botnhacviec.sharedlist.domain.SharedItem;
import vn.botnhacviec.sharedlist.dto.ListTalk;
import vn.botnhacviec.sharedlist.service.SharedListOverview;
import vn.botnhacviec.sharedlist.service.SharedListService;
import vn.botnhacviec.sharedlist.utils.SharedListView;

import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static vn.botnhacviec.language.utils.SpendingText.money;
import static vn.botnhacviec.sharedlist.constants.SharedListPatterns.*;

@Service
public class SharedListOverviewImpl implements SharedListOverview {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM");
    private static final int ROUND_TO = 1000;

    private final SharedListService lists;
    private final WhenReader when;

    public SharedListOverviewImpl(SharedListService lists, WhenReader when) {
        this.lists = lists;
        this.when = when;
    }

    @Override
    public Optional<FeatureResult> answer(ListTalk talk) {
        if (talk.context().at(SharedListConstants.CLOSE_STEP)) {
            boolean yes = ItemWordPatterns.YES.matcher(talk.said().folded()).matches();
            if (yes || ItemWordPatterns.NO.matcher(talk.said().folded()).matches()) {
                talk.remember().accept(SharedListConstants.TALK_STEP, "");
                return Optional.of(yes ? close(talk) : FeatureResult.of(SharedListCodes.NONE).say(SharedListMessages.KEPT));
            }
        }
        return ask(talk).or(() -> whole(talk)).or(() -> removed(talk)).or(() -> loose(talk));
    }

    // ------------------------------------------------------------------ hỏi

    private Optional<FeatureResult> ask(ListTalk talk) {
        String said = talk.said().folded();
        if (LEFT.matcher(said).matches()) return Optional.of(FeatureResult.of("SHARED_LIST").with(ResultFields.STATUS, "open")
                .say(talk.board().open().isEmpty() ? SharedListMessages.LEFT_NONE : SharedListView.text(talk.board())));
        Matcher buys = WHO_BUYS.matcher(said);
        if (buys.matches()) return Optional.of(status(talk, talk.said().original(buys, buys.group(1) != null ? 1 : 2), null));
        Matcher has = WHO_HAS.matcher(said);
        if (has.matches() && ItemWords.find(talk.board().items(), SharedItem::getTitle, talk.said().original(has, 1))
                .isPresent()) return Optional.of(status(talk, talk.said().original(has, 1), "assignee"));
        if (REMIND.matcher(said).matches()) return Optional.of(FeatureResult.of("SHARED_REMIND").say(remind(talk)));
        Matcher person = PERSON_BOUGHT.matcher(said);
        if (!person.matches() || !PersonNames.person(talk.said().original(person, 1))) return Optional.empty();
        String name = talk.said().original(person, 1);
        String key = SharedListDialogueImpl.key(name);
        var bought = talk.board().items().stream().filter(i -> i.getCheckedBy() != null && SharedListDialogueImpl.key(i.getCheckedBy()).equals(key)).toList();
        var holding = talk.board().open().stream().filter(i -> i.getAssignee() != null && SharedListDialogueImpl.key(i.getAssignee()).equals(key)).toList();
        return Optional.of(FeatureResult.of("SHARED_QUERY").with(ResultFields.PERSON, name)
                .say(SharedListMessages.PERSON.formatted(name, orNothing(bought), orNothing(holding))));
    }

    /** “Cho tôi biết có gì trong danh sách”: hỏi vòng vo thì đưa cả danh sách. */
    private static Optional<FeatureResult> loose(ListTalk talk) {
        String said = talk.said().folded();
        boolean asking = QUERY_LONG.matcher(said).matches() && !ADD_LONG.matcher(said).matches() && !CREATE_LONG.matcher(said).matches()
                && !TO_PRIVATE.matcher(said).matches() && !TO_SHARED.matcher(said).matches();
        return asking ? Optional.of(FeatureResult.of("SHARED_LIST").say(SharedListView.text(talk.board()))) : Optional.empty();
    }

    private static String orNothing(List<SharedItem> items) {
        return items.isEmpty() ? SharedListMessages.NOTHING : SharedListView.titles(items);
    }

    private static FeatureResult status(ListTalk talk, String title, String field) {
        var result = FeatureResult.of("SHARED_QUERY").with(ResultFields.ITEM, title).with(ResultFields.FIELD, field);
        var item = ItemWords.find(talk.board().items(), SharedItem::getTitle, title);
        if (item.isEmpty()) return result.say(SharedListMessages.QUERY_UNKNOWN.formatted(title));
        var i = item.get();
        if (!i.open()) return result.say(SharedListMessages.QUERY_DONE.formatted(i.getTitle(), i.getCheckedBy()));
        return result.say(SharedListMessages.QUERY_OPEN.formatted(i.getTitle(), i.getAssignee() == null ? SharedListMessages.QUERY_NOBODY
                : SharedListMessages.QUERY_ASSIGNEE.formatted(i.getAssignee())));
    }

    private static String remind(ListTalk talk) {
        if (talk.board().open().isEmpty()) return SharedListMessages.LEFT_NONE;
        var byPerson = talk.board().open().stream().collect(Collectors.groupingBy(i -> i.getAssignee() == null
                ? SharedListMessages.REMIND_NOBODY : i.getAssignee(), LinkedHashMap::new, Collectors.toList()));
        return SharedListMessages.REMIND.formatted(byPerson.entrySet().stream()
                .map(e -> SharedListMessages.SPLIT_LINE.formatted(e.getKey(), SharedListView.titles(e.getValue())))
                .collect(Collectors.joining()));
    }

    // ------------------------------------------------------------------ cả danh sách

    private Optional<FeatureResult> whole(ListTalk talk) {
        String said = talk.said().folded();
        Matcher due = DUE.matcher(said);
        if (due.matches()) return when.date(talk.said().original(due, 1), talk.said().now()).map(d -> {
            lists.changeList(talk.board().list(), l -> l.setDueOn(d));
            return FeatureResult.of("SHARED_SET").with(ResultFields.DUE, d).say(SharedListMessages.DUE_SET.formatted(DAY.format(d)));
        });
        Matcher split = SPLIT.matcher(said);
        if (split.matches()) return Optional.of(FeatureResult.of("SHARED_SPLIT").with(ResultFields.PEOPLE, split.group(1))
                .say(split(talk, Integer.parseInt(split.group(1)))));
        if (CLOSE.matcher(said).matches()) return Optional.of(close(talk));
        if (DELETE_LIST.matcher(said).matches() && !DROP_FROM.matcher(said).matches()) {
            talk.remember().accept(SharedListConstants.CLOSE_STEP, "");
            return Optional.of(FeatureResult.ask(SharedListMessages.ASK_CLOSE.formatted(talk.board().list().getName(), talk.board().open().size())));
        }
        Matcher total = TOTAL.matcher(said);
        if (total.matches()) return Optional.of(FeatureResult.of(SharedListCodes.EXPENSE_SPLIT)
                .say(total(talk, total.group(1) == null ? talk.people().size() : Integer.parseInt(total.group(1)))));
        Matcher replace = REPLACE.matcher(said);
        if (!replace.matches()) return Optional.empty();
        String old = talk.said().original(replace, 1);
        String other = talk.said().original(replace, 2);
        return Optional.of(FeatureResult.of("SHARED_REPLACE_ASK").with(ResultFields.ITEM, old).with(ResultFields.BY, other)
                .say(SharedListMessages.REPLACE.formatted(old, other, other, old)));
    }

    private FeatureResult close(ListTalk talk) {
        lists.changeList(talk.board().list(), l -> l.setClosed(true));
        long bought = talk.board().items().stream().filter(i -> !i.open()).count();
        return FeatureResult.of("SHARED_CLOSE").say(SharedListMessages.CLOSED.formatted(bought, talk.board().cost() == 0 ? ""
                : SharedListMessages.CLOSED_COST.formatted(money(talk.board().cost()))));
    }

    /** Biết đủ tên thì giao luôn, không thì chỉ gợi ý cách chia. */
    private String split(ListTalk talk, int people) {
        var open = talk.board().open();
        if (open.isEmpty() || people < 1) return SharedListMessages.SPLIT_NONE;
        boolean named = talk.people().size() == people;
        var names = IntStream.range(0, people).mapToObj(n -> named ? talk.people().get(n) : SharedListMessages.SPLIT_PERSON.formatted(n + 1)).toList();
        if (named) for (int i = 0; i < open.size(); i++) {
            String name = names.get(i % people);
            lists.change(open.get(i), x -> x.setAssignee(name));
        }
        return SharedListMessages.SPLIT.formatted(people, IntStream.range(0, people)
                .mapToObj(n -> SharedListMessages.SPLIT_LINE.formatted(names.get(n),
                orNothing(IntStream.range(0, open.size()).filter(i -> i % people == n).mapToObj(open::get).toList())))
                .collect(Collectors.joining()));
    }

    private static String total(ListTalk talk, int people) {
        long cost = talk.board().cost();
        if (cost == 0) return SharedListMessages.TOTAL_NONE;
        int count = Math.max(1, people);
        long each = cost / count / ROUND_TO * ROUND_TO;
        long rest = cost - each * count;
        return SharedListMessages.TOTAL.formatted(money(cost), count, money(each), rest == 0 ? "" : SharedListMessages.TOTAL_REST.formatted(money(rest)));
    }

    // ------------------------------------------------------------------ món đã bỏ

    private Optional<FeatureResult> removed(ListTalk talk) {
        String said = talk.said().folded();
        var gone = talk.board().removed().stream().sorted(Comparator.comparingLong(SharedItem::getChangedAt).reversed()).toList();
        if (RESTORE.matcher(said).matches()) {
            var result = FeatureResult.of("SHARED_RESTORE");
            if (gone.isEmpty()) return Optional.of(result.say(SharedListMessages.NOTHING_REMOVED));
            lists.change(gone.getFirst(), i -> i.setRemovedBy(null));
            return Optional.of(result.with(ResultFields.ITEM, gone.getFirst().getTitle())
                    .say(SharedListMessages.RESTORED.formatted(gone.getFirst().getTitle())));
        }
        if (!HISTORY.matcher(said).matches()) return Optional.empty();
        String lines = gone.stream().limit(SharedListConstants.HISTORY_SHOWN)
                .map(i -> SharedListMessages.HISTORY_LINE.formatted(i.getTitle(), i.getRemovedBy())).collect(Collectors.joining());
        return Optional.of(FeatureResult.of("SHARED_HISTORY")
                .say(gone.isEmpty() ? SharedListMessages.NOTHING_REMOVED : SharedListMessages.HISTORY.formatted(lines)));
    }
}
