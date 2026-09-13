# Regression Test Rationale

Why each test exists, what it expects, and the assurance it provides. All tests run under the
`test` Spring profile, which swaps `OpenAiSttService` for `MockSttService` (fixed 10 input / 5
output token result, no network call) so the suite is fast, free, and deterministic.

## Functional correctness

**`Assignment1ApplicationTests#rootPageServesSuccessfully`**
Hits `GET /` and expects `200 OK` with a non-blank body.
Assurance: the static web page is actually served, satisfying the Web Page Specification's
requirement that a page exist at `http://localhost:8080/`.

**`TranscribeControllerTest#transcribeReturnsTextAndIncrementsStats`**
Uploads a fake audio file to `/api/v1/speech/transcribe`, expects `200` with non-empty
transcript text, then confirms `/api/v1/global/stats` reflects the mock's token usage.
Assurance: the audio-in/text-out contract works end-to-end through the real Spring MVC
dispatch path, and stats bookkeeping is wired to the transcription flow, not just unit-tested
in isolation.

**`TranscribeControllerErrorHandlingTest#upstreamFailureIsTranslatedToClientSafeError`**
Injects a stub `SttService` that throws the same exception shape OpenAI returns on a real
quota error, and expects the controller to translate it into a `502` `ErrorResponse` that
quotes OpenAI's own error type/message (never a raw 500 or leaked stack trace).
Assurance: users see actionable, client-safe errors instead of an opaque failure, and stats
are not incremented on a failed call (`stats.inputTokens()` still `0`).

**`GlobalExceptionHandlerTest#unhandledExceptionProducesSpecCompliantErrorResponse`**
Forces a generic unhandled exception through `GlobalExceptionHandler` and asserts the response
matches `assignment1api.yaml`'s `ErrorResponse` schema exactly: `500`, all five required fields
populated (`message` included), and `path` set to the failing endpoint.
Assurance: every documented endpoint's `500` case — not just the happy paths — is machine-testable
to spec, which matters because TITAN grades exact-schema compliance.

**`AdminControllerTest#uptimeReturnsExpectedShape`**
Confirms `/api/v1/admin/uptime` returns the three required fields with non-null values.
Assurance: the uptime contract matches the YAML spec byte-for-byte on field names.

**`AdminControllerTest#secondShutdownCallWhileInProgressIsRejected`**
First shutdown call expects `202`; an immediate second call expects `409` with the
spec's exact error body; also asserts the real termination trigger (`NoOpShutdownExecutor`
under test) fired exactly once.
Assurance: shutdown is idempotent-safe — a duplicate or accidental second call can't trigger a
second termination sequence or silently succeed.

**`StatsControllerTest#statsStartAtZero`**
Confirms a fresh server reports zero token usage.
Assurance: counters are scoped to server lifetime as the spec requires ("since UTC server
start"), not carried over from some other state.

**`ServerLifecycleServiceTest#onlyOneConcurrentShutdownRequestIsAccepted`**
Two threads race `tryBeginShutdown()` simultaneously; expects exactly one acceptance.
Assurance: this is the actual concurrency primitive (an `AtomicBoolean` compare-and-set) proven
race-free at the unit level, isolated from HTTP/Spring MVC noise.

**`OpenAiSttServiceIntegrationTest`**
Calls the real `https://api.openai.com/v1/audio/transcriptions` endpoint with a real sample
WAV file. Skipped automatically when no funded `OPENAI_API_KEY` is present in the environment
(e.g. local dev machines) so the suite still runs green everywhere; it only executes for real
on TITAN or when a key is exported locally.
Assurance: when it does run, it proves the actual OpenAI response shape (`usage.input_tokens`,
`usage.output_tokens`) matches what `OpenAiSttService` parses — not just an assumption from
OpenAI's docs.

## Logging

**`TranscribeControllerTest#transcribeLogsRequestAndOutcomeWithoutLeakingAudioOrKey`**
Captures real log output (via Spring Boot's `OutputCaptureExtension`) around a transcription
call and asserts both a "request received" and a "succeeded" log line are present, while
`OPENAI_API_KEY`/`Bearer ` never appear anywhere in the captured output.
Assurance: the logging strategy isn't just narrated in comments — it's exercised by a real
test, and the assignment's hard security requirement ("must not leak [the API key]... by...
having them in code or logs") is checked automatically on every test run, not just by
inspection.

## Concurrency (`ConcurrencyRegressionTest`)

Both tests run against a real embedded Tomcat instance (`@SpringBootTest(webEnvironment =
RANDOM_PORT)`) with real HTTP clients on real threads — not mocked calls — because thread-pool
exhaustion, connection limits, and race windows only show up under genuine concurrent load.

**`handlesTwoHundredPlusConcurrentBlockingRequests`**
Fires 250 real concurrent blocking GET requests at `/api/v1/global/stats` (all released from a
starting gate simultaneously via `CountDownLatch`) and expects zero failures and completion
within 10 seconds.
Assurance: directly satisfies the non-functional spec requirement ("> 200 concurrent blocking
HTTP requests") and the HD load-test requirement — proven, not assumed from "virtual threads
should handle this."

**`concurrentTranscribeCallsProduceExactStatsCounts`**
Fires 100 concurrent transcription requests and asserts the final token counters equal exactly
`100 × (10, 5)` — not "close to," exactly.
Assurance: this is the race-condition regression test. If `StatsService`'s counters were plain
`long` fields instead of `AtomicLong`, this test would flake under load with lost updates; using
`AtomicLong` makes it deterministic every run.
