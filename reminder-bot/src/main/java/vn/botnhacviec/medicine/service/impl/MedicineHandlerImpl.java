package vn.botnhacviec.medicine.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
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
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.medicine.constants.DoseStatus;
import vn.botnhacviec.medicine.constants.MedicineCodes;
import vn.botnhacviec.medicine.constants.MedicineConstants;
import vn.botnhacviec.medicine.constants.MedicineMessages;
import vn.botnhacviec.medicine.constants.MedicineWords;
import vn.botnhacviec.medicine.domain.Medicine;
import vn.botnhacviec.medicine.service.MedicineReportReader;
import vn.botnhacviec.medicine.service.MedicineService;
import vn.botnhacviec.medicine.utils.DoseTimes;
import vn.botnhacviec.medicine.utils.MedicineView;
import vn.botnhacviec.nag.service.NagService;
import vn.botnhacviec.phraseguess.service.IntentGuesserService;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.stream.Stream;

import static vn.botnhacviec.medicine.constants.MedicinePatterns.*;

/** Khai báo thuốc, trả lời khi tới giờ uống và chỉnh thuốc đang nói tới. */
@Service
public class MedicineHandlerImpl implements FeatureHandler {

    private final MedicineService medicines;
    private final MedicineReportReader reports;
    private final NagService nags;
    private final FeatureContextService contexts;
    private final IntentGuesserService guesser;

    public MedicineHandlerImpl(MedicineService medicines, MedicineReportReader reports, NagService nags, FeatureContextService contexts,
            IntentGuesserService guesser) {
        this.guesser = guesser;
        this.medicines = medicines;
        this.reports = reports;
        this.nags = nags;
        this.contexts = contexts;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.MEDICINE;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        if (DOCTOR.matcher(said).matches()) return Optional.of(FeatureResult.ask(MedicineMessages.ASK_DOCTOR));
        var waiting = medicines.waiting(message.userId());
        if (waiting.isPresent() && (TAKEN.matcher(said).matches() || PERSON_TAKEN.matcher(said).matches())) return Optional.of(taken(message, waiting.get()));
        return reports.general(message).or(() -> declare(message));
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        if (context.value().isEmpty()) return Optional.empty();
        var medicine = medicines.find(message.userId(), Long.parseLong(context.value()));
        if (medicine.isEmpty()) return Optional.empty();
        var m = medicine.get();
        if (context.at(MedicineConstants.STOP_STEP) || context.at(MedicineConstants.CLEAR_STEP)) {
            var answer = confirm(message, m, context.at(MedicineConstants.STOP_STEP));
            if (answer.isPresent()) return answer;
        }
        return dose(message, m).or(() -> schedule(message, m)).or(() -> amount(message, m)).or(() -> reports.about(message, m)).or(() -> other(message, m));
    }

    // ------------------------------------------------------------------ khai báo

    private Optional<FeatureResult> declare(FeatureMessage message) {
        String said = message.folded();
        if (NOT_A_SCHEDULE.matcher(said).matches()) return Optional.empty();
        var found = NAME.matcher(said);
        var spans = new ArrayList<int[]>();
        while (found.find()) spans.add(new int[]{found.start(), found.end()});
        // “hộ chiếu chuyển sang két sắt” có chữ “sắt”, “chiều”, “sáng” khi bỏ dấu, nhưng không phải thuốc
        if (spans.isEmpty() || guesser.contradicts(message.text(), MedicineConstants.CLOSE_INTENTS)) return Optional.empty();
        var perDay = DAILY.matcher(said);
        boolean daily = perDay.find();
        boolean adding = ADD.matcher(said).matches();
        FeatureResult result = null;
        for (int i = 0; i < spans.size(); i++) {
            String around = spans.size() == 1 ? said : said.substring(spans.get(i)[1], i + 1 < spans.size() ? spans.get(i + 1)[0] : said.length());
            var times = DoseTimes.parse(around);
            if (times.isEmpty() && daily && perDay.group(1) != null) times =
                    MedicineConstants.TIMES_PER_DAY.get(Math.clamp(count(perDay.group(1)).intValue(), 1, 4) - 1);
            boolean sure = times.size() > 1 || !times.isEmpty() && (daily || adding || spans.size() > 1 || STOCK.matcher(said).find());
            boolean counted = daily || adding || STOCK.matcher(said).find();
            if (!sure || said.substring(spans.get(i)[0], spans.get(i)[1]).equals(ChatLanguage.fold(ANY_MEDICINE)) && !counted) continue;
            result = add(message, message.text().substring(spans.get(i)[0], spans.get(i)[1]).strip(), times, around);
        }
        return Optional.ofNullable(result);
    }

