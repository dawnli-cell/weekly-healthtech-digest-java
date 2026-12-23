package healthdigest;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

public final class WeeklyDigestService {
    private final AppointmentDigest digest;
    private final InfraiClient infrai;
    private final String taskUrl;

    public WeeklyDigestService(AppointmentDigest digest, InfraiClient infrai, String taskUrl) {
        this.digest = digest;
        this.infrai = infrai;
        this.taskUrl = taskUrl;
    }

    public AppointmentDigest.Digest preview(String audience, List<AppointmentDigest.Appointment> appointments, LocalDate weekStart) {
        return digest.forWeek(audience, appointments, weekStart);
    }

    public String schedule() throws IOException, InterruptedException {
        // The reusable call-site idiom is InfraiClient.createCron.
        return infrai.createCron("0 8 * * 1", taskUrl);
    }

    public static void main(String[] args) throws Exception {
        WeeklyDigestService service = new WeeklyDigestService(
                new AppointmentDigest(), InfraiClient.fromEnvironment(),
                System.getenv().getOrDefault("DIGEST_TASK_URL", "https://example.org/health-digest/weekly"));
        System.out.println(service.schedule());
    }
}
