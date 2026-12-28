package vn.botnhacviec.sharedlist.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.utils.ItemWords;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.feature.utils.PersonNames;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.sharedlist.constants.SharedListCodes;
import vn.botnhacviec.sharedlist.constants.SharedListConstants;
import vn.botnhacviec.sharedlist.constants.SharedListMessages;
import vn.botnhacviec.sharedlist.constants.SharedListWords;
import vn.botnhacviec.sharedlist.domain.SharedItem;
import vn.botnhacviec.sharedlist.dto.ListTalk;
import vn.botnhacviec.sharedlist.service.SharedListDialogue;
import vn.botnhacviec.sharedlist.service.SharedListOverview;
import vn.botnhacviec.sharedlist.service.SharedListService;
import vn.botnhacviec.sharedlist.utils.SharedListView;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.language.utils.SpendingText.money;
import static vn.botnhacviec.sharedlist.constants.SharedListPatterns.*;

@Service
public class SharedListDialogueImpl implements SharedListDialogue {

    private final SharedListService lists;
    private final SharedListOverview overview;

    public SharedListDialogueImpl(SharedListService lists, SharedListOverview overview) {
        this.lists = lists;
        this.overview = overview;
    }

    @Override
    public Optional<FeatureResult> answer(ListTalk talk) {
        if (talk.context().at(SharedListConstants.DROP_STEP)) {
            var answer = confirmDrop(talk);
            if (answer.isPresent()) return answer;
        }
        return overview.answer(talk).or(() -> bought(talk)).or(() -> taken(talk)).or(() -> dropped(talk)).or(() -> added(talk));
    }

    private static void touch(ListTalk talk, SharedItem item) {
        talk.remember().accept(SharedListConstants.TALK_STEP, item == null ? "" : item.getId().toString());
    }

    /** Món vừa được nhắc tới trong nhóm. */
    private static Optional<SharedItem> last(ListTalk talk) {
        return talk.board().items().stream().filter(i -> i.getId().toString().equals(talk.context().value())).findFirst();
    }

    private static Optional<SharedItem> find(ListTalk talk, String title) {
        var open = ItemWords.find(talk.board().open(), SharedItem::getTitle, title);
        return open.isPresent() ? open : ItemWords.find(talk.board().items(), SharedItem::getTitle, title);
    }

    // ------------------------------------------------------------------ mua xong

    private Optional<FeatureResult> bought(ListTalk talk) {
        String said = talk.said().folded();
        if (MY_PART_DONE.matcher(said).matches()) return Optional.of(myPart(talk));
        Matcher cost = COST.matcher(said);
        if (cost.matches()) {
            var item = find(talk, talk.said().original(cost, 1));
            var amount = MoneyWordsReader.first(talk.said().original(cost, 2));
            if (item.isPresent() && amount.isPresent()) return Optional.of(cost(talk, item.get(), amount.getAsLong()));
        }
        Matcher home = AT_HOME.matcher(said);
        if (home.matches()) return find(talk, talk.said().original(home, 1)).map(i -> check(talk, i));
        Matcher bought = BOUGHT.matcher(said);
        if (bought.matches()) {
            var item = find(talk, talk.said().original(bought, 1));
            if (item.isPresent()) return Optional.of(check(talk, item.get()));
            if (talk.open()) return fresh(talk, talk.said().original(bought, 1)).map(i -> check(talk, i));
        }
        return BOUGHT_LAST.matcher(said).matches() ? last(talk).map(i -> check(talk, i)) : Optional.empty();
    }

    private FeatureResult check(ListTalk talk, SharedItem item) {
        if (item.getCheckedBy() != null && !item.getCheckedBy().equals(talk.speaker())) return FeatureResult.of("SHARED_CONFLICT")
                .with(ResultFields.ITEM, item.getTitle()).say(SharedListMessages.CONFLICT.formatted(item.getTitle(), item.getCheckedBy()));
        lists.change(item, i -> i.setCheckedBy(talk.speaker()));
        touch(talk, item);
        return FeatureResult.of("SHARED_CHECK").with(ResultFields.ITEM, item.getTitle()).with(ResultFields.BY, talk.speaker())
                .say(checked(talk, item.getTitle()));
    }

    private String checked(ListTalk talk, String what) {
        var left = lists.board(talk.board().list()).open();
        return left.isEmpty() ? SharedListMessages.CHECKED_LAST.formatted(talk.speaker(), what)
                : SharedListMessages.CHECKED.formatted(talk.speaker(), what, SharedListView.titles(left));
    }

    private FeatureResult myPart(ListTalk talk) {
        var result = FeatureResult.of("SHARED_CHECK").with(ResultFields.BY, talk.speaker()).with(ResultFields.ITEM, "assigned");
        var mine = talk.board().open().stream().filter(i -> talk.speaker().equals(i.getAssignee())).toList();
        if (mine.isEmpty()) return result.say(SharedListMessages.NOT_MINE.formatted(talk.speaker()));
        mine.forEach(i -> lists.change(i, x -> x.setCheckedBy(talk.speaker())));
        return result.say(checked(talk, SharedListView.titles(mine)));
    }