    private FeatureResult add(FeatureMessage message, String name, List<LocalTime> times, String details) {
        var added = medicines.add(message.context(), name, times);
        if (added.isEmpty()) return FeatureResult.ask(MedicineMessages.LIMIT.formatted(MedicineConstants.MAX_MEDICINES));
        var m = added.get();
        var dose = DOSE.matcher(details);
        var stock = STOCK.matcher(details);
        boolean hasDose = dose.find();
        boolean hasStock = stock.find();
        if (hasDose || hasStock) m = medicines.change(message.context(), m, x -> {
            if (hasDose) setDose(x, dose);
            if (hasStock) x.setStock(count(stock.group(1)));
        });
        open(message, m, "");
        return FeatureResult.of(MedicineCodes.MEDICINE_ADD).with(ResultFields.NAME, name)
                .say(MedicineMessages.ADDED.formatted(MedicineView.name(m), describe(m)));
    }

    private static void setDose(Medicine medicine, Matcher dose) {
        medicine.setDose(count(dose.group(1)));
        if (MedicineConstants.UNITS.containsKey(dose.group(2))) medicine.setUnit(MedicineConstants.UNITS.get(dose.group(2)));
    }

    private static BigDecimal count(String said) {
        return switch (said) {
            case MedicineWords.NUA -> new BigDecimal("0.5");
            case MedicineWords.MOT -> BigDecimal.ONE;
            case MedicineWords.HAI -> BigDecimal.TWO;
            case MedicineWords.BA -> new BigDecimal(3);
            case MedicineWords.BON -> new BigDecimal(4);
            default -> new BigDecimal(said.replace(',', '.'));
        };
    }

    // ------------------------------------------------------------------ tới giờ uống

    private Optional<FeatureResult> dose(FeatureMessage message, Medicine m) {
        String said = message.folded();
        if (DOCTOR.matcher(said).matches()) return Optional.of(FeatureResult.ask(MedicineMessages.ASK_DOCTOR));
        if (TAKEN.matcher(said).matches() || PERSON_TAKEN.matcher(said).matches()) return Optional.of(taken(message, m));
        if (SKIP.matcher(said).matches()) {
            medicines.record(message.context(), m, DoseStatus.SKIPPED);
            open(message, m, "");
            return Optional.of(named(MedicineCodes.DOSE_SKIP, m).say(MedicineMessages.SKIPPED.formatted(MedicineView.name(m))));
        }
        if (UNDO.matcher(said).matches()) {
            boolean undone = medicines.undoTaken(message.context(), m);
            open(message, m, MedicineConstants.DUE_STEP);
            return Optional.of(undone ? named(MedicineCodes.DOSE_UNDO, m).say(MedicineMessages.UNDONE.formatted(MedicineView.name(m)))
                    : FeatureResult.ask(MedicineMessages.NOTHING_TO_UNDO));
        }
        var snooze = SNOOZE.matcher(said);
        if (snooze.matches()) {
            int minutes = Integer.parseInt(snooze.group(1));
            nags.enable(message.userId(), m.getReminderId(), null, 1);
            nags.snooze(m.getReminderId(), minutes);
            open(message, m, MedicineConstants.DUE_STEP);
            return Optional.of(named(MedicineCodes.DOSE_SNOOZE, m).with(ResultFields.MINUTES, minutes)
                    .say(MedicineMessages.SNOOZED.formatted(VnFormat.duration(minutes), MedicineView.name(m))));
        }
        var missed = MISSED.matcher(said);
        if (!missed.matches()) return Optional.empty();
        String part = missed.group(1) != null ? missed.group(1) : missed.group(2);
        LocalTime at = medicines.times(m).stream().filter(t -> DoseTimes.partOf(t).equals(part)).findFirst().orElse(DoseTimes.usual(part));
        medicines.missed(message.context(), m, at);
        open(message, m, "");
        return Optional.of(named(MedicineCodes.DOSE_MISSED, m).say(MedicineMessages.MISSED.formatted(MedicineView.name(m), VnFormat.time(at))));
    }

