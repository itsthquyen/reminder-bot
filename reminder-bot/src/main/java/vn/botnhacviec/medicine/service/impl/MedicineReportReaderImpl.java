package vn.botnhacviec.medicine.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.language.utils.SpendingText;
import vn.botnhacviec.medicine.constants.DoseStatus;
import vn.botnhacviec.medicine.constants.MedicineCodes;
import vn.botnhacviec.medicine.constants.MedicineConstants;
import vn.botnhacviec.medicine.constants.MedicineMessages;
import vn.botnhacviec.medicine.constants.MedicineWords;
import vn.botnhacviec.medicine.domain.DoseLog;
import vn.botnhacviec.medicine.domain.Medicine;
import vn.botnhacviec.medicine.service.MedicineReportReader;
import vn.botnhacviec.medicine.service.MedicineService;
import vn.botnhacviec.medicine.utils.DoseTimes;
import vn.botnhacviec.medicine.utils.MedicineView;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import static vn.botnhacviec.medicine.constants.MedicinePatterns.*;

@Service
public class MedicineReportReaderImpl implements MedicineReportReader {

    private final MedicineService medicines;
    private final FeatureContextService contexts;

    public MedicineReportReaderImpl(MedicineService medicines, FeatureContextService contexts) {
        this.medicines = medicines;
        this.contexts = contexts;
    }

    @Override
    public Optional<FeatureResult> general(FeatureMessage message) {
        String said = message.folded();
        if (STOCK_ALL.matcher(said).matches()) return Optional.of(all(message, MedicineCodes.MEDICINE_STOCK, MedicineMessages.LIST));
        if (LIST.matcher(said).matches()) return Optional.of(all(message, MedicineCodes.MEDICINE_QUERY, MedicineMessages.LIST));
        if (FOR_DOCTOR.matcher(said).matches()) return Optional.of(forDoctor(message));
        if (medicines.active(message.userId()).isEmpty()) return Optional.empty();
        var part = PART_QUERY.matcher(said);
        if (part.matches()) return Optional.of(part(message, part.group(1)));
        if (REPORT_TODAY.matcher(said).matches()) return Optional.of(report(message, message.today(), message.today(), MedicineMessages.TODAY, "today"));
        if (REPORT_YESTERDAY.matcher(said).matches()) return Optional.of(report(message, message.today().minusDays(1), message.today()
                .minusDays(1), MedicineMessages.YESTERDAY, "yesterday"));
        if (NEXT_QUERY.matcher(said).matches()) return Optional.of(next(message));
        return Optional.empty();
    }

    @Override
    public Optional<FeatureResult> about(FeatureMessage message, Medicine medicine) {
        String said = message.folded();
        if (STOCK_QUERY.matcher(said).matches()) return Optional.of(stock(message, medicine, said.contains(MedicineWords.NGAY) ? "days" : null));
        if (REPORT_WEEK.matcher(said).matches()) return Optional.of(report(message, message.today().with(DayOfWeek.MONDAY),
                message.today(), MedicineMessages.THIS_WEEK, "week"));
        if (!OTHER_QUERY.matcher(said).matches()) return general(message);
        var other = medicines.active(message.userId()).stream().filter(m -> !m.getId().equals(medicine.getId())).findFirst();
        if (other.isEmpty()) return Optional.empty();
        open(message, other.get());
        return Optional.of(FeatureResult.of(MedicineCodes.MEDICINE_QUERY)
                .say(MedicineMessages.CHANGED.formatted(MedicineView.name(other.get()), details(other.get()))));
    }

    private String details(Medicine m) {
        return MedicineView.details(m, medicines.times(m), medicines.daysLeft(m));
    }

    private void open(FeatureMessage message, Medicine m) {
        contexts.open(message.accountId(), FeatureKind.MEDICINE, "", m.getId().toString());
    }

    private FeatureResult all(FeatureMessage message, String action, String title) {
        var list = medicines.active(message.userId());
        if (list.isEmpty()) return FeatureResult.of(action).say(MedicineMessages.NONE);
        open(message, list.getLast());
        return FeatureResult.of(action).say(title + list.stream()
                .map(m -> MedicineMessages.LIST_LINE.formatted(MedicineView.name(m), details(m))).collect(Collectors.joining()));
    }