    private FeatureResult cost(ListTalk talk, SharedItem item, long amount) {
        lists.change(item, i -> {
            i.setCheckedBy(talk.speaker());
            i.setCost(amount);
        });
        touch(talk, item);
        return FeatureResult.of(SharedListCodes.EXPENSE_SHARED).with(ResultFields.LABEL, item.getTitle()).with(ResultFields.AMOUNT, amount)
                .with(ResultFields.PERSON, talk.speaker())
                .say(SharedListMessages.COST_SET.formatted(talk.speaker(), item.getTitle(), money(amount), money(lists.board(talk.board().list()).cost())));
    }

    // ------------------------------------------------------------------ nhận mua

    private Optional<FeatureResult> taken(ListTalk talk) {
        String said = talk.said().folded();
        if (TAKE_ALL.matcher(said).matches()) return Optional.of(takeAll(talk));
        Matcher take = TAKE.matcher(said);
        if (take.matches()) {
            var items = items(talk, talk.said().original(take, take.group(1) != null ? 1 : 2));
            boolean sure = take.group(1) != null ? said.startsWith(SharedListWords.DE_) : said.endsWith(SharedListWords.SAU_LO);
            if (items.isEmpty() && sure) items = fresh(talk, talk.said().original(take, take.group(1) != null ? 1 : 2)).map(List::of).orElse(List.of());
            if (!items.isEmpty()) return Optional.of(assign(talk, items, talk.speaker()));
        }
        Matcher give = GIVE.matcher(said);
        if (give.matches() && PersonNames.person(talk.said().original(give, 1))) {
            var items = items(talk, talk.said().original(give, 2));
            // “Giao Lan đặt bánh hạn thứ 6” có hạn riêng thì là việc được giao, không phải món trong danh sách
            if (items.isEmpty() && said.contains(SharedListWords.SAU_MUA_) && !said.contains(SharedListWords.SAU_HAN_)) items =
                    fresh(talk, talk.said().original(give, 2)).map(List::of).orElse(List.of());
            if (!items.isEmpty()) return Optional.of(assign(talk, items, talk.said().original(give, 1)));
        }
        if (!WITHDRAW.matcher(said).matches()) return Optional.empty();
        var mine = talk.board().open().stream().filter(i -> talk.speaker().equals(i.getAssignee())).toList();
        mine.forEach(i -> lists.change(i, x -> x.setAssignee(null)));
        return Optional.of(FeatureResult.of("SHARED_UNASSIGN").with(ResultFields.PERSON, talk.speaker())
                .say(mine.isEmpty() ? SharedListMessages.NOT_MINE.formatted(talk.speaker())
                : SharedListMessages.DROPPED_OUT.formatted(talk.speaker(), SharedListView.titles(mine))));
    }

    /** Món chưa có trong danh sách mà nói rõ là đi mua thì thêm vào luôn. */
    private Optional<SharedItem> fresh(ListTalk talk, String title) {
        boolean item = title.split(" ").length <= SharedListConstants.MAX_WORDS && !CHAT.matcher(ChatLanguage.fold(title)).matches()
                && MoneyWordsReader.first(title).isEmpty();
        return item ? lists.add(talk.board(), title, talk.speaker()) : Optional.empty();
    }

    /** Mọi món được nhắc tên phải có trong danh sách, thiếu một món là câu nói chuyện khác. */
    private static List<SharedItem> items(ListTalk talk, String said) {
        var whole = find(talk, said);
        if (whole.isPresent()) return List.of(whole.get());
        var found = new ArrayList<SharedItem>();
        for (String title : ItemWords.split(said)) {
            var item = find(talk, title);
            if (item.isEmpty()) return List.of();
            found.add(item.get());
        }
        return found;
    }

    private FeatureResult assign(ListTalk talk, List<SharedItem> items, String person) {
        items.forEach(i -> lists.change(i, x -> x.setAssignee(person)));
        touch(talk, items.getLast());
        return FeatureResult.of("SHARED_ASSIGN").with(ResultFields.ITEM,
                String.join(",", items.stream().map(SharedItem::getTitle).toList())).with(ResultFields.PERSON, person)
                .say(SharedListMessages.TAKEN.formatted(person, SharedListView.titles(items)));
    }

    private FeatureResult takeAll(ListTalk talk) {
        var last = last(talk).filter(SharedItem::open);
        var free = last.map(List::of).orElseGet(() -> talk.board().open().stream().filter(i -> i.getAssignee() == null).toList());
        if (free.isEmpty()) return FeatureResult.of("SHARED_ASSIGN").say(SharedListMessages.LEFT_NONE);
        free.forEach(i -> lists.change(i, x -> x.setAssignee(talk.speaker())));
        return FeatureResult.of("SHARED_ASSIGN").with(ResultFields.PERSON, talk.speaker())
                .say(SharedListMessages.TAKEN_ALL.formatted(talk.speaker(), SharedListView.titles(free)));
    }