    private FeatureResult taken(FeatureMessage message, Medicine m) {
        boolean recorded = medicines.record(message.context(), m, DoseStatus.TAKEN);
        open(message, m, MedicineConstants.TAKEN_STEP);
        if (!recorded) return named(MedicineCodes.DOSE_TAKEN, m).say(MedicineMessages.ALREADY_TAKEN);
        var text = new StringBuilder(MedicineMessages.TAKEN.formatted(MedicineView.name(m), VnFormat.time(message.now().toLocalTime())));
        var left = medicines.daysLeft(m);
        if (left.isPresent() && m.getStock().signum() == 0) {
            text.append(MedicineMessages.OUT_OF_STOCK.formatted(MedicineView.name(m)));
            if (m.isUntilEmpty()) {
                medicines.stop(message.context(), m);
                text.append("\n").append(MedicineMessages.FINISHED.formatted(MedicineView.name(m)));
            }
        } else if (left.isPresent() && left.get() <= m.getLowStockDays()
                && !m.isUntilEmpty()) text.append(MedicineMessages.LOW_STOCK.formatted(MedicineView.name(m), left.get()));
        return named(MedicineCodes.DOSE_TAKEN, m).say(text.toString());
    }

    // ------------------------------------------------------------------ giờ uống

    private Optional<FeatureResult> schedule(FeatureMessage message, Medicine m) {
        String said = message.folded();
        if (EVERY_OTHER_DAY.matcher(said).matches()) {
            var times = medicines.times(m);
            medicines.setEveryDays(message.context(), m, 2);
            String note = times.size() > 1 ? MedicineMessages.EVERY_ONE_TIME.formatted(VnFormat.time(times.getFirst())) : "";
            return Optional.of(changed(message, m, note).with(ResultFields.EVERY, "2d"));
        }
        var remove = REMOVE_PART.matcher(said);
        if (remove.matches()) return Optional.of(removePart(message, m, remove.group(1)));
        var change = CHANGE_TIME.matcher(said);
        if (change.matches()) {
            var wanted = DoseTimes.parse(change.group(1));
            if (wanted.isEmpty()) return Optional.empty();
            medicines.setTimes(message.context(), m, wanted.size() > 1 ? wanted : replaceNearest(medicines.times(m), wanted.getFirst()));
            return Optional.of(changed(message, m, "").with(ResultFields.TIME, wanted.getFirst()));
        }
        var days = FOR_DAYS.matcher(said);
        if (days.matches()) return Optional.of(set(message, m,
                x -> x.setEndOn(message.today().plusDays(Integer.parseInt(days.group(1)) - 1L))).with(ResultFields.DAYS, days.group(1)));
        if (!UNTIL_EMPTY.matcher(said).matches()) return Optional.empty();
        var result = set(message, m, x -> x.setUntilEmpty(true)).with(ResultFields.UNTIL, "stock_out");
        return Optional.of(m.getStock() == null ? result.say(MedicineMessages.ASK_STOCK_FIRST.formatted(MedicineView.name(m), m.getUnit())) : result);
    }

