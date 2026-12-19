# Roadmap: from vocabulary quizzes to a German-language RPG

> **Since 7.3.0 the mod has no language model and no voice recording** (the Groq gateway, push-to-talk transcription, the key screen and the Prüfstand were removed). Passages below that describe them are history; the keyword rubric judges written answers, and the listening exercise is read aloud locally.

Source: the *DeutschQuest Development Plan* (PDF, 1 December 2026; milestones M0–M6, Groq integration, adaptive learning, B2/C1 progression, content-mod interoperability). This file tracks how far
the repository has got and records the decisions made while reading the plan. The plan itself is a planning document; its numbers are starting values.

## Decisions taken with the author

| Question | Decision |
|---|---|
| Scope of this round | **Everything, M0–M6**, built in order and staged |
| Conflicts between the plan and earlier decisions (monsters "can be capped", "no popup on every teleport", gentler failure, a *village* council) | **Current behaviour wins.** Uncapped tutoring monsters, Waystones need a right answer, punishments stay. The plan applies to the new LLM and scenario features only. (The council scenario will be re-skinned; villagers were dropped from the design.) |
| API key and data | The author has a Groq key and agrees to sending answers and scenario text to Groq. The key is read from `GROQ_API_KEY` / an owner-only file on the server and is never shipped. Everything is built and tested against a fake provider first; real calls only through `LiveGroqTest` |
| Voice | **Speaking and listening** are in scope. Operating system: **Windows**. Local German text-to-speech will use the Windows speech APIs (SAPI / `System.Speech`, or the OneCore voices when a German voice is installed, e.g. Microsoft Hedda or Katja); availability of a German voice has to be checked at runtime and a visible fallback (subtitles only) is required. Speech input records the microphone with `javax.sound.sampled` and sends a bounded clip to Groq Whisper after an explicit opt-in |
| No native speaker | The German content is checked with **online tools** instead (LanguageTool's public API for grammar, spelling and agreement; a second opinion from a Groq model on flagged items; Wiktionary/DWDS for word-level claims). This lowers the risk but is **not** a replacement for a human reader; the plan's 100-sample gate stays open |
| API use | Used **sparingly**: the day's allowance is spread so that it is used up after about **five hours of play** (`PlayPacer`); only free-writing style tasks call the model |

## Status

| Milestone | Status | Notes |
|---|---|---|
| **M0 Baseline** | partly done | The jar builds from a fresh clone; the loader (Forge 47.4.29), version and hooks are documented (`ARCHITECTURE.md`); an older save loads and is backed up. **Not verified:** GUI, combat and death behaviour in a graphical client (no client in the build environment). The test world is backed up by the migration backup |
| **M1 Groq gateway** | **done, tested** | `docs/LLM_GATEWAY.md`. Async HTTP, configuration, secret handling, quota ledger, fake provider, schema validation, graceful offline mode, 429 and timeout tests; 46 unit tests; a live test against all three models |
| **M2 Learning engine** | **done, live in game** | `docs/LEARNING_ENGINE.md`. Versioned skill model, migration with backup, spaced retrieval, dashboard, difficulty controller; existing content stays playable; 23 unit tests |
| **M3 First C1 quest** | **done; client screen untested** | `docs/SCENARIOS.md`. *Der Rat der Grenzstadt* end to end: facts, decisions, writing screen, two-dimensional rubric (language and reasoning, each 0–4), bounded rewards, transfer attempts in the learning model, deterministic state machine, offline fallback. Verified on a real server with the real API (strong, thin and injection answers). The multi-line writing screen and the lectern click have not been seen in a graphical client |
| **M4 Content adapters** | done (2.8.0) | FTB Quests language objectives, registry-based item contexts, exploration and storage scenarios; optional mods absent/present tests |
| **M5 Audio and diagnostics** | done in code (2.9.0), **audio untested on Windows**; unseen weekly diagnostics not done | Opt-in push-to-talk, Groq transcription (`whisper-large-v3-turbo`), **local** German TTS (Groq has none), unseen weekly diagnostics, progress export |
| **M6 Expansion** | partly done (2.10.0): data packs, validator, two more domains. Not done: accessibility settings, multilingual UI, performance tuning, a human review of the new German text |

## Open questions

1. ~~Operating system~~ answered: Windows. Still to check on the author's machine: whether a German Windows voice is installed (Settings > Time & language > Speech).
2. **Which model should score free writing?** The plan says to benchmark `gpt-oss-120b`, `gpt-oss-20b` and `qwen3.8-27b` on a German test set. The pipeline works with all three; choosing needs the plan's 100 human-reviewed samples
   (see below). Until then the default will be `openai/gpt-oss-20b` (fastest, cheapest), switchable.
3. **The 100 German samples.** The plan's acceptance gate (≥ 95 % acceptance of valid answers before model feedback may give bonus XP) needs reviewed samples. With no native speaker available, they will be cross-checked with the online tools above, and the gate is reported as *tool-checked*, not *human-reviewed*.
4. **Quota per player:** the Groq allowance belongs to the account, not a player. On a server with several players the ledger is shared; should there be a per-player share?
5. **Reward bounds:** which bonus-XP size and which items may a scenario give? (Proposed: LLM feedback gives only bounded XP and clues, never items; server-checked objectives give the real rewards.)

## Principles carried over from the plan

* One excellent C1 quest before many shallow generated quizzes.
* The LLM supplements the offline mechanics; it never replaces them, never decides rewards, never costs a life, inventory or quest when it fails.
* No paid fallback; a visible budget and service status in the stamp menu (planned in M3).
* Speech-to-text measures recognised language, not pronunciation; text mode always stays fully functional.

## Ideas to pick up later (roguelite)

* **Mod structures come back one mod at a time** (decision of the author, 4.5.0): the missions are the 33 structures of vanilla Minecraft only, because the danger of the mod structures was all over the place. The old mod mission pool is still in the code (`Missions.MOD_MISSIONS`, off); the way back is one mod at a time, each with its own table in `config/deutschquest/threats.json` (what lurks there, which effects, which creature is the hunt target) and its own tier, tried in the arena (`/deutsch rogue probe <structure>`) before it is offered. Creatures and effects of other mods can be named in the table by id, so no code is needed for that part.
* **More companions** (4.5.0 has wolves from camp tier 3: one, two and three at tiers 3, 4 and 5, bought at the kennel, lost for good if they die on an expedition): other tamed creatures and creatures of other mods (the author's example was Archie from Archie's Dinosaurs) can follow the same way: `Companions` has the bring-along and the count-after, a second kind only needs its own kennel card and its own tag. Open: whether a companion should take a loadout slot, and how a mod's creature is kept from wandering off at structures.
* **A wave director and encounters that happen over time** (4.6.0 has the toolkit: abilities, summoners, wild groups at the start; not built: creatures that arrive in waves while you are in the structure, a "something follows you out" timer, or danger that grows the longer you stay). The pieces are there (`Abilities` already runs per creature; a director would be one more handler that places `Threats.create` creatures by the clock or by what the player has done). Needs the author's decisions: how long a mission should take, and whether lingering should be punished.
* **Other mods' creatures in the Nether and End arenas, and other dimensions** (4.6.0 has three arenas: overworld, Nether, End). A structure of a mod that belongs to another dimension (the Twilight Forest, the Aether, a mod's own Nether) would need an arena of that kind (a datapack dimension with the generator `deutschquest:arena` and that dimension's type); `Dims.ARENAS` and `Dims.arenaOf` are where one is added.
* **A better mission design** than "a random structure with a chest in it": the author wants to decide, structure by structure, what each one becomes. The threat table (4.5.0) is the first step: each structure has its own guards, effects and hunt target; still open is what the objective itself is.
