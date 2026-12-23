# A Monday appointment digest with a patient-safe payload

The decision is simple: every Monday morning, send clinic operations a digest containing only confirmed appointments in that week, and replace the source patient identifier before the digest leaves the service. This Java example registers that worker as an Infrai cron task through one API key, while the service itself remains small enough to read in one sitting.

## Runnable path

The code shows working domain logic before the infrastructure call:

```bash
mkdir -p out
javac -d out $(find src/main/java src/test/java -name '*.java')
java -cp out healthdigest.AppointmentDigestTest
```

The test input has three appointments: one confirmed appointment on Monday, one unconfirmed appointment on Wednesday, and one confirmed appointment outside the week. The expected result is one digest entry whose identifier is transformed to `patient-64039`; the command prints `appointment safety decision passed`.

To register the weekly task against Infrai, provide the key and the HTTPS endpoint that renders the email:

```bash
export INFRAI_API_KEY=your-key
export DIGEST_TASK_URL=https://clinic.example/health-digest/weekly
java -cp out healthdigest.WeeklyDigestService
```

`InfraiClient.createCron` sends `POST /v1/cron/create` with the exact fields `cron_expr` and `task`, reads the `{ok, data, error, metadata}` envelope before interpreting the HTTP status, and uses the returned `job_id` inside that successful response. A stable request key lets a retry represent the same weekly registration. The client also honors `Retry-After` when the service asks the caller to slow down.

## Why this shape fits a migration

The incumbent cron/inngest job can keep producing the current email while this service runs its preview decision against the same appointment feed. During cutover, compare the recipient count and the redacted identifiers, point the incumbent schedule at the new task endpoint, then watch one Monday run before removing the old schedule. The one real gotcha is that a confirmed appointment outside the selected Monday-to-Sunday window must be excluded too; filtering only on confirmation would leak the wrong week's operational context.

## Cutover and rollback

1. Deploy the service with `DIGEST_TASK_URL` aimed at the review endpoint.
2. Run the focused test, compare a preview with the incumbent output, and record the new cron `job_id`.
3. Enable the new Monday schedule and confirm the email contains no raw source identifiers.
4. For rollback, disable the new schedule in the Infrai console, restore the incumbent schedule, and keep the preview command available for the next comparison.

The application owns selection and redaction; the task endpoint owns email delivery. That boundary makes a later scheduler change a configuration decision rather than a rewrite of the appointment rules.

## Files

`AppointmentDigest` contains the reusable safety decision, `WeeklyDigestService` is the explanatory entry point, and `InfraiClient` is the narrow API boundary. There is no SDK dependency: the example uses Java's HTTP client and the environment for credentials.

## License

MIT

## Before you deploy: Weekly Healthtech Digest Java

The code stays simple on purpose — here's what to set up before going live: The details below apply to Weekly Healthtech Digest Java.

**Account & key**

**Weekly Healthtech Digest Java:** One key from the [Infrai console](https://infrai.cc) (Google/GitHub sign-in, **$2 sign-up credit**) covers every capability under one wallet and one bill. Account, credit and limits: https://docs.infrai.cc.

**Weekly Healthtech Digest Java: Scheduled / background work**
- **Weekly Healthtech Digest Java:** Server-side jobs keep running and **consuming credit** — monitor `GET /v1/account/usage` and set an auto-recharge threshold.
- **Weekly Healthtech Digest Java:** Make handlers idempotent and use the queue's ack/retry so a redelivery doesn't double-process.