    private static List<LocalTime> replaceNearest(List<LocalTime> times, LocalTime wanted) {
        var nearest = times.stream().min(Comparator.comparingLong(t -> Math.abs(Duration.between(t, wanted).toMinutes()))).orElse(wanted);
        return Stream.concat(times.stream().filter(t -> !t.equals(nearest)), Stream.of(wanted)).sorted().toList();
    }

    private FeatureResult removePart(FeatureMessage message, Medicine m, String part) {
        var times = medicines.times(m);
        var kept = times.stream().filter(t -> !DoseTimes.partOf(t).equals(part)).toList();
        var result = named(MedicineCodes.MEDICINE_SET, m).with(ResultFields.REMOVE, MedicineConstants.PART_CODES.get(part));
        open(message, m, "");
        String spoken = MedicineConstants.PART_NAMES.get(part);
        if (kept.size() == times.size()) return result.say(MedicineMessages.NO_SUCH_TIME.formatted(MedicineView.name(m), spoken, MedicineView.times(times)));
        if (kept.isEmpty()) return result.say(MedicineMessages.CANNOT_REMOVE.formatted(MedicineView.name(m), m.getName()));
        medicines.setTimes(message.context(), m, kept);
        return changed(message, m, "").with(ResultFields.REMOVE, MedicineConstants.PART_CODES.get(part));
    }

    // ------------------------------------------------------------------ liều lượng, số còn

    private Optional<FeatureResult> amount(FeatureMessage message, Medicine m) {
        String said = message.folded();
        var dose = DOSE.matcher(said);
        var stock = STOCK.matcher(said);
        boolean hasDose = dose.find();
        boolean hasStock = stock.find() && !message.question();
        if (hasDose || hasStock) {
            var result = set(message, m, x -> {
                if (hasDose) setDose(x, dose);
                if (hasStock) x.setStock(count(stock.group(1)));
            });
            return Optional.of(result.with(ResultFields.DOSE, hasDose ? count(dose.group(1)).toPlainString() : null)
                    .with(ResultFields.STOCK, hasStock ? stock.group(1) : null));
        }
        var only = DOSE_ONLY.matcher(said);
        if (only.matches()) return Optional.of(set(message, m, x -> setDose(x, only)).with(ResultFields.DOSE, count(only.group(1)).toPlainString()));
        if (OUT.matcher(said).matches()) return Optional.of(set(message, m, x -> x.setStock(BigDecimal.ZERO)).with(ResultFields.STOCK, 0));
        var more = BOUGHT_MORE.matcher(said);
        if (more.matches()) {
            var result = set(message, m, x -> x.setStock((x.getStock() == null ? BigDecimal.ZERO : x.getStock()).add(new BigDecimal(more.group(1)))));
            return Optional.of(result.as(MedicineCodes.MEDICINE_STOCK_ADD).with(ResultFields.COUNT, more.group(1)));
        }
        if (BOUGHT_BOX.matcher(said).matches()) return Optional.of(keep(message, m, FeatureResult.ask(MedicineMessages.ASK_COUNT)));
        var low = LOW_STOCK.matcher(said);
        if (low.matches()) return Optional.of(set(message, m, x -> x.setLowStockDays(Integer.parseInt(low.group(1))))
                .with(ResultFields.LOW_STOCK_DAYS, low.group(1)));
        var cost = MoneyWordsReader.first(message.text());
        if (!COST.matcher(said).matches() || cost.isEmpty()) return Optional.empty();
        return Optional.of(FeatureResult.command(MedicineMessages.EXPENSE_COMMAND.formatted(m.getName(), cost.getAsLong())));
    }

    // ------------------------------------------------------------------ việc khác