    // ------------------------------------------------------------------ bỏ món

    private Optional<FeatureResult> dropped(ListTalk talk) {
        String said = talk.said().folded();
        Matcher from = DROP_FROM.matcher(said);
        if (from.matches()) return find(talk, talk.said().original(from, 1)).map(i -> drop(talk, i));
        Matcher have = HAVE.matcher(said);
        if (have.matches()) return find(talk, talk.said().original(have, 1)).map(i -> {
            touch(talk, i);
            return FeatureResult.of("SHARED_CONFLICT").with(ResultFields.ITEM, i.getTitle())
                    .say(SharedListMessages.HAVE_ALREADY.formatted(i.getTitle(), i.getTitle()));
        });
        Matcher dont = DONT_BUY.matcher(said);
        if (dont.matches()) return find(talk, talk.said().original(dont, 1)).map(i -> askDrop(talk, i))
                .or(() -> Optional.of(FeatureResult.ask(SharedListMessages.QUERY_UNKNOWN.formatted(talk.said().original(dont, 1)))));
        if (DROP_LAST.matcher(said).matches()) return last(talk).map(i -> drop(talk, i));
        Matcher drop = DROP.matcher(said);
        return drop.matches() ? find(talk, talk.said().original(drop, 1)).map(i -> drop(talk, i)) : Optional.empty();
    }

    private static FeatureResult askDrop(ListTalk talk, SharedItem item) {
        talk.remember().accept(SharedListConstants.DROP_STEP, item.getId().toString());
        return FeatureResult.ask(SharedListMessages.ASK_DROP.formatted(item.getTitle()));
    }

    private FeatureResult drop(ListTalk talk, SharedItem item) {
        lists.change(item, i -> i.setRemovedBy(talk.speaker()));
        touch(talk, null);
        return FeatureResult.of("SHARED_REMOVE").with(ResultFields.ITEM, item.getTitle()).say(SharedListMessages.REMOVED.formatted(item.getTitle()));
    }

    private Optional<FeatureResult> confirmDrop(ListTalk talk) {
        boolean yes = ItemWordPatterns.YES.matcher(talk.said().folded()).matches();
        if (!yes && !ItemWordPatterns.NO.matcher(talk.said().folded()).matches()) return Optional.empty();
        var item = last(talk);
        touch(talk, null);
        return Optional.of(!yes || item.isEmpty() ? FeatureResult.of(SharedListCodes.NONE).say(SharedListMessages.KEPT) : drop(talk, item.get()));
    }

    // ------------------------------------------------------------------ thêm món

    private Optional<FeatureResult> added(ListTalk talk) {
        String said = talk.said().folded();
        if (talk.said().question()) return Optional.empty();
        Matcher wordy = ADD_LONG.matcher(said);
        if (wordy.matches()) return Optional.of(add(talk, ItemWords.split(talk.said().original(wordy, 1))));
        Matcher add = ADD.matcher(said);
        Matcher more = MORE.matcher(said);
        String what = add.matches() ? talk.said().original(add, 1) : more.matches() && !CHAT.matcher(more.group(1)).matches()
                ? talk.said().original(more, 1) : null;
        if (what == null || MoneyWordsReader.first(what).isPresent()) return Optional.empty();
        return Optional.of(add(talk, ItemWords.split(what)));
    }

    private FeatureResult add(ListTalk talk, List<String> titles) {
        if (talk.board().items().size()
                + titles.size() > SharedListConstants.MAX_ITEMS) return FeatureResult.ask(SharedListMessages.FULL.formatted(SharedListConstants.MAX_ITEMS));
        var added = new ArrayList<SharedItem>();
        var known = new ArrayList<String>();
        for (String title : titles) lists.add(lists.board(talk.board().list()), title, talk.speaker()).ifPresentOrElse(added::add, () -> known.add(title));
        String extra = known.isEmpty() ? "" : SharedListMessages.KNOWN.formatted(String.join(", ", known));
        if (added.isEmpty()) {
            find(talk, known.getFirst()).ifPresent(i -> touch(talk, i));
            return FeatureResult.of("SHARED_ADD").with(ResultFields.ITEM, String.join(",", titles)).with(ResultFields.BY, talk.speaker()).say("🛒" + extra);
        }
        touch(talk, added.getLast());
        return FeatureResult.of("SHARED_ADD").with(ResultFields.ITEM, String.join(",", titles)).with(ResultFields.BY, talk.speaker())
                .say(SharedListMessages.ADDED.formatted(SharedListView.titles(added), extra));
    }

    public static String key(String name) {
        return ChatLanguage.fold(name);
    }
}
