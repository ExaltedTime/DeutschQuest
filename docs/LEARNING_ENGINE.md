# Adaptive learning engine (milestone M2)

Status: **built, unit-tested, and live in the game** (every answered question feeds it; the next question can be chosen by it; the menu shows a skills view). Source: `src/main/java/dev/deutschquest/learning/`
(plain Java) and `LearningGlue` (the connection to items and the player's save).

The plan says to *extend* the item-level spaced repetition instead of replacing it. The Leitner boxes still schedule individual words and exercises; the engine adds a **skill model** on top.

## Model

| Class | Role |
|---|---|
| `Skills` | The taxonomy (`category.area[.detail]`, e.g. `grammar.case.genitive`, `lexis.collocation`, `reading.comprehension`). Maps every grammar/practice **topic** and every vocabulary **category** onto it, so all existing content already feeds the model |
| `SkillState` | Per skill and player: `mastery` 0..1, `evidenceCount`, `lastSeen`, `dueAt`, schedule `step`, independent successes, delayed successes, contexts seen, up to 5 recent errors, successes/attempts per **modality** |
| `Modality` | `RECOGNITION` (choice), `PRODUCTION` (typed answer), `TRANSFER` (a new context, free production; used by M3 onwards) |
| `Attempt` | One answered task: task id, skills, difficulty 1–5, score 0..1, hints, modality, context, `uncertain`, time |
| `MasteryUpdater` | `mastery ← 0.85 × prior + 0.15 × score`. A hint-assisted answer and an uncertain judgement each count **half**. Only unassisted, reliable successes (score ≥ 0.7) count as independent. Schedule: review after **1, 3, 7, 14, 30 days** of independent success; a failure steps back two places and records the error; hints and uncertain results never advance or reset the schedule |
| `SkillState.secure()` | Mastery ≥ 0.8, **≥ 3 independent successes across ≥ 2 contexts, at least one after a delay (≥ 20 h)** |
| `DifficultyController` | Per category, the success rate of the last 20 attempts is kept between **70 % and 85 %**: above it the level goes up (more complexity, not time pressure), below it comes down; level 1–5, at least 10 attempts between changes |
| `TaskSelector` | Priority = **0.4** review urgency + **0.3** weakness + **0.2** transfer gap + **0.1** novelty. Mix of about 50 % weakness practice, 30 % interleaved review, 20 % stretch. Avoids the skills of the last picks while alternatives exist; a seeded weighted pick among the best five |
| `Dashboard` | Per category: skills seen, how many are secure, success per **modality**, evidence counts, recent mistakes, level, and a rolling trend (last 20 vs the 20 before). It states that these are tendencies and **not a CEFR certificate** |
| `LearningData` | The container; saved as one JSON string in the player's data; `fromJson` returns an empty model for unreadable input instead of failing |

## In the game

* `Quiz.finish` records an `Attempt` after every graded answer (score 1 / 0.6 for "almost" / 0, recognition vs production from the question kind, difficulty from the item's level).
* `Quiz.chooseMixed` picks the next item with `TaskSelector` when `adaptiveSelection` is on (default); with it off, selection is random as before. At most 80 random candidates are scored per pick.
* The stamp menu has **Fähigkeiten und Trends** (the dashboard).
* Not yet: weekly diagnostics with unseen content and no hints (M5), transfer tasks (M3), skills credited from free writing and speaking (M3, M5).

## Save format, migration and backup

`PlayerData` stores `learningVersion` (2) and `learning` (JSON). A save without `learning` is a version-1 save. On first load, **`LearningGlue.migrate`** turns the old per-item results into a cautious starting estimate per skill
(`(right+1)/(right+wrong+3)`, capped at 0.7, evidence capped at 10, **never secure**, due immediately so the engine re-checks it). The old deck is not touched. On server start, if
`world/data/deutschquest.dat` exists and `deutschquest.dat.bak-before-learning-model` does not, the file is copied once. Verified on a real older save (the backup file was created and the world loaded).

## Tests

23 unit tests (`src/test/java/dev/deutschquest/learning/`): the update formula, half weight for hints and uncertainty, the 1/3/7/14/30-day schedule, step-back on failure, bounded error list, the secure rule, separate modalities,
clamping, difficulty rising/falling and staying put inside the band, the 40/30/20/10 weights, the selection mix (reviews and stretch tasks appear, weak skills dominate), seeded determinism, repeat avoidance, JSON round trip,
unreadable JSON, cautious migration, the trend log, and the dashboard (separate modalities, no claimed level).