    private Optional<FeatureResult> other(FeatureMessage message, Medicine m) {
        String said = message.folded();
        var meal = WITH_MEAL.matcher(said);
        if (meal.matches()) {
            String note = message.original(meal, 1);
            return Optional.of(set(message, m, x -> x.setNote(note)).with(ResultFields.NOTE, note));
        }
        var person = OF_PERSON.matcher(said);
        if (person.matches()) {
            String who = message.original(person, 1);
            return Optional.of(set(message, m, x -> x.setPerson(who)).with(ResultFields.NAME, m.getName()).with(ResultFields.PERSON, who));
        }
        if (UNTIL_DONE.matcher(said).matches()) {
            var nag = nags.enable(message.userId(), m.getReminderId(), null, null);
            open(message, m, "");
            return Optional.of(FeatureResult.of(MedicineCodes.NAG_ON).with(ResultFields.ITEM, m.getName())
                    .say(MedicineMessages.NAG_ON.formatted(MedicineView.name(m), VnFormat.duration(nag.everyMinutes()))));
        }
        if (SAVE.matcher(said).matches()) return Optional.of(keep(message, m, FeatureResult.of(MedicineCodes.ACK).say(MedicineMessages.SAVED)));
        var stop = STOP_ALL.matcher(said);
        if (stop.matches()) {
            var chosen = stop.group(1) == null ? Optional.of(m) : ItemWords.find(medicines.active(message.userId()), Medicine::getName, stop.group(1));
            if (chosen.isEmpty()) return Optional.empty();
            open(message, chosen.get(), MedicineConstants.STOP_STEP);
            return Optional.of(FeatureResult.ask(MedicineMessages.ASK_STOP.formatted(MedicineView.name(chosen.get()))));
        }
        if (!CLEAR_LOG.matcher(said).matches()) return Optional.empty();
        open(message, m, MedicineConstants.CLEAR_STEP);
        return Optional.of(FeatureResult.ask(MedicineMessages.ASK_CLEAR));
    }

    private Optional<FeatureResult> confirm(FeatureMessage message, Medicine m, boolean stopping) {
        if (ItemWordPatterns.NO.matcher(message.folded())
                .matches()) return Optional.of(keep(message, m, FeatureResult.of(MedicineCodes.NONE).say(MedicineMessages.KEPT)));
        if (!ItemWordPatterns.YES.matcher(message.folded()).matches()) return Optional.empty();
        if (stopping) {
            medicines.stop(message.context(), m);
            contexts.close(message.accountId());
            return Optional.of(named(MedicineCodes.MEDICINE_STOP, m).say(MedicineMessages.STOPPED.formatted(MedicineView.name(m))));
        }
        medicines.clearDoses(message.userId());
        return Optional.of(keep(message, m, FeatureResult.of(MedicineCodes.DOSE_LOG_CLEAR).say(MedicineMessages.CLEARED)));
    }

    // ------------------------------------------------------------------ dùng chung

    private FeatureResult set(FeatureMessage message, Medicine m, Consumer<Medicine> change) {
        medicines.change(message.context(), m, change);
        return changed(message, m, "");
    }

    private FeatureResult changed(FeatureMessage message, Medicine m, String note) {
        open(message, m, "");
        return named(MedicineCodes.MEDICINE_SET, m).say(MedicineMessages.CHANGED.formatted(MedicineView.name(m), describe(m)) + note);
    }

    private String describe(Medicine m) {
        return MedicineView.details(m, medicines.times(m), medicines.daysLeft(m));
    }

    private FeatureResult keep(FeatureMessage message, Medicine m, FeatureResult result) {
        open(message, m, "");
        return result;
    }

    private void open(FeatureMessage message, Medicine m, String step) {
        contexts.open(message.accountId(), kind(), step, m.getId().toString());
    }

    private static FeatureResult named(String action, Medicine m) {
        return FeatureResult.of(action).with(ResultFields.NAME, m.getName());
    }
}
