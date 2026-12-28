package vn.botnhacviec.vehicle.utils;

import vn.botnhacviec.vehicle.constants.VehicleMessages;
import vn.botnhacviec.vehicle.domain.Vehicle;
import vn.botnhacviec.vehicle.domain.VehiclePlan;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

/** Lời văn của sổ xe. */
public final class VehicleView {

    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private VehicleView() {
    }

    /** 12000 → 12.000 */
    public static String km(int value) {
        return "%,d".formatted(Math.abs(value)).replace(',', '.');
    }

    public static String capital(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    public static String days(List<Integer> days) {
        return days.stream().map(VehicleMessages.DAYS::formatted).collect(Collectors.joining(VehicleMessages.AND));
    }

    /** Rỗng nếu chưa đặt mốc. */
    public static String next(VehiclePlan plan) {
        Integer km = plan.nextKm();
        LocalDate day = plan.nextOn();
        if (km != null && day != null) return VehicleMessages.PLAN_BOTH.formatted(km(km), DAY.format(day));
        return km != null ? VehicleMessages.PLAN_KM.formatted(km(km)) : day != null ? VehicleMessages.PLAN_MONTHS.formatted(DAY.format(day)) : "";
    }

    public static String describe(Vehicle vehicle, VehiclePlan plan, LocalDate today) {
        String kind = capital(plan.getKind());
        if (plan.isPapers()) return plan.getDueOn().isBefore(today)
                ? VehicleMessages.QUERY_PAPER_OVER.formatted(kind, vehicle.getName(), DAY.format(plan.getDueOn()))
                : VehicleMessages.QUERY_PAPER.formatted(kind, vehicle.getName(), ChronoUnit.DAYS.between(today, plan.getDueOn()), DAY.format(plan.getDueOn()));
        String last = plan.getLastOn() == null ? "?" : DAY.format(plan.getLastOn());
        String at = plan.getLastKm() == null ? "" : VehicleMessages.AT_KM.formatted(km(plan.getLastKm()));
        String next = next(plan);
        if (next.isEmpty()) return VehicleMessages.QUERY_NO_PLAN.formatted(kind, vehicle.getName(), last, at);
        Integer now = vehicle.estimate(today);
        String left = plan.nextKm() == null || now == null ? ""
                : (plan.nextKm() >= now ? VehicleMessages.QUERY_LEFT : VehicleMessages.QUERY_OVER).formatted(km(plan.nextKm() - now));
        return VehicleMessages.QUERY_SERVICE.formatted(kind, vehicle.getName(), last, at, next, left);
    }
}
