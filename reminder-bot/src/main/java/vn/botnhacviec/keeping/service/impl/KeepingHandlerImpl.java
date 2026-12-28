package vn.botnhacviec.keeping.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.keeping.constants.KeepingCodes;
import vn.botnhacviec.keeping.constants.KeepingConstants;
import vn.botnhacviec.keeping.constants.KeepingMessages;
import vn.botnhacviec.keeping.domain.KeptItem;
import vn.botnhacviec.keeping.service.KeepingService;
import vn.botnhacviec.language.constants.TalkWordsPatterns;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TalkWords;
import vn.botnhacviec.phraseguess.constants.ContextAct;
import vn.botnhacviec.phraseguess.service.ContextGuesserService;
import vn.botnhacviec.phraseguess.service.IntentGuesserService;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.keeping.constants.KeepingPatterns.*;

/** “Hộ chiếu để ở ngăn kéo thứ hai”, “passport của mình đâu rồi”. */
@Service
public class KeepingHandlerImpl implements FeatureHandler {

    private static final String REMOVING = "REMOVE";

    private final KeepingService keeping;
    private final FeatureContextService contexts;
    private final IntentGuesserService guesser;
    private final ContextGuesserService followUps;

    public KeepingHandlerImpl(KeepingService keeping, FeatureContextService contexts, IntentGuesserService guesser, ContextGuesserService followUps) {
        this.followUps = followUps;
        this.keeping = keeping;
        this.contexts = contexts;
        this.guesser = guesser;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.KEEPING_PLACE;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        return question(message).or(() -> declare(message));
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        var item = context.value().isEmpty() ? Optional.<KeptItem>empty() : keeping.find(message.userId(), Long.parseLong(context.value()));
        if (item.isEmpty()) return Optional.empty();
        var k = item.get();
        if (context.at(REMOVING)) {
            var answer = confirm(message, k);
            if (answer.isPresent()) return answer;
        }
        return change(message, k).or(() -> talk(message, k));
    }

    private void open(FeatureMessage message, KeptItem item, String step) {
        contexts.open(message.accountId(), kind(), step, item.getId().toString());
    }

    // ------------------------------------------------------------------ cất đồ

    private Optional<FeatureResult> declare(FeatureMessage message) {
        String said = message.folded();
        if (NOT_KEEPING.matcher(said).matches() || message.question()) return Optional.empty();
        Matcher put = PUT.matcher(said);
        Matcher at = IS_AT.matcher(said);
        Matcher found = put.matches() ? put : at;
        if (!put.matches() && !at.matches()) return Optional.empty();
        String item = message.original(found, 1);
        String place = message.original(found, 2);
        // “Nhầm, để ở tủ quần áo” là sửa chỗ, không phải món đồ tên “nhầm”
        if (TalkWords.only(item) || DENIED.matcher(item).matches()) {
            if (!SPOT_FIRST.matcher(found.group(2)).matches()) return Optional.empty();
            return Optional.of(inTalk(message).map(k -> move(message, k, SPOT_END.matcher(place).replaceFirst("")))
                    .orElseGet(() -> FeatureResult.ask(KeepingMessages.WHICH_ITEM.formatted(place))));
        }
        if (keeping.named(message.userId(), item).isEmpty()) {
            var moved = movedInTalk(message);
            if (moved.isPresent()) return moved;
        }
        boolean spot = SPOT_FIRST.matcher(found.group(2)).matches();
        boolean known = keeping.all(message.userId()).stream()
                .anyMatch(k -> ChatLanguage.fold(k.getPlace()).equals(found.group(2))
                || ChatLanguage.fold(k.getItem()).equals(found.group(1)));
        if (!spot && !known || NOT_AN_ITEM.matcher(found.group(1)).matches() || found.group(1).split(" ").length > 6
                || found.group(2).split(" ").length > 8 || guesser.contradicts(message.text(),
                KeepingConstants.CLOSE_INTENTS)) return Optional.empty();
        return Optional.of(save(message, item, place));
    }

    private FeatureResult save(FeatureMessage message, String item, String place) {
        var before = keeping.all(message.userId()).stream().filter(k -> ChatLanguage.fold(k.getItem()).equals(ChatLanguage.fold(item)))
                .findFirst().map(KeptItem::getPlace);
        var saved = keeping.add(message.userId(), item, place);
        open(message, saved, "");
        if (before.isEmpty()) return FeatureResult.of(KeepingCodes.PLACE_ADD).with(ResultFields.ITEM, item).with(ResultFields.PLACE, place)
                .say(KeepingMessages.SAVED.formatted(item, place, item));
        return FeatureResult.of(KeepingCodes.PLACE_MOVE).with(ResultFields.ITEM, item).with(ResultFields.PLACE, place)
                .say(before.get().equalsIgnoreCase(place) ? KeepingMessages.SAME.formatted(item, place)
                        : KeepingMessages.MOVED.formatted(item, place, before.get()));
    }

