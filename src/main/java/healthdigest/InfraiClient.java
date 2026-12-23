package healthdigest;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Small REST boundary for the one Infrai call used by this example. */
public final class InfraiClient {
    private static final String CREATE_PATH = "/v1/cron/create";
    private final HttpClient http;
    private final String apiKey;
    private final String baseUrl;

    public InfraiClient(HttpClient http, String apiKey, String baseUrl) {
        this.http = http;
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
    }

    public static InfraiClient fromEnvironment() {
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("INFRAI_API_KEY must be set");
        }
        return new InfraiClient(HttpClient.newHttpClient(), key, "https://api.infrai.cc");
    }

    public String createCron(String cronExpression, String taskUrl) throws IOException, InterruptedException {
        String body = "{\"cron_expr\":\"" + json(cronExpression) + "\",\"task\":\"" + json(taskUrl) + "\"}";
        int attempt = 0;
        while (true) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + CREATE_PATH))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .header("Idempotency-Key", "weekly-health-digest")
                    .method("POST", HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            if (!envelope.contains("\"ok\":true")) {
                throw new IllegalStateException("Infrai rejected cron registration: " + errorText(envelope));
            }
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return envelope;
            }
            if (response.statusCode() == 429 && attempt < 3) {
                long retryAfter = response.headers().firstValue("Retry-After").map(Long::parseLong).orElse(1L << attempt);
                Thread.sleep(Math.min(retryAfter, 16) * 1000L);
                attempt++;
                continue;
            }
            throw new IOException("Infrai transport response: HTTP " + response.statusCode());
        }
    }

    private static String json(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String errorText(String envelope) {
        int start = envelope.indexOf("\"error\"");
        return start >= 0 ? envelope.substring(start, Math.min(envelope.length(), start + 180)) : "request rejected";
    }
}
