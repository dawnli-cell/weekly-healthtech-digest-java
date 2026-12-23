package healthdigest;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public final class AppointmentDigest {
    public record Appointment(String patientId, LocalDate date, String department, boolean confirmed) {}
    public record Digest(String audience, List<Appointment> appointments) {}

    public Digest forWeek(String audience, List<Appointment> appointments, LocalDate weekStart) {
        Objects.requireNonNull(audience);
        LocalDate weekEnd = weekStart.plusDays(6);
        List<Appointment> safe = appointments.stream()
                .filter(a -> a.confirmed() && !a.date().isBefore(weekStart) && !a.date().isAfter(weekEnd))
                .map(a -> new Appointment("patient-" + a.patientId().hashCode(), a.date(), a.department(), true))
                .toList();
        return new Digest(audience, safe);
    }

    public static LocalDate monday(LocalDate date) {
        return date.minusDays(date.getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue());
    }
}