    /** Món đang nói tới trong chat này. */
    private Optional<KeptItem> inTalk(FeatureMessage message) {
        return contexts.current(message.accountId()).filter(c -> c.kind() == kind() && !c.value().isEmpty())
                .flatMap(c -> keeping.find(message.userId(), Long.parseLong(c.value())));
    }

    /** “Mẹ mình cất vào balo đen rồi” ngay sau khi hỏi cái kéo: cái kéo đổi chỗ, không phải món tên “mẹ mình”. */
    private Optional<FeatureResult> movedInTalk(FeatureMessage message) {
        var talked = inTalk(message);
        if (talked.isEmpty()) return Optional.empty();
        if (TalkWordsPatterns.ANOTHER_THING.matcher(message.text().strip()).matches()) return Optional.empty();
        return followUps.guess(message.text(), KeepingConstants.IN_TALK, "")
                .filter(g -> g.act().equals(ContextAct.PLACE_MOVE.key()) && g.sure() >= KeepingConstants.MOVED && g.command() != null)
                .flatMap(g -> {
            var move = MOVE.matcher(ChatLanguage.fold(g.command()));
            return move.matches() && move.group(1) != null
                    ? Optional.of(move(message, talked.get(), g.command().substring(move.start(1), move.end(1)))) : Optional.empty();
        });
    }

    // ------------------------------------------------------------------ hỏi

    private Optional<FeatureResult> question(FeatureMessage message) {
        String said = message.folded();
        var all = keeping.all(message.userId());
        if (LIST.matcher(said).matches()) return Optional.of(list(message, all));
        if (all.isEmpty()) return Optional.empty();
        if (LATEST.matcher(said).matches()) return Optional.of(where(message, all.getFirst()).with(ResultFields.ITEM, "latest"));
        Matcher contents = CONTENTS.matcher(said);
        if (contents.matches()) return Optional.of(contents(message, message.original(contents, contents.group(1) != null ? 1 : 2), all));
        Matcher where = WHERE.matcher(said);
        return where.matches() ? keeping.named(message.userId(), message.original(where, 1)).map(k -> where(message, k)) : Optional.empty();
    }

    private FeatureResult where(FeatureMessage message, KeptItem k) {
        open(message, k, "");
        return FeatureResult.of(KeepingCodes.PLACE_QUERY).with(ResultFields.ITEM, k.getItem()).say(KeepingMessages.WHERE.formatted(k.getItem(), k.getPlace(),
                k.getDetail() == null ? "" : KeepingMessages.DETAIL.formatted(k.getDetail()), k.getHolder() == null ? ""
                        : KeepingMessages.HELD.formatted(k.getHolder())));
    }

    private FeatureResult list(FeatureMessage message, List<KeptItem> all) {
        if (all.isEmpty()) return FeatureResult.of(KeepingCodes.PLACE_LIST).say(KeepingMessages.ALL_NONE);
        open(message, all.getFirst(), "");
        return FeatureResult.of(KeepingCodes.PLACE_LIST)
                .say(KeepingMessages.ALL.formatted(all.stream().map(k -> KeepingMessages.ALL_LINE.formatted(k.getItem(), k.getPlace(),
                k.getHolder() == null ? "" : KeepingMessages.HELD.formatted(k.getHolder()))).collect(Collectors.joining())));
    }

    private FeatureResult contents(FeatureMessage message, String place, List<KeptItem> all) {
        String wanted = ChatLanguage.fold(place);
        var there = all.stream().filter(k -> ChatLanguage.fold(k.getPlace()).contains(wanted) || wanted.contains(ChatLanguage.fold(k.getPlace()))).toList();
        if (!there.isEmpty()) open(message, there.getFirst(), "");
        return FeatureResult.of(KeepingCodes.PLACE_LIST).with(ResultFields.PLACE, place).say(there.isEmpty() ? KeepingMessages.IN_PLACE_NONE.formatted(place)
                : KeepingMessages.IN_PLACE.formatted(place, there.stream().map(KeptItem::getItem).collect(Collectors.joining(KeepingMessages.AND))));
    }

    // ------------------------------------------------------------------ chỉnh món đang nói tới

