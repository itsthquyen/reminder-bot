package vn.botnhacviec.vehicle.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.user.repository.AppUserRepository;
import vn.botnhacviec.vehicle.constants.VehicleConstants;
import vn.botnhacviec.vehicle.constants.VehicleMessages;
import vn.botnhacviec.vehicle.domain.ServiceLog;
import vn.botnhacviec.vehicle.domain.Vehicle;
import vn.botnhacviec.vehicle.domain.VehiclePlan;
import vn.botnhacviec.vehicle.dto.VehicleTopic;
import vn.botnhacviec.vehicle.repository.ServiceLogRepository;
import vn.botnhacviec.vehicle.repository.VehiclePlanRepository;
import vn.botnhacviec.vehicle.repository.VehicleRepository;
import vn.botnhacviec.vehicle.service.VehicleBookService;
import vn.botnhacviec.vehicle.utils.VehicleView;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

@Service
public class VehicleBookServiceImpl implements VehicleBookService {

    private final VehicleRepository vehicles;
    private final VehiclePlanRepository plans;
    private final ServiceLogRepository logs;
    private final UserNotificationService notifications;
    private final AppUserRepository users;
    private final TimeProvider time;

    public VehicleBookServiceImpl(VehicleRepository vehicles, VehiclePlanRepository plans, ServiceLogRepository logs, UserNotificationService notifications,
                                  AppUserRepository users, TimeProvider time) {
        this.vehicles = vehicles;
        this.plans = plans;
        this.logs = logs;
        this.notifications = notifications;
        this.users = users;
        this.time = time;
    }

    @Override
    public List<Vehicle> all(long userId) {
        return vehicles.findByUserIdOrderById(userId);
    }

    @Override
    public Optional<Vehicle> find(long userId, long id) {
        return vehicles.findById(id).filter(v -> v.getUserId() == userId);
    }

    @Override
    @Transactional
    public Optional<Vehicle> open(long userId, String name) {
        var known = all(userId);
        String wanted = ChatLanguage.fold(name);
        var same = known.stream().filter(v -> ChatLanguage.fold(v.getName()).equals(wanted)).findFirst();
        if (same.isPresent()) return same;
        return known.size() >= VehicleConstants.MAX_VEHICLES ? Optional.empty() : Optional.of(vehicles.save(new Vehicle(userId, name)));
    }

    @Override
    @Transactional
    public Vehicle change(Vehicle vehicle, Consumer<Vehicle> change) {
        change.accept(vehicle);
        return vehicles.save(vehicle);
    }

    @Override
    @Transactional
    public void remove(Vehicle vehicle) {
        vehicles.delete(vehicle);
    }

    @Override
    @Transactional
    public void done(Vehicle vehicle, String kind, LocalDate day, Integer km) {
        logs.save(new ServiceLog(vehicle.getId(), kind, day, km));
        if (km != null) change(vehicle, v -> v.drive(km, day));
        changePlan(vehicle, kind, false, p -> {
            p.setLastOn(day);
            p.setLastKm(km != null ? km : vehicle.estimate(day));
            p.setWarnedFor(null);
        });
    }

    @Override
    public Optional<VehiclePlan> plan(Vehicle vehicle, String kind) {
        return plans.findFirstByVehicleIdAndKind(vehicle.getId(), kind);
    }

    @Override
    public List<VehiclePlan> plans(Vehicle vehicle) {
        return plans.findByVehicleIdOrderById(vehicle.getId());
    }

    @Override
    @Transactional
    public VehiclePlan changePlan(Vehicle vehicle, String kind, boolean papers, Consumer<VehiclePlan> change) {
        var plan = plan(vehicle, kind).orElseGet(() -> new VehiclePlan(vehicle.getId(), kind, papers));
        change.accept(plan);
        return plans.save(plan);
    }

    @Override
    @Transactional
    public void changeLastLog(Vehicle vehicle, Consumer<ServiceLog> change) {
        logs.findFirstByVehicleIdOrderByIdDesc(vehicle.getId()).ifPresent(log -> {
            change.accept(log);
            logs.save(log);
        });
    }

    @Override
    public List<ServiceLog> logs(Vehicle vehicle) {
        return logs.findByVehicleIdOrderByDoneOnDescIdDesc(vehicle.getId());
    }

    @Override
    @Transactional
    public int sendDue() {
        int sent = 0;
        for (var vehicle : vehicles.findAll()) {
            LocalDateTime now = users.findById(vehicle.getUserId()).map(u -> time.nowIn(u.zone())).orElse(null);
            if (now == null || now.toLocalTime().isBefore(VehicleConstants.NOTIFY_FROM) || now.toLocalTime().isAfter(VehicleConstants.NOTIFY_UNTIL)) continue;
            LocalDate today = now.toLocalDate();
            for (var plan : plans(vehicle)) if (plan.isPapers() ? paper(vehicle, plan, today) : service(vehicle, plan, today)) sent++;
            if (askOdometer(vehicle, today)) sent++;
        }
        return sent;
    }

    private boolean paper(Vehicle vehicle, VehiclePlan plan, LocalDate today) {
        long left = plan.getDueOn() == null ? -1 : ChronoUnit.DAYS.between(today, plan.getDueOn());
        if (left < 0) return false;
        // Mốc gần nhất đã tới; bot tắt vài ngày thì vẫn nhắc bù một lần
        var reached = plan.warnDays().stream().filter(d -> left <= d).min(Integer::compare);
        String key = reached.map(d -> plan.getDueOn() + ":" + d).orElse(null);
        if (key == null || key.equals(plan.getWarnedFor())) return false;
        plan.setWarnedFor(key);
        plans.save(plan);
        return notifications.send(vehicle.getUserId(),
                OutgoingMessage.of(VehicleMessages.NOTIFY_PAPER.formatted(VehicleView.capital(plan.getKind()), vehicle.getName(), left,
                VehicleView.DAY.format(plan.getDueOn()))), FeatureKind.VEHICLE, "", new VehicleTopic(vehicle, plan.getKind()).encode());
    }

    private boolean service(Vehicle vehicle, VehiclePlan plan, LocalDate today) {
        Integer km = vehicle.estimate(today);
        boolean byKm = plan.nextKm() != null && km != null && km >= plan.nextKm() - VehicleConstants.NEAR_KM;
        boolean byDay = plan.nextOn() != null && !today.isBefore(plan.nextOn().minusDays(plan.warnDays().getFirst()));
        String key = plan.nextKm() + ":" + plan.nextOn();
        if (!byKm && !byDay || key.equals(plan.getWarnedFor())) return false;
        plan.setWarnedFor(key);
        plans.save(plan);
        return notifications.send(vehicle.getUserId(),
                OutgoingMessage.of(VehicleMessages.NOTIFY_SERVICE.formatted(plan.getKind(), vehicle.getName(), VehicleView.next(plan),
                plan.getKind())), FeatureKind.VEHICLE, "", new VehicleTopic(vehicle, plan.getKind()).encode());
    }

    private boolean askOdometer(Vehicle vehicle, LocalDate today) {
        if (!vehicle.isAskMonthly() || vehicle.getLastAskedOn() != null && vehicle.getLastAskedOn().isAfter(today.minusMonths(1))) return false;
        change(vehicle, v -> v.setLastAskedOn(today));
        return notifications.send(vehicle.getUserId(),
                OutgoingMessage.of(VehicleMessages.NOTIFY_ODOMETER.formatted(VehicleView.capital(vehicle.getName()))), FeatureKind.VEHICLE,
                "", new VehicleTopic(vehicle, "").encode());
    }
}
