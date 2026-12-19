# Checking the German without a native speaker

> **Since 7.3.0 the mod has no language model and no voice recording** (the Groq gateway, push-to-talk transcription, the key screen and the Prüfstand were removed). Passages below that describe them are history; the keyword rubric judges written answers, and the listening exercise is read aloud locally.

No native speaker is available to review the German in this project, so the content is cross-checked with online tools. This reduces the risk of errors; it is **not** the same as a human review, and the
plan's "100 human-reviewed samples" gate (ROADMAP) is still open. Both tools live in `tools/check/` (standard library only).

## 1. LanguageTool (grammar, spelling, agreement, punctuation)

`python3 tools/check/languagetool_check.py` sends every German text the project wrote to the public LanguageTool API (`api.languagetool.org`, `de-DE`) in batches, respecting its limits (20 requests/min, 75,000 characters/min,
20,000 characters per request), and caches answers (`tools/check/.cache`, git-ignored) so a re-run only asks about changed text. A list of Minecraft and mod words keeps game names from being reported as typos.

What is checked: story entries (text, question, rule, long answers), quest letters (contracts and vanilla quests), grammar sentences (the gap filled with the right answer), practice texts and prompts, vocabulary example sentences,
structure books. 512,516 characters in 7,300 segments, 36 requests.

First run: **1,426 raw matches**, almost all noise:

| Raw matches | What they are |
|---|---|
| 751 `UPPERCASE_SENTENCE_START`, 63 `GROSSSCHREIBUNG_WOERTLICHER_REDE`, 33 `SUBJUNKTION_KOMMA_2`, 22+ `DE_AGREEMENT*` | Fragments checked on their own: answer options ("Dass es eigene Gefahren hat."), rule snippets ("Passiv Präsens: …"), single words in a list. Not errors |
| 406 `GERMAN_SPELLER_RULE` (265 distinct words) | Mod and creature names (Lunarianer, Cincinnasit, Zanit, Wraptor, …), English words in the bilingual rule line of the structure books, grammar jargon (`-keit`, `ge-`, `neutrum`) |
| 57 `DE_CASE` | Item names written with capital adjectives ("Die Mechanische Presse"), which is how the mods name them |
| ~40 style hints | Repeated sentence openings in lists of example sentences |

Real findings, all fixed: a coined word that does not exist ("Annäherer" → "jeden, der sich nähert"); a space before a full stop in a grammar prompt ("____ ." ); "ein Jahrmillionen altes Stück" → "ein Millionen Jahre altes Stück";
"danebenschlägt" → "ins Leere geschlagen hat"; "vom Beruf leben" → "von seiner Arbeit leben"; a calendar date whose weekday was wrong for the current year (12 March is not a Tuesday in 2026; now 10 March); stray spaces before commas in
rule texts ("wer … , wer …"). Seven real problems in half a million characters is a low rate, which is reassuring but also what a text written by one author and one model would be expected to show: **systematic**
habits (a shared idiom, a register choice) are not what these tools find.

Findings that were checked and deliberately left alone: official law wording ("auf Grund", "ein den Schutz eines anderen bezweckendes Gesetz" are the BGB's own); idioms ("das ist mir Wurst"); LanguageTool false positives
("behaupten das erfahrene Angler", "ein lautes Kollern", "Grüner Tee" at a sentence start, "Das Wissen, dass …").

## 2. Second opinion from language models (Groq; the script was removed in 7.3.0)

`GROQ_API_KEY=… python3 tools/check/model_review.py` gives batches of ten quiz entries (text, question, options, marked answer) to three models in parallel (`openai/gpt-oss-120b`, `openai/gpt-oss-20b`, `qwen/qwen3.8-27b`) with
strict JSON output and asks only for **definite** problems of four kinds: `language`, `answer_wrong` (the marked option is not supported by the text), `ambiguous` (another option is also defensible), `answer_not_in_text`.
The entries are passed as data, not instructions. It costs about 1,900 tokens per ten entries, so a full pass over 871 entries is about 165,000 tokens.

**Calibration** (so the tool is not trusted blindly): six synthetic entries with planted faults. All three models flagged the wrong answer key and the grammar errors ("Trotz dem …", "die … lebt"); only one flagged an ambiguous
option (the marked answer "Brot und Käse" when "Brot" alone is also defensible). Expect good recall for blatant errors and weak recall for subtle ambiguity.

**Result on the real content** (804 story entries and 67 reading and everyday-situation entries): 34 flags, of which most were not problems (the model wrote "korrekt, keine Änderung nötig", or objected to the mods' capitalised item names).
Real improvements made: awkward or wrong phrasing in five questions and texts ("Was warten in den oberen Stockwerken?" → "Wer wartet …?", "bezeichnet die Entschuldigung" → "die Ausrede", "um sich zu fortzupflanzen" →
"um sich fortzupflanzen", "nimmt einem Lebensraum Baumaterial" → "nimmt dem Lebensraum Baumaterial weg", "einem ungeschützt verwehrt blieben" → "einem sonst verwehrt blieben", a Venus text and a vague
"Was bleibt jede Erklärung …?" question), one correct-but-inferred answer made explicit in the text (Tide, "weil der Anfang geschafft scheint"), a verb mood made consistent (Mine Cells: "wartete … als wartete sie"), and one
everyday-situation sentence ("Wir suchen für eine Woche einen Urlaub am Meer …"). Two batches that failed with an API error were run again and came back clean. No story entry had a wrong answer key.

## What this does not establish

* **Register and naturalness.** The tools judge correctness, not whether a text sounds like a native writer, and not whether C1 texts are idiomatic.
* **Subtle ambiguity.** The model reviewers rarely notice that a distractor is also defensible.
* **Shared blind spots.** The content was written by a model; two of the three reviewers are from related model families. An error that all of them tolerate stays.
* **The vocabulary data** (4,200 words) comes from dictionaries and was cross-checked against Wiktionary (see `CONTENT.md`); the example sentences of `dictionary.tsv` are Tatoeba's and were not rewritten.
* **Grammar exercise items** were checked for sentence grammar only through the filled-in prompts; whether each distractor is *definitely* wrong is not verified.

Re-run both tools after changing content. A human reader with good German remains the right final reviewer; the lists above show where to look first.

## Budget note

Checking, calibration, re-runs and the API tests used about 195,000 tokens of the Groq allowance today, spread over three models. The game itself will use far less (see the pacing in `LLM_GATEWAY.md`).

Language-check note: LanguageTool flags "Wie viele Stück" (DE_AGREEMENT); Stück is an invariant measure word, so this is a false positive.