    private Optional<FeatureResult> change(FeatureMessage message, KeptItem k) {
        String said = message.folded();
        Matcher same = SAME_PLACE.matcher(said);
        if (same.matches()) return Optional.of(save(message, message.original(same, 1), k.getPlace()));
        if (STILL_THERE.matcher(said).matches()) return Optional.of(k.getOldPlaces().isEmpty() ? where(message, k)
                : move(message, k, k.getOldPlaces().getFirst()));
        Matcher move = MOVE.matcher(said);
        if (move.matches()) return Optional.of(move(message, k, message.original(move, move.group(1) != null ? 1 : move.group(2) != null ? 2 : 3)));
        Matcher lent = LENT.matcher(said);
        if (lent.matches()) {
            String holder = message.original(lent, lent.group(1) != null ? 1 : 2);
            keeping.change(k, x -> x.setHolder(holder));
            open(message, k, "");
            return Optional.of(set(k).with(ResultFields.HOLDER, holder).say(KeepingMessages.LENT.formatted(k.getItem(), holder)));
        }
        if (RETURNED.matcher(said).matches() && k.getHolder() != null) {
            keeping.change(k, x -> x.setHolder(null));
            open(message, k, "");
            return Optional.of(set(k).with(ResultFields.HOLDER, "none").say(KeepingMessages.RETURNED.formatted(k.getItem(), k.getPlace())));
        }
        Matcher detail = DETAIL.matcher(said);
        if (!detail.matches()) return Optional.empty();
        String where = message.original(detail, 1);
        keeping.change(k, x -> x.setDetail(where));
        open(message, k, "");
        return Optional.of(set(k).with(ResultFields.NOTE, where).say(KeepingMessages.DETAIL_SET.formatted(k.getItem(), where)));
    }

    private static FeatureResult set(KeptItem k) {
        return FeatureResult.of(KeepingCodes.PLACE_SET).with(ResultFields.ITEM, k.getItem());
    }

    private FeatureResult move(FeatureMessage message, KeptItem k, String place) {
        String old = k.getPlace();
        keeping.move(k, place);
        open(message, k, "");
        return FeatureResult.of(KeepingCodes.PLACE_MOVE).with(ResultFields.ITEM, k.getItem()).with(ResultFields.PLACE, place)
                .say(KeepingMessages.MOVED.formatted(k.getItem(), place, old));
    }

    private Optional<FeatureResult> talk(FeatureMessage message, KeptItem k) {
        String said = message.folded();
        String before = k.getOldPlaces().isEmpty() ? KeepingMessages.NOTHING_BEFORE : String.join(KeepingMessages.AND, k.getOldPlaces());
        if (BEFORE.matcher(said).matches()) return Optional.of(keep(message, k, FeatureResult.of(KeepingCodes.PLACE_HISTORY)
                .with(ResultFields.ITEM, k.getItem())
                .say(k.getOldPlaces().isEmpty() ? KeepingMessages.HISTORY_NONE.formatted(k.getItem(), k.getPlace())
                        : KeepingMessages.HISTORY.formatted(k.getItem(), before, k.getPlace()))));
        if (OTHER.matcher(said).matches()) {
            var other = keeping.all(message.userId()).stream().filter(o -> !o.getId().equals(k.getId())).findFirst();
            if (other.isPresent()) return Optional.of(where(message, other.get()).with(ResultFields.ITEM, "other"));
        }
        if (REMOVE.matcher(said).matches()) {
            open(message, k, REMOVING);
            return Optional.of(FeatureResult.ask(KeepingMessages.ASK_REMOVE.formatted(k.getItem())));
        }
        if (LOCK.matcher(said).matches()) return Optional.of(keep(message, k, FeatureResult.ask(KeepingMessages.LOCK)));
        if (LOST.matcher(said).matches()) return Optional.of(keep(message, k, FeatureResult.ask(KeepingMessages.LOST.formatted(before))
                .with(ResultFields.ITEM, k.getItem())));
        return NOT_FOUND.matcher(said).matches() ? Optional.of(keep(message, k,
                FeatureResult.ask(KeepingMessages.NOT_FOUND.formatted(k.getPlace(), before)))) : Optional.empty();
    }

    private FeatureResult keep(FeatureMessage message, KeptItem k, FeatureResult result) {
        open(message, k, "");
        return result;
    }

    private Optional<FeatureResult> confirm(FeatureMessage message, KeptItem k) {
        boolean yes = ItemWordPatterns.YES.matcher(message.folded()).matches();
        if (!yes && !ItemWordPatterns.NO.matcher(message.folded()).matches()) return Optional.empty();
        contexts.close(message.accountId());
        if (!yes) return Optional.of(FeatureResult.of(KeepingCodes.NONE).say(KeepingMessages.KEPT));
        keeping.remove(k);
        return Optional.of(FeatureResult.of(KeepingCodes.PLACE_REMOVE).with(ResultFields.ITEM, k.getItem())
                .say(KeepingMessages.REMOVED.formatted(k.getItem())));
    }
}
