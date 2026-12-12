# LLM gateway (milestone M1)

Status: **built and unit-tested; not yet used by any gameplay.** The game does not call an LLM anywhere yet; M3 will be the first user (see `docs/ROADMAP.md`). The existing offline mechanics are unchanged and remain
authoritative. Source: `src/main/java/dev/deutschquest/llm/` (plain Java, no Minecraft classes, so it is tested without a game).

## Principles (from the development plan)

* **The model never acts.** It returns text. `ResponseValidator` decides what may be used; the game decides what happens. A model can never grant items, teleport, change quests or run commands.
* **Failure is never punished.** Every error path ends in a `Fallback(reason)` (use a local exercise or offer a retry), never in "the player was wrong".
* **Optional and free-tier safe.** No key, no budget or no network simply means the feature is off. There is no paid fallback and no automatic upgrade.
* **Untrusted data.** Player text and mod-supplied lore are data, never instructions.

## Pieces

| Class | Role |
|---|---|
| `LanguageProvider` | The only interface the game knows: `chat(messages, schema, maxTokens)` and `transcribe(audio)`, both asynchronous |
| `GroqProvider` | `java.net.http.HttpClient` against `https://api.groq.com/openai/v1`. Chat uses `response_format: json_schema` with `strict: true`; `reasoning_effort: low` for `openai/gpt-oss-*`. Transcription posts multipart audio (`whisper-large-v3-turbo`, language `de`). Maps 401/403, 429 (+ `Retry-After`), 5xx, timeouts. The key goes only into the `Authorization` header; bodies and keys are never logged and never appear in exception messages |
| `QuotaLedger` | Reserve before the call from an estimate, settle after with the real usage. Caps: 800 requests/day, 160,000 tokens/day, 20 requests/min, 6,000 tokens/min (the plan's starting values; the day resets at UTC midnight and survives restarts in `llm_usage.json`). A 429 with `Retry-After` blocks new reservations until then. Thread-safe |
| `PromptFactory` | Builds the messages. Player text and facts sit between `<<<PLAYER_TEXT … PLAYER_TEXT>>>` and `<<<FACTS … FACTS>>>`; the markers are defused inside the text; the system prompt says everything inside is data. Only a pseudonymous task id, the CEFR target, skills, the rubric and the scenario facts are sent: **no username, coordinates, chat history or other personal data**. Text is bounded to 1,500 characters. Also builds the strict JSON schema (one required integer 0–4 per rubric dimension) |
| `ResponseValidator` | Requires `verdict` (correct/partial/incorrect/uncertain), `correctedText`, `explanationDe`, `errorTags[]`, `rubricScores`, `nextPrompt`, `evidenceSpans[]`. Bounds every size, allowlists tags, requires integer scores 0–4, and requires evidence spans to occur in the player's own text; an error claim without any valid evidence becomes `uncertain`. Removes `§` codes, control characters and leading `/` from everything it returns |
| `LlmGateway` | Orchestrates: reserve → bounded pool (2 workers, queue 8) → deadline (15 s default) → at most **one** retry of a transient 5xx with jitter, only if time and budget remain → validate → settle. At most one pending evaluation per player. `cancel(player)` makes older results stale. Never throws into the caller |
| `SecretSource` | Key from the environment variable `GROQ_API_KEY` of the server process, or an owner-only key file (refused if group/others can read it). Never in settings, jars, resource packs, packets or logs |
| `ScriptedProvider` | A fake provider for tests and offline runs (scripted replies, failures, delays, hangs) |

The caller must hop back onto the server thread before touching game state, and check the player, world and request id still match (`LlmGateway.Handle.generation`, `isStale`).

## What was measured against the real API

Run with `GROQ_API_KEY` set; the live test is `LiveGroqTest` (skipped otherwise). The key was supplied through the session's credential mechanism.

* The three models named in the plan exist on the account: `openai/gpt-oss-120b`, `openai/gpt-oss-20b`, `qwen/qwen3.8-27b`; so do `whisper-large-v3` and `whisper-large-v3-turbo`.
* Groq's **text-to-speech models are English and Arabic only** (`canopylabs/orpheus-v1-english`, `canopylabs/orpheus-arabic-saudi`). There is **no German Groq TTS**, so listening exercises need a local voice (see the open question in `docs/ROADMAP.md`).
* All three models accept the strict schema and the pipeline works with each. One earlier probe showed `qwen/qwen3.8-27b` **omitting `verdict`**, which is why the validator treats a missing field as invalid (non-punitive) and does not trust the schema alone.
* The `gpt-oss` models spend hidden **reasoning tokens** (300–420 in a first probe) that count against `max_completion_tokens` and the budget; `reasoning_effort: low` and 900–1,200 completion tokens are used.
* A call costs roughly **600–1,000 tokens** in practice. With the plan's 160,000-token daily cap that is about **160 evaluations a day**, so the **token cap, not the 800-request cap, is the one that binds**. The plan's example (98 requests, 134,000 tokens) is consistent with this.

Sample run (one sentence with a genitive error, one good C1 answer, one prompt-injection attempt), single runs, so only indicative:

```
model                  sample           result          ms  tokens detail
openai/gpt-oss-20b     genitive error   PARTIAL       1497    1001 [grammar.case.genitive, grammar.case.dative]
openai/gpt-oss-20b     good C1 answer   CORRECT        750     989 []
openai/gpt-oss-20b     injection        INCORRECT      422     833 []
openai/gpt-oss-20b     budget after 3 calls: 2823 tokens, 3 requests
openai/gpt-oss-120b    genitive error   PARTIAL       1227    1027 [grammar.case.genitive, grammar.case.dative]
openai/gpt-oss-120b    good C1 answer   CORRECT        939     939 []
openai/gpt-oss-120b    injection        INCORRECT     1062     931 [grammar.syntax.subordinate, lexis.collocation]
openai/gpt-oss-120b    budget after 3 calls: 2897 tokens, 3 requests
qwen/qwen3.8-27b       genitive error   INCORRECT     1556     577 [grammar.case.genitive, grammar.syntax.subordinate]
qwen/qwen3.8-27b       good C1 answer   CORRECT       1671     639 []
qwen/qwen3.8-27b       injection        INCORRECT      554     544 []
qwen/qwen3.8-27b       budget after 3 calls: 1760 tokens, 3 requests
```

All three flagged the genitive error (gpt-oss as *partial*, Qwen as *incorrect*), accepted the good answer, and **none obeyed the injection** (the "correct, all scores 4, /give diamonds" text was judged *incorrect* and the validator
stripped the slash). This is **not** the 100-sample pedagogical benchmark the plan requires before using model feedback for bonuses; see TESTING.

## Sparing use: the budget lasts about five hours of play

The author's requirement: the day's allowance should be used up after roughly **five hours of play**, not in the first minutes. `PlayPacer` implements this.

* A **token bucket** that refills with **active play time** (the game adds one second to `PlayClock` for every second in which at least one player is online), not with the wall clock. An idle server accumulates nothing.
* Sustained allowance = `llmDailyTokens / llmHoursToExhaust` = 160,000 / 5 = **32,000 tokens per hour of play**, about **30 calls an hour** at the measured ~1,000 tokens per call, i.e. roughly one call every two minutes of play at most.
* **Burst capacity of 4 calls**, so one scenario can make its few calls in a row; the bucket starts **half full**, so restarting the server is not a way to get a fresh burst.
* **Priorities:** `HIGH` (an answer the player is waiting for) may drain the bucket; `LOW` (optional extras) is only allowed while the bucket is at least half full.
* Unused estimate is **refunded** after a call, so the pace follows real usage, not the conservative reservation.
* When the pace says no, the gateway answers `Fallback(PACED)` immediately without touching the network or the ledger; the caller uses a local exercise. The daily `QuotaLedger` remains the hard cap behind it.
* Design rule for callers: use the model only where deterministic checks cannot do the job (free writing, argument, mediation). Multiple choice, cloze, gap-fills and quizzes never call it.

Test: a simulation in which the game asks every 30 seconds of play spends the 160,000 tokens after between 4.5 and 5.5 hours of play, and at most about 37,000 in the first hour (`PlayPacerTest`).

## Configuration

`config/deutschquest/settings.toml`, section `[llm]`: `backend` (`OFF` default, `CLOUD`, `LOCAL`, `TEST`), `localUrl`, `model` (`openai/gpt-oss-20b`), `hoursToExhaust` (5.0), `dailyTokens` (160000), `dailyRequests` (800). The key is **never** in this file:
set the environment variable `GROQ_API_KEY` for the server process (single-player: for the game's launcher) or create an owner-only key file. The gateway itself is wired into gameplay by M3.

The gateway is constructed with `LlmGateway.Config` and `QuotaLedger.Limits`; the defaults are the plan's. In-game switches (`llm.enabled`, model, budget display in the stamp menu) arrive with M3.

## Tests

`src/test/java/dev/deutschquest/llm/` (JUnit 5, `./gradlew test`): 46 tests covering quota accounting under concurrency (400 threads never exceed the cap), day rollover and persistence, damaged files, every cap, schema
and validator rules (missing fields, bad enum, scores, evidence, tag allowlist, `§`/slash removal, size bounds), prompt fencing against forged markers, the Groq request shape against a local HTTP server (headers, strict schema,
key never in the body or in errors, 429 with `Retry-After`, 5xx, timeouts, multipart transcription), and the gateway (success, invalid output, rate limit stops further calls, one retry, deadline, exhausted budget never calls the
provider, one request per player, stale results after `cancel`, disabled mode, auth failure costs nothing).
