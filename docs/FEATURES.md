# Features

This document describes what DeutschQuest does in game. For the numbers behind each knob see [CONFIGURATION.md](CONFIGURATION.md); for how it is built see
[ARCHITECTURE.md](ARCHITECTURE.md).

Contents: [Question screen](#the-question-screen) · [Questions inside normal play](#questions-inside-normal-play) · [Moments](#moments-of-a-playthrough) ·
[Minigames and bonus questions](#minigames-and-bonus-questions) · [Consequences](#consequences) · 
[Learning system](#the-learning-system) · [Question types and difficulty](#question-types-and-difficulty) · [Story entries](#story-entries-fundstücke) ·
[Structures](#structures-and-books) · [Scenarios](#scenarios-long-tasks) · [Quests](#quests) · [Client extras](#client-extras) · [Progress gates](#progress-gates)

## The question screen

Every graded question and every menu is shown in one client screen (`QuestionScreen`):

* Answer buttons (1 to 5, also keys **1**–**9**) or a text box with *Antworten*; *Hinweis* (hint) for typed questions. There is no skip: an open question must be answered.
* The game is **paused** while it is open (single-player: the integrated server stops ticking, exactly like the Esc menu). **Esc does not close it.**
* Real-time minigames keep their own timers (see below).
* Without the mod on the client, or on a dedicated server whose players do not have it, the same question appears in chat with clickable numbered buttons
  (`/deutsch wahl N`, `/deutsch pick N`) and typed answers go into chat (start a message with `!` for normal chat while a question is open).

## Questions inside normal play

| Where | Trigger | Right | Almost | Wrong |
|---|---|---|---|---|
| **Loot chests** (dungeons, strongholds, bastions, shipwrecks, …) | Opening a chest that has a loot table. Chests you placed have none and stay normal. Sneaking with an item in hand (placing a block against the chest) does not ask; sneaking empty-handed still opens it and asks, so sneaking is not a way round the question. | Full loot and a bonus | – | About half the loot and a tutoring monster |
| **Villagers and wandering traders** | Opening the trade window (once per merchant per ten minutes) | Ten minutes of Hero of the Village | Five minutes of a small one | Normal prices and a tutoring monster |
| **Fishing** | A fish bites | Reel it in, 40 % chance of an extra treasure roll | Reel it in normally | The fish escapes (sometimes junk instead) |
| **Waystones** (needs Waystones + Balm) | Choosing a waystone or using a warp item; discovering a new waystone | The trip is free (no XP, no cooldown); new waystone: 15 XP | No trip | No trip and a tutoring monster |
| **Village lecterns** | Right-clicking a lectern with an empty hand | 20 XP and 4–8 lapis | 8 XP | – |
| **Crops and ores** | A bonus question after harvesting or mining (chance and cooldown are configurable) | The drop is doubled | – | – |
| **Bed** | Going to sleep at night | You may sleep | – | You cannot sleep until you answer the riddle |

Notes:

* Questions that come from a world event (chest, trade, …) are *callback questions*: they cannot be hinted.
* Creative and spectator players are never asked.

## Moments of a playthrough

| Moment | What happens |
|---|---|
| **Boss fights** | Any hostile mob with at least `bossHealth` max health (default 100; vanilla or modded): a question at two thirds and again at one third of its health. Right = you recover and the boss is dazed; wrong = reinforcements (a tutoring monster). |
| **Near death** (two hearts or less) | An *emergency call* scenario question. Right = regeneration and absorption. Cooldown `emergencyCooldownSeconds` (default 15 minutes). |
| **Dimension change** | A border-control question on arrival. Right = a minute of head start (fire resistance in the Nether, slow falling in the End, speed and night vision elsewhere, also in modded dimensions). Wrong = a tutoring monster. |
| **Waking up** | A weather report that matches the real weather (clear / rain / thunder / snow), then a comprehension question. Right = 12 XP and three minutes of speed. |

## Minigames and bonus questions

Since 3.9.0 only one minigame pops up by itself (every 7 to 14 minutes, `minigameMinMinutes`, `minigameMaxMinutes`), because the two real-time ones do not fit while you are busy with something else:

* **Satzbau** (pops up): put the pieces of a real sentence into order. It is shown on a centred screen and **the game is paused** while it is open, with no time limit (in the chat fallback, for players without the mod on the client, it keeps a 75 second limit).
* **Artikel-Tore** (a place): coloured gates (der = blue, die = red, das = green) appear; run through the one with the right article. Played at the **Torhalle**, a walled courtyard with three arches. Talk to the Torwärter and choose *Artikel-Tore spielen*.
* **Wortjagd** (a place): chickens carry words as name tags; kill the one that matches the English meaning. Played at the **Jagdhof**, a fenced pen with a barn. Talk to the Hühnerhirtin and choose *Wortjagd spielen*.
* **Siegesrede:** killing a boss starts a victory-speech minigame.
* Finding a new modded item can ask about the German name of that item (*discovery question*).

Artikel-Tore and Wortjagd are real-time and keep running while their screen is open. Operators can still start any of the three anywhere with `/deutsch minispiel [tor|jagd|satz]`.

## The bestiary (Bestiarium)

The notebook has a **Bestiarium** chapter on its cover. Every living creature of every installed mod is in it, found by reading the game's registries (`Bestiary`), so modded creatures need no list: the reference pack gives 404 creatures from 16 mods. Like in Terraria the entries fill in as you play:

* **Seen** (in sight within 24 blocks, or hit): name (the German word with article if the vocabulary has it, otherwise the game's own name), kind (Monster, Tier, Wassertier, Boss, ...), the mod, and the written description if there is one (149 hand-written texts in `bestiary.tsv`, vanilla mobs and creatures of a dozen mods: description, habitat, tip). Unseen creatures show as `???`.
* **Defeated:** health points (and hearts), damage, armour, speed, size, how often you defeated it, the tip, and the **loot actually seen dropping** (not read from a loot table, so it is right for every mod). Creatures without a hand-written text get a generated line with their values.
* A word list at the bottom of every entry (`die Lebenspunkte = health points`, `die Beute = loot`, the creature's own word) makes reading the bestiary practice.

A new entry only shows a line in the action bar; nothing is asked and the game is never paused. The chapter list, per-mod pages and entry pages are sent in the same packet as the story chapters (`~b`, `~b:<modid>` as the chapter id). Not available to players without the mod on the client (no chat fallback). Progress is saved with the player (`beastSeen`, `beastKills`, `beastDrops`). Test aid: `/dqbestiary` (with `-Ddq.test=true`).

## Consequences

**Tutoring monsters (Nachhilfe-Monster).** A wrong answer to a normal quiz question, a chest, a Waystones or haggling question, a boss riddle, a
portal question or a story entry summons a hostile mob 2 to 10 blocks from you. It wears the word you missed as a glowing name tag. Killing it
shows the word again and gives 8 XP. It is an ordinary monster otherwise: it does not time out, is not removed when another question is answered wrong, stays when you leave and is still there (and still counts as a tutor) after a restart. There is **no cap** on how many can be waiting.

* The pool is discovered at server start: every hostile ground mob of every installed mod, sorted into mild / medium / strong tiers by max health
  (`punishMaxHealth` caps it; creepers, bosses, flyers, water mobs, explosive or very strong mobs and the `punishBlocklist` are excluded).
  Consecutive wrong answers escalate the tier (1st: mild, 2nd: medium, 3rd and later: strong on level *hart*).
* On Peaceful, or if no standing spot is found, you get a short Slowness + Weakness instead.
* Per player (`/deutsch strafe`, or menu > Einstellungen): `aus`, `mild`, `normal` (default), `hart`. Not applied to bonus questions, minigames or the sleep riddle.

**Other consequences:** half loot from a chest, no waystone trip, a fish that escapes, normal merchant prices, no sleep.

## Daily goal

* **Daily goal:** reaching it (default 20 correct answers a day) gives 30 minutes of Haste and Luck; streaks of days give diamonds.
* **Dying is normal.** The mod does not touch death: no ghost, no lock, no revive tokens. (Until 3.0.2 a death without a token needed a finished real task; that and the task list, focus sessions and strict mode were removed in 3.1.0.)

The menu (key **K**, or right-click the stamp) is the only thing players need.

## The learning system

* **A calm start** (since 3.6.0, `Calm`). Things that are already true when you arrive (advancements a mod grants at once, your biome and dimension, the starting kit) never become story entries in that session. Questions nobody asked for (story entries, "new find", the periodic word) wait five minutes in a new character and 90 seconds when you return, then come at most every 90 seconds. Questions you start yourself and the near-death and boss moments are not delayed.
* **Structure guard** (since 3.6.0). Structures from different mods that would grow into each other are cancelled, the rarer kind staying; see INTEGRATIONS.md.
* **Progress follows you into new worlds** (since 3.2.0). Cards, the skill model, asked-about mod names, totals and study preferences are kept in `config/deutschquest/profile/<uuid>.json` and merged into any world of the same game folder on login. Scenarios, stories and visited structures stay with their world. The stamp menu's data deletion also deletes the profile; `crossWorldProfile: false` turns the feature off.

* **Spaced repetition** with six Leitner boxes. Intervals in minutes: box 2 = 10, box 3 = 60, box 4 = 1 day, box 5 = 3 days, box 6 = 7 days. A correct answer
  moves a card up one box; a wrong answer moves it back to box 1. "Almost" (hint used, one typo, forgotten article) does not promote.
* **Study range:** B2 to C1 by default (menu > Einstellungen: B2 to C1, B2 only, C1 only; `/deutsch niveau a b` for operators).
* **Discovery.** Words join your deck the first time you meet the item, block, mob or biome; the German name appears in item tooltips. Words from other
  levels are shown as labels but not added to the deck.
* There are no level exams in this version. `DeutschQuestEvents.EXAM_PASSED` exists in the API but nothing fires it yet (see DESIGN_NOTES).
* **Word of the day** and the daily goal appear in the greeting.

## Question types and difficulty

Vocabulary kinds: `MC_TO_DE`, `MC_TO_EN`, `ARTICLE`, `TYPE_TO_DE`, `TYPE_TO_EN`, `CLOZE`. Grammar kinds: `G_MC` (choice), `G_TYPE` (typed).
Practice topics (all in the study deck): *artikel* and other grammar topics, *szenario* (45 everyday situations), *text* (reading comprehension in real formats),
*gesetz* (gap-fills from the real BGB and Grundgesetz), *umformung* (rewrite a sentence), *fehler* (error correction), *synonym* (synonyms and opposites),
and *chronik* (the story entries).

**Hard questions** (default; per player; menu > Einstellungen > Fragen):

1. **Read, then answer.** For choice questions that come with a passage (story entries, structure texts, reading comprehension) the passage is shown
   alone first with a *Weiter zur Frage* button. When you press it the passage disappears and only the question and options remain.
2. **No length or wording tells.** An audit of the 804 story-entry questions showed the right answer was the longest option 86 % of the time (chance
   with five options is 20 %). Short wrong options are replaced by answers of related questions of the same topic that share words with the passage, so
   there are five options and the right one is the longest roughly one time in five.
3. **Better word distractors.** Vocabulary choices have five options of the same word class, with the same article for nouns, similar length and level.
4. **Typed sooner.** Words reach typed forms one box earlier, and the three-way *der/die/das* question is replaced by typing the whole word with its article.

Switching to *normal* restores four options, visible passages and the article question.

## Story entries (Fundstücke)

Short German texts (B2 to C1) tied to events: killing a mob, obtaining an item, entering a dimension, biome or structure, earning an advancement, or coming
within 14 blocks of an animal. Each entry opens the question screen with the text, a comprehension question and a reward (`xp:`, `item:`, `effect:`).
Every find goes into the **notebook** (a button against the inventory panel, placed where it touches no other widget (setting `notebookButton`), or the K menu: one chapter per mod, text, answer and grammar note on an open book) so you can read it again; without the mod on the client it is a written book per mod instead. It and joins the review deck (topic *chronik*).

* ~930 entries: ~90 for structures (24 vanilla kinds and the 3 own ruins, several stories each), the rest for 42 content mods. A mod's entries are loaded only if the mod is installed.
* Structure entries fire only when you stand in, or within about four blocks of, one of the structure's pieces (the game's padded bounding box is not used).
* **Every new structure tells a new story.** Each structure kind has several entries; each *new* structure you enter (remembered per structure, not per kind) shows one you have not read yet, chosen at random. The tenth village is not a repeat of the first.

## Structures and books

* **Nine sites, six layouts each** generate in the overworld; each site teaches one grammar focus and belongs to one scenario (table in [INHABITANTS.md](INHABITANTS.md) and the changelog, data in `foci.json`): Lesehalle (connectors), Ratshaus (nominal style), Wortturm (subjunctive I), Wetterstation (subjunctive II), Bergstation (tenses), Karawanserei (assumptions), Sprachbrunnen (prepositions), Kornspeicher (passive), Lagerhaus (relative clauses). Every layout has a lectern with a book about one aspect of the focus, loot, signs, candles and lanterns, and **people who live there**. The lectern and the people offer *Schwerpunkt erklären* and a round of five exercises of the focus.
* **Books in vanilla chests.** A global loot modifier adds a written book "Fundstück: …" (the structure's text plus a *Merksatz* page) with
  `structureBookChance` (default 35 %) to the chests of villages, mineshafts, strongholds, pyramids, temples, outposts, mansions, shipwrecks, ruined portals, igloos,
  bastions, nether fortresses, end cities, ancient cities, buried treasure, ocean ruins and trail-ruin archaeology. No new item is added.

## Scenarios (long tasks)

Longer C1 tasks with stages (read or listen, decide, write, an event, a resolution). Start them by talking to the inhabitants of the ruins (see [INHABITANTS.md](INHABITANTS.md)), from K > *Szenarien* (which says who offers each), at the lectern in the Lesehalle (*Der Rat der Grenzstadt*) or with the stamp on a chest (*Der Lagerbericht*, built from what is really in the chest).
Written answers are judged by an LLM when `llmEnabled` is on and a Groq key exists, otherwise by a deterministic offline rubric (half XP, never a punishment). The API budget is paced so it lasts about five hours of play.
Shipped: Rat der Grenzstadt, Lagerbericht, Funkspruch and Wetterbericht (listening), Ernteplan, Expedition ins Gebirge, Marktstreit, Die verschwundene Karawane, Bauantrag. Your own scenarios: see [SCENARIOS.md](SCENARIOS.md). Voice: see [VOICE.md](VOICE.md).

## Adaptive learning

Every answer updates a per-skill model (mastery, evidence, review after 1/3/7/14/30 days); question selection mixes urgent reviews, weak skills and new material, aiming at a 70–85 % success rate. K > *Fähigkeiten und Trends* shows it. Details: [LEARNING_ENGINE.md](LEARNING_ENGINE.md).
K > Einstellungen > *Meine Lerndaten* exports or deletes the skill model and scenario progress.

## Quests

With FTB Quests installed the mod writes nine own chapters into `config/ftbquests/quests` and, since 3.5.0, a chapter for each supported mod you have installed (about 36 more, in sidebar groups; see [QUESTBOOK.md](QUESTBOOK.md) and [INTEGRATIONS.md](INTEGRATIONS.md)). The nine own chapters:

1. Ankommen (13 vanilla) 2. Alltag und Genuss (14) 3. Natur und Landschaft (14) 4. Abenteuer und Gefahr (16) 5. Tiefe und Geheimnis (12)
6. Feuer, Himmel und Ende (13) 7. Werkstatt und Wissen (14) 8. Worte und Taten (9: scenarios and secured skills, via the mod's advancements) 9. Die neun Orte (19: the nine sites, their focus practice and their scenarios, and *Alle neun Schwerpunkte*). Every quest has its own icon and every chapter a pixel-art backdrop.

The vanilla tree has a single root ("Brot für das Erntedankfest") and every quest can be reached in vanilla Minecraft, ending with the Ender Dragon and elytra.
For every supported mod you install, its own chapter (or a group chapter with other small mods) appears on the next start: hand-written work orders, a quest for each advancement, one for every structure and one for every biome of the mod. Work orders are short German letters from a member
of the *Akademie der Erkenntnis*; the other quests are short German descriptions of the place or the achievement.

## Client extras

* **German tooltips:** every item with a known word gets its German name (gender-coloured article, English meaning) in its tooltip (key **H** toggles).
* **Crosshair label:** the German name of the block or mob you look at (key **G** toggles). Off by default when Jade is installed.
* **Menu key:** **K**.
* **Jade:** the German name is added to Jade's block and mob tooltip.

## Progress gates

Gates lock parts of the game (blocks, mobs, dimensions, item-on-block actions; modded ids too) until the player has done the real work they require today:
focus minutes, the daily goal, or minigame wins. (An older design also had level exams; they are not part of this version.) Gates are data driven (`gates/*.json`, see [CONTENT.md](CONTENT.md)); none ship enabled.
