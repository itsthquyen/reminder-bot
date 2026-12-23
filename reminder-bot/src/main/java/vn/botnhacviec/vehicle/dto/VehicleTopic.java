package vn.botnhacviec.vehicle.dto;

import vn.botnhacviec.vehicle.domain.Vehicle;

/** Xe và việc đang nói tới. vehicle null là chưa rõ xe nào, kind rỗng là chưa rõ việc gì. */
public record VehicleTopic(Vehicle vehicle, String kind) {

    private static final String SEPARATOR = "|";

    public String encode() {
        return (vehicle == null ? "" : vehicle.getId()) + SEPARATOR + kind;
    }

    public static Long vehicleId(String value) {
        String id = value.substring(0, Math.max(0, value.indexOf(SEPARATOR)));
        return id.isEmpty() ? null : Long.valueOf(id);
    }

    public static String kind(String value) {
        return value.substring(value.indexOf(SEPARATOR) + 1);
    }
}
