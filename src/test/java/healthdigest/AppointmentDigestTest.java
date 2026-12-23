package healthdigest;

import java.time.LocalDate;
import java.util.List;

public final class AppointmentDigestTest {
    public static void main(String[] args) {
        LocalDate monday = LocalDate.of(2026, 10, 19);
        var input = List.of(
                new AppointmentDigest.Appointment("A17", monday, "cardiology", true),
                new AppointmentDigest.Appointment("B04", monday.plusDays(2), "oncology", false),
                new AppointmentDigest.Appointment("C29", monday.plusDays(7), "pediatrics", true));
        var result = new AppointmentDigest().forWeek("clinic-ops", input, monday);
        if (result.appointments().size() != 1 || !result.appointments().get(0).patientId().equals("patient-64039")) {
            throw new AssertionError("only confirmed appointments inside the week should be anonymized into the digest");
        }
        System.out.println("appointment safety decision passed");
    }
}