    private FeatureResult forDoctor(FeatureMessage message) {
        var result = all(message, MedicineCodes.EXPORT, MedicineMessages.FOR_DOCTOR.formatted(SpendingText.DAY.format(message.today())))
                .with(ResultFields.KIND, "medicine");
        return medicines.active(message.userId()).isEmpty() ? result : result.say(result.reply().text() + MedicineMessages.FOR_DOCTOR_END);
    }

    private FeatureResult stock(FeatureMessage message, Medicine m, String field) {
        open(message, m);
        var result = FeatureResult.of(MedicineCodes.MEDICINE_STOCK).with(ResultFields.NAME, m.getName()).with(ResultFields.FIELD, field);
        if (m.getStock() == null) return result.say(MedicineMessages.STOCK_UNKNOWN.formatted(MedicineView.name(m)));
        String days = medicines.daysLeft(m).map(MedicineMessages.LINE_DAYS_LEFT::formatted).orElse("");
        return result.say(MedicineMessages.STOCK.formatted(MedicineView.name(m), MedicineView.number(m.getStock()), m.getUnit(), days));
    }

    /** part null là cả ngày. */
    private FeatureResult part(FeatureMessage message, String part) {
        var lines = new StringBuilder();
        for (var m : medicines.active(message.userId())) for (LocalTime at : medicines.times(m))
            if (part == null || DoseTimes.partOf(at).equals(part)) lines.append(MedicineMessages.PART_LINE.formatted(VnFormat.time(at), MedicineView.name(m)));
        String title = part == null ? MedicineMessages.TODAY : MedicineConstants.PART_TITLES.get(part);
        return FeatureResult.of(MedicineCodes.MEDICINE_QUERY).with(ResultFields.PART, part == null ? null : MedicineConstants.PART_CODES.get(part))
                .say(lines.isEmpty() ? MedicineMessages.PART_NONE.formatted(title) : MedicineMessages.PART.formatted(title, lines));
    }

    private FeatureResult next(FeatureMessage message) {
        record Upcoming(Medicine medicine, LocalDateTime at) { }
        var next = medicines.active(message.userId()).stream().flatMap(m -> medicines.times(m).stream().map(t -> {
            var today = message.today().atTime(t);
            return new Upcoming(m, today.isAfter(message.now()) ? today : today.plusDays(1));
        })).min(Comparator.comparing(Upcoming::at));
        return FeatureResult.of(MedicineCodes.MEDICINE_QUERY).with(ResultFields.FIELD, "next")
                .say(next.map(n -> MedicineMessages.NEXT.formatted(MedicineView.name(n.medicine()), VnFormat.when(n.at(), message.today())))
                .orElse(MedicineMessages.NONE));
    }

    private FeatureResult report(FeatureMessage message, LocalDate from, LocalDate to, String title, String range) {
        var names = medicines.active(message.userId()).stream().collect(Collectors.toMap(Medicine::getId, Function.identity()));
        List<DoseLog> doses = medicines.doses(message.context(), from, to.plusDays(1));
        var result = FeatureResult.of(MedicineCodes.DOSE_REPORT).with(ResultFields.RANGE, range);
        if (doses.isEmpty()) return result.say(MedicineMessages.REPORT_NONE.formatted(title));
        long taken = doses.stream().filter(d -> d.getStatus() == DoseStatus.TAKEN).count();
        long due = doses.stream().filter(d -> d.getStatus() == DoseStatus.DUE).count();
        String lines = doses.stream().map(d -> line(message, names, d)).collect(Collectors.joining());
        return result.say(MedicineMessages.REPORT.formatted(title, taken, doses.size() - taken - due, due, lines));
    }

    private static String line(FeatureMessage message, Map<Long, Medicine> names, DoseLog dose) {
        var at = LocalDateTime.ofInstant(Instant.ofEpochSecond(dose.getDueAt()), message.context().user().zone());
        String status = dose.getStatus() == DoseStatus.TAKEN ? MedicineMessages.STATUS_TAKEN : dose.getStatus() == DoseStatus.DUE
                ? MedicineMessages.STATUS_DUE : MedicineMessages.STATUS_SKIPPED;
        return MedicineMessages.REPORT_LINE.formatted(VnFormat.when(at, message.today()), MedicineView.name(names.get(dose.getMedicineId())), status);
    }
}
