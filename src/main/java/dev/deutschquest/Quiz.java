package dev.deutschquest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Collectors;

import dev.deutschquest.Answers.Verdict;
import dev.deutschquest.PlayerData.Card;
import dev.deutschquest.api.DeutschQuestEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

/**
 * Quiz engine: picks vocabulary and grammar (spaced repetition inside the player's study range),
 * asks questions, checks answers, hands out rewards and runs the level exams.
 */
public final class Quiz {
    public enum Kind { MC_TO_DE, MC_TO_EN, ARTICLE, TYPE_TO_DE, TYPE_TO_EN, CLOZE, G_MC, G_TYPE }

    public static final class Question {
        Kind kind;
        dev.deutschquest.Item item;
        Word word;
        GrammarItem gram;
        final List<String> options = new ArrayList<>();
        int correct = -1;
        boolean hinted;
        boolean fresh;
        boolean hard;
        /** Hard mode: the passage is shown alone first; the question follows without it. */
        boolean reading;
        boolean readOnceDone;
        /** One-shot questions (minigames, bonus questions) report their result here instead of showing buttons. */
        java.util.function.Consumer<Verdict> callback;
        /** Optional first line explaining why the question appears (chest, trade ...). */
        Component intro;

        boolean isChoice() {
            return kind == Kind.MC_TO_DE || kind == Kind.MC_TO_EN || kind == Kind.ARTICLE || kind == Kind.G_MC;
        }
    }

    private static final Map<UUID, Question> PENDING = new HashMap<>();
    /** {questions remaining, right, total} */
    private static final Map<UUID, int[]> ROUNDS = new HashMap<>();
    private static final Map<UUID, Integer> COMBO = new HashMap<>();
    private static final Map<UUID, String> CATEGORY = new HashMap<>();
    private static final Map<UUID, String> LAST_ITEM = new HashMap<>();
    private static final Random RNG = new Random();

    private Quiz() {}

    /** An open question, or an answer screen the player has not closed yet: nothing else may start meanwhile. */
    public static boolean hasPending(UUID id) {
        return PENDING.containsKey(id) || Net.resultOpen(id);
    }

    /** Only a real open question (typed chat counts as the answer to it). */
    public static boolean asked(UUID id) {
        return PENDING.containsKey(id);
    }

    public static void forget(UUID id) {
        PENDING.remove(id);
        ROUNDS.remove(id);
        COMBO.remove(id);
        CATEGORY.remove(id);
        LAST_ITEM.remove(id);
    }

    // ================================================================== asking

    /** Starts a round of {@code n} questions in a row. */
    public static void startRound(ServerPlayer p, int n, String category) {
        ROUNDS.put(p.getUUID(), new int[] {n, 0, 0});
        CATEGORY.put(p.getUUID(), category);
        if (!next(p, category)) {
            ROUNDS.remove(p.getUUID());
        }
    }

    /** Sends the next question; false if there is nothing to ask. */
    public static boolean next(ServerPlayer p, String category) {
        UUID id = p.getUUID();
        PlayerData d = DeutschQuest.data(p);
        dev.deutschquest.Item it = pickItem(d, category, LAST_ITEM.get(id));
        if (it == null) {
            p.sendSystemMessage(Msg.bi("Nichts zu üben in dieser Auswahl. Mit /deutsch niveau kannst du den Bereich erweitern.",
                    "Nothing to practice here. /deutsch niveau widens the range.", ChatFormatting.YELLOW));
            return false;
        }
        boolean fresh = !d.cards.containsKey(it.id());
        Card c = d.card(it);
        if (fresh) {
            d.todayNew++;
        }
        Question q = build(d, it, c.box, fresh);
        PENDING.put(id, q);
        LAST_ITEM.put(id, it.id());
        CATEGORY.put(id, category);
        send(p, d, q, c);
        return true;
    }

    private static dev.deutschquest.Item pickItem(PlayerData d, String category, String lastId) {
        long now = System.currentTimeMillis();
        boolean explicit = category != null && !category.isEmpty();
        List<dev.deutschquest.Item> inDeck = d.cards.entrySet().stream()
                .sorted(Comparator.comparingLong(e -> e.getValue().due))
                .map(e -> Catalog.get(e.getKey()))
                .filter(it -> it != null && Catalog.matches(it, category))
                .collect(Collectors.toList());
        List<dev.deutschquest.Item> due = inDeck.stream().filter(it -> d.cards.get(it.id()).due <= now).collect(Collectors.toList());
        if (!due.isEmpty()) {
            return chooseMixed(d, due, d.grammarShare, lastId, true);
        }
        List<dev.deutschquest.Item> fresh = Catalog.all().stream()
                .filter(it -> !d.cards.containsKey(it.id()) && Catalog.matches(it, category) && (explicit || Levels.inRange(d, it)))
                .collect(Collectors.toList());
        if (!fresh.isEmpty()) {
            return chooseMixed(d, fresh, d.grammarShare, lastId, false);
        }
        return inDeck.isEmpty() ? null : inDeck.get(0); // practice mode: soonest-due card
    }

    private static dev.deutschquest.Item chooseMixed(PlayerData d, List<dev.deutschquest.Item> list, int grammarShare, String lastId, boolean sorted) {
        List<dev.deutschquest.Item> gram = list.stream().filter(i -> i instanceof GrammarItem).collect(Collectors.toList());
        List<dev.deutschquest.Item> voc = list.stream().filter(i -> i instanceof Word).collect(Collectors.toList());
        List<dev.deutschquest.Item> from;
        if (gram.isEmpty()) {
            from = voc;
        } else if (voc.isEmpty()) {
            from = gram;
        } else {
            from = RNG.nextInt(100) < grammarShare ? gram : voc;
        }
        List<dev.deutschquest.Item> candidates = sorted ? new ArrayList<>(from.subList(0, Math.min(5, from.size()))) : new ArrayList<>(from);
        if (candidates.size() > 1) {
            candidates.removeIf(i -> i.id().equals(lastId));
        }
        return LearningGlue.choose(d, candidates, System.currentTimeMillis());
    }

    static Question build(PlayerData d, dev.deutschquest.Item it, int box, boolean fresh) {
        Question q = new Question();
        q.item = it;
        q.fresh = fresh;
        q.hard = d.hardQuestions;
        // The rule everywhere: the first time an item is asked it is a multiple choice; every later time it is typed, also after a wrong answer
        // (the correct form was shown then). Exercises that cannot be typed (choice-only grammar items) stay multiple choice.
        if (it instanceof GrammarItem g) {
            q.gram = g;
            boolean mc = g.choiceOnly() || (g.hasOptions() && fresh);
            q.kind = mc ? Kind.G_MC : Kind.G_TYPE;
            if (mc) {
                List<String> opts = new ArrayList<>(g.options());
                if (q.hard) {
                    padOptions(g, opts);
                }
                Collections.shuffle(opts, RNG);
                q.options.addAll(opts);
                q.correct = q.options.indexOf(g.firstAnswer());
            }
            return q;
        }
        Word w = (Word) it;
        q.word = w;
        List<Kind> pool = new ArrayList<>();
        if (fresh) {
            pool.add(Kind.MC_TO_DE);
            pool.add(Kind.MC_TO_EN);
        } else {
            pool.add(Kind.TYPE_TO_DE); // for a noun this includes the article
            if (box >= 3) {
                pool.add(Kind.TYPE_TO_EN);
            }
            if (w.hasExample()) {
                pool.add(Kind.CLOZE);
            }
        }
        q.kind = pool.get(RNG.nextInt(pool.size()));
        switch (q.kind) {
            case MC_TO_DE -> {
                List<String> opts = distractors(w, q.hard ? 4 : 3).stream().map(Word::full).collect(Collectors.toList());
                opts.add(w.full());
                fillOptions(q, opts, w.full());
            }
            case MC_TO_EN -> {
                List<String> opts = distractors(w, q.hard ? 4 : 3).stream().map(Word::primaryEn).collect(Collectors.toList());
                opts.add(w.primaryEn());
                fillOptions(q, opts, w.primaryEn());
            }
            case ARTICLE -> {
                q.options.add("der");
                q.options.add("die");
                q.options.add("das");
                q.correct = q.options.indexOf(w.article());
            }
            default -> { }
        }
        return q;
    }

    /**
     * Distractors that give nothing away: same word class, the same article for nouns, a similar length and level.
     */
    private static List<Word> distractors(Word w, int n) {
        List<Word> sibs = Vocab.siblings(w);
        java.util.function.Predicate<Word> similar = o -> !sibs.contains(o) && o != w
                && o.isNoun() == w.isNoun()
                && (!w.isNoun() || o.article().equals(w.article()))
                && Math.abs(o.de().length() - w.de().length()) <= 3
                && Math.abs(o.primaryEn().length() - w.primaryEn().length()) <= 6;
        List<Word> pool = Vocab.inCategory(w.category()).stream()
                .filter(o -> similar.test(o) && o.levelIndex() >= w.levelIndex() - 1 && o.levelIndex() <= w.levelIndex() + 1)
                .collect(Collectors.toList());
        if (pool.size() < n) { // widen: any category, same word class and article
            pool = Vocab.ALL.stream().filter(o -> similar.test(o) && Math.abs(o.levelIndex() - w.levelIndex()) <= 1).collect(Collectors.toList());
        }
        if (pool.size() < n) {
            pool = Vocab.ALL.stream().filter(o -> !sibs.contains(o) && o != w).collect(Collectors.toList());
        }
        Collections.shuffle(pool, RNG);
        return new ArrayList<>(pool.subList(0, n));
    }

    private static Map<String, List<GrammarItem>> choiceByTopic;

    /** Hard mode: sentence-like choices get up to five options; the extra ones are right answers of other questions of the same kind and similar length. */
    private static void padOptions(GrammarItem g, List<String> opts) {
        int avg = opts.stream().mapToInt(String::length).sum() / Math.max(1, opts.size());
        if (avg < 14 || opts.size() >= 5) {
            return; // short form choices (der/die/das, verb forms) stay as written
        }
        if (choiceByTopic == null) {
            Map<String, List<GrammarItem>> m = new HashMap<>();
            for (dev.deutschquest.Item it : Catalog.all()) {
                if (it instanceof GrammarItem gi && gi.hasOptions() && gi.choiceOnly()) {
                    m.computeIfAbsent(gi.topic(), k -> new ArrayList<>()).add(gi);
                }
            }
            choiceByTopic = m;
        }
        String right = g.firstAnswer();
        int target = right.length();
        List<String> cands = new ArrayList<>();
        for (GrammarItem o : choiceByTopic.getOrDefault(g.topic(), List.of())) {
            String a = o.firstAnswer();
            if (o.id().equals(g.id()) || opts.contains(a) || g.answers().contains(a) || g.context().contains(a)) {
                continue;
            }
            if (a.length() >= target * 0.8 && a.length() <= target * 1.5) {
                cands.add(a);
            }
        }
        // prefer candidates that sound like they belong to this passage: they share words with it, which makes them tempting
        String hay = (g.context() + " " + g.prompt()).toLowerCase();
        Collections.shuffle(cands, RNG);
        cands.sort((a, b) -> Integer.compare(sharedWords(b, hay), sharedWords(a, hay)));
        // wrong answers that are much shorter than the right one are a giveaway: swap them for matched ones
        List<String> shortWrong = new ArrayList<>();
        for (String o : opts) {
            if (!o.equals(right) && o.length() < target * 0.7) {
                shortWrong.add(o);
            }
        }
        int keepAtLeast = 1;
        int removable = Math.max(0, (opts.size() - 1) - keepAtLeast); // wrong options minus the ones we keep
        for (String o : shortWrong) {
            if (removable > 0 && cands.size() >= (5 - (opts.size() - 1))) {
                opts.remove(o);
                removable--;
            }
        }
        for (String c : cands) {
            if (opts.size() >= 5) {
                break;
            }
            opts.add(c);
        }
    }

    private static int sharedWords(String candidate, String hay) {
        int n = 0;
        for (String w : candidate.toLowerCase().split("[^\\p{L}]+")) {
            if (w.length() >= 5 && hay.contains(w)) {
                n++;
            }
        }
        return n;
    }

    private static void fillOptions(Question q, List<String> options, String correct) {
        List<String> distinct = options.stream().distinct().collect(Collectors.toList());
        Collections.shuffle(distinct, RNG);
        q.options.addAll(distinct);
        q.correct = q.options.indexOf(correct);
    }

    // ================================================================== one-shot questions (minigames, bonus questions)

    /** Picks a random study item (inside the player's range), optionally only words. */
    public static dev.deutschquest.Item randomItem(PlayerData d, boolean wordsOnly, java.util.function.Predicate<Word> filter) {
        List<dev.deutschquest.Item> pool = Catalog.all().stream()
                .filter(i -> Levels.inRange(d, i) && (!wordsOnly || i instanceof Word)
                        && (filter == null || !(i instanceof Word w) || filter.test(w)))
                .collect(Collectors.toList());
        if (pool.isEmpty()) {
            pool = Catalog.all().stream().filter(i -> !wordsOnly || i instanceof Word).collect(Collectors.toList());
        }
        return pool.get(RNG.nextInt(pool.size()));
    }

    /**
     * Asks one question and reports the result to {@code callback}. {@code typed} = the player must type the answer.
     * Returns false if the player already has an open question.
     */
    public static boolean ask(ServerPlayer p, dev.deutschquest.Item it, boolean typed, java.util.function.Consumer<Verdict> callback) {
        return ask(p, it, typed, null, callback);
    }

    public static boolean ask(ServerPlayer p, dev.deutschquest.Item it, boolean typed, Component intro, java.util.function.Consumer<Verdict> callback) {
        if (hasPending(p.getUUID())) {
            return false;
        }
        PlayerData d = DeutschQuest.data(p);
        boolean fresh = !d.cards.containsKey(it.id());
        Card c = d.card(it);
        Question q = build(d, it, c.box, fresh); // `typed` is no longer needed: first time multiple choice, afterwards typed
        q.callback = callback;
        q.intro = intro;
        PENDING.put(p.getUUID(), q);
        send(p, d, q, c);
        return true;
    }

    /** Drops the open question without grading (timeouts). */
    public static void cancel(ServerPlayer p) {
        PENDING.remove(p.getUUID());
    }

    public static boolean hasCallback(UUID id) {
        Question q = PENDING.get(id);
        return q != null && q.callback != null;
    }

    // ================================================================== output

    private static void send(ServerPlayer p, PlayerData d, Question q, Card c) {
        List<Component> out = new ArrayList<>();
        if (q.intro != null) {
            out.add(q.intro);
        }
        MutableComponent head = Component.literal("── ").withStyle(ChatFormatting.DARK_GRAY);
        if (q.gram != null) {
            head.append(Msg.bi("Grammatik", "Grammar", ChatFormatting.LIGHT_PURPLE))
                    .append(Component.literal(" · " + Grammar.TOPICS.get(q.gram.topic()) + " · " + q.gram.level() + " · ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(Msg.bar(c.box, PlayerData.MAX_BOX, PlayerData.MAX_BOX)).withStyle(ChatFormatting.AQUA));
        } else {
            head.append(Msg.bi("Vokabel", "Vocabulary", ChatFormatting.GOLD))
                    .append(Component.literal(" · " + Vocab.CATEGORIES.get(q.word.category()) + " · " + q.word.level() + " · ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(Msg.bar(c.box, PlayerData.MAX_BOX, PlayerData.MAX_BOX)).withStyle(ChatFormatting.AQUA));
        }
        int[] round = ROUNDS.get(p.getUUID());
        if (round != null) {
            head.append(Component.literal(" · " + (round[2] + 1) + "/" + (round[0] + round[2])).withStyle(ChatFormatting.GRAY));
        }
        out.add(head);
        if (q.fresh && q.word != null) {
            // A new word is not explained and asked on the same screen: the player works it out from context. The card follows on the answer screen.
            out.add(Msg.bi("NEUES WORT!", "NEW WORD!", ChatFormatting.LIGHT_PURPLE));
            if (q.word.hasExample()) {
                boolean toDe = q.kind == Kind.MC_TO_DE; // asked in English: show the English sentence; asked in German: the German sentence, untranslated
                out.add(Component.literal("   " + (toDe ? q.word.exampleEnClean() : q.word.exampleFull())).withStyle(ChatFormatting.WHITE, ChatFormatting.ITALIC));
                out.add(Msg.bi("   Hilfe aus dem Satz: Rate aus dem Zusammenhang.", "   Hint: work it out from the sentence.", ChatFormatting.DARK_GRAY));
            }
        }
        switch (q.kind) {
            case MC_TO_DE -> out.add(Msg.bi("Wie sagt man ", "How do you say ").append(quoted(q.word.primaryEn(), ChatFormatting.YELLOW))
                    .append(Msg.bi(" auf Deutsch?", " in German?")));
            case MC_TO_EN -> out.add(Msg.bi("Was bedeutet ", "What does ").append(quoted(q.word.full(), ChatFormatting.YELLOW))
                    .append(Msg.bi("?", " mean?")));
            case ARTICLE -> out.add(Msg.bi("Welcher Artikel? ", "Which article? ")
                    .append(Component.literal("___ " + q.word.de()).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                    .append(Component.literal("  (" + q.word.primaryEn() + ")").withStyle(ChatFormatting.GRAY)));
            case TYPE_TO_DE -> out.add(Msg.bi("Schreibe auf Deutsch: ", "Write in German: ")
                    .append(quoted(q.word.primaryEn(), ChatFormatting.YELLOW))
                    .append(q.word.isNoun() ? Msg.bi("  (mit Artikel!)", "  (with the article!)", ChatFormatting.GRAY) : Component.empty()));
            case TYPE_TO_EN -> out.add(Msg.bi("Schreibe auf Englisch: ", "Write in English: ")
                    .append(quoted(q.word.full(), ChatFormatting.YELLOW)));
            case CLOZE -> {
                out.add(Msg.bi("Ergänze den Satz: ", "Fill in the gap: ")
                        .append(Component.literal(q.word.exampleBlank()).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));
                MutableComponent sub = Component.literal("   " + q.word.exampleEnClean()).withStyle(ChatFormatting.GRAY);
                if (q.word.category().equals("verben") || q.word.category().equals("ausdruecke")) {
                    sub.append(Component.literal("   (Grundform: " + q.word.de() + ")").withStyle(ChatFormatting.DARK_AQUA));
                }
                out.add(sub);
            }
            case G_MC, G_TYPE -> {
                boolean hide = q.hard && q.kind == Kind.G_MC && !q.gram.context().isEmpty();
                if (hide && !q.readOnceDone) {
                    q.reading = true;
                } else if (hide) {
                    q.reading = false;
                }
                if (!q.gram.context().isEmpty() && !(hide && !q.reading)) {
                    out.add(Component.literal(q.gram.context()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
                }
                if (q.reading) {
                    out.add(Msg.bi("Lies den Text genau. Danach verschwindet er, und die Frage kommt.", "Read the text carefully. Then it disappears and the question follows.", ChatFormatting.AQUA));
                    break;
                }
                out.add(Component.literal(q.gram.prompt()).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
                if (q.kind == Kind.G_TYPE) {
                    out.add(q.gram.hasBlank()
                            ? Msg.bi("   Tippe, was in die Lücke gehört.", "   Type what belongs in the gap.", ChatFormatting.GRAY)
                            : Msg.bi("   Schreibe die Antwort (ganzer Satz) in den Chat.", "   Write the answer (a full sentence) in the chat.", ChatFormatting.GRAY));
                }
            }
        }
        boolean screen = Net.supportsScreen(p);
        if (screen) {
            Net.sendQuestion(p, out, q.reading ? List.of("Weiter zur Frage") : q.isChoice() ? q.options : List.of(), q.callback == null && !q.isChoice());
            Msg.sound(p, SoundEvents.UI_BUTTON_CLICK, 1.2f);
            return;
        }
        p.sendSystemMessage(Component.empty());
        out.forEach(p::sendSystemMessage);
        if (q.reading) {
            p.sendSystemMessage(Component.literal(" ").append(Msg.button("Weiter zur Frage", "/deutsch pick 1", "Continue", ChatFormatting.GREEN)));
        } else if (q.isChoice()) {
            MutableComponent row = Component.literal(" ");
            for (int i = 0; i < q.options.size(); i++) {
                String label = (i + 1) + "  " + q.options.get(i);
                MutableComponent b = Msg.button(label, "/deutsch pick " + (i + 1), "Klicken zum Antworten / click to answer", ChatFormatting.AQUA);
                row.append(b).append(Component.literal(q.kind == Kind.G_MC && q.gram.choiceOnly() ? "\n " : " "));
            }
            p.sendSystemMessage(row);
        } else {
            MutableComponent tail = Msg.bi("Tippe deine Antwort in den Chat.", "Type your answer in the chat.", ChatFormatting.GRAY);
            if (q.callback == null) {
                tail.append(Component.literal(" ")).append(Msg.button("Hinweis", "/deutsch hinweis", "Hint", ChatFormatting.DARK_GRAY));
            }
            tail.append(Component.literal(" ")).append(Msg.button("Überspringen", "/deutsch skip", "Skip", ChatFormatting.DARK_GRAY));
            p.sendSystemMessage(tail);
        }
        Msg.sound(p, SoundEvents.UI_BUTTON_CLICK, 1.2f);
    }

    private static MutableComponent quoted(String s, ChatFormatting f) {
        return Component.literal("\"" + s + "\"").withStyle(f, ChatFormatting.BOLD);
    }

    /** Full vocabulary card: word, plural, meaning, example. */
    public static MutableComponent card(Word w) {
        MutableComponent t = Msg.word(w);
        if (w.isNoun()) {
            t.append(Component.literal(w.plural().isEmpty() ? "  (kein Plural)" : "  (Pl.: die " + w.plural() + ")").withStyle(ChatFormatting.GRAY));
        }
        t.append(Component.literal("  =  " + w.en()).withStyle(ChatFormatting.YELLOW));
        t.append(Component.literal("  [" + w.level() + "]").withStyle(ChatFormatting.DARK_GRAY));
        if (w.hasExample()) {
            t.append(Component.literal("\n     " + w.exampleFull()).withStyle(ChatFormatting.WHITE, ChatFormatting.ITALIC));
            t.append(Component.literal("  — " + w.exampleEnClean()).withStyle(ChatFormatting.DARK_GRAY));
        }
        return t;
    }

    /** Test hook: an answer string that is right (or wrong) for the pending question. */
    public static String testAnswer(UUID id, boolean right) {
        Question q = PENDING.get(id);
        if (q == null) {
            return "";
        }
        if (q.reading) {
            return "1";
        }
        if (q.isChoice()) {
            int n = q.options.size();
            return String.valueOf((right ? q.correct : (q.correct + 1) % n) + 1);
        }
        return right ? expected(q).split(" / ")[0] : "zzzz-wrong";
    }

    private static String expected(Question q) {
        if (q.gram != null) {
            return String.join(" / ", q.gram.answers());
        }
        Word w = q.word;
        return switch (q.kind) {
            case MC_TO_DE, TYPE_TO_DE -> w.full();
            case MC_TO_EN, TYPE_TO_EN -> w.en();
            case ARTICLE -> w.article();
            case CLOZE -> String.join(" ", w.clozeAnswers());
            default -> "";
        };
    }

    // ================================================================== answering

    /** Handles typed chat or /deutsch antwort text. Returns true if a question was pending (message consumed). */
    public static boolean answer(ServerPlayer p, String raw) {
        Question q = PENDING.get(p.getUUID());
        if (q == null) {
            return false;
        }
        String text = raw.trim();
        PlayerData d = DeutschQuest.data(p);
        if (q.reading) { // hard mode: the passage was shown; now the question without it
            q.reading = false;
            q.readOnceDone = true;
            send(p, d, q, d.card(q.item));
            return true;
        }
        Verdict v;
        if (q.isChoice()) {
            int idx = parseChoice(text, q.options);
            if (idx < 0) {
                p.sendSystemMessage(Msg.bi("Bitte antworte mit einer Zahl von 1 bis " + q.options.size()
                        + ". (Normaler Chat: mit ! beginnen)", "Please answer with a number from 1 to "
                        + q.options.size() + ". (For normal chat start with !)", ChatFormatting.RED));
                return true;
            }
            v = idx == q.correct ? Verdict.CORRECT : Verdict.WRONG;
        } else {
            v = switch (q.kind) {
                case TYPE_TO_DE -> checkGermanOrSibling(q.word, text);
                case TYPE_TO_EN -> Answers.checkEnglish(q.word, text);
                case CLOZE -> Answers.checkCloze(q.word, text);
                case G_TYPE -> Answers.checkGrammar(q.gram, text);
                default -> Verdict.WRONG;
            };
        }
        if (q.hinted && v == Verdict.CORRECT) {
            v = Verdict.ALMOST; // used a hint: no promotion
        }
        PENDING.remove(p.getUUID());
        finish(p, d, q, v, text);
        return true;
    }

    /** Several German words can share one English meaning; accept any of them. */
    private static Verdict checkGermanOrSibling(Word w, String text) {
        Verdict best = Answers.checkGerman(w, text);
        if (best == Verdict.CORRECT) {
            return best;
        }
        for (Word sib : Vocab.siblings(w)) {
            if (sib != w && Answers.checkGerman(sib, text) == Verdict.CORRECT) {
                return Verdict.CORRECT;
            }
        }
        return best;
    }

    private static int parseChoice(String text, List<String> options) {
        String t = text.trim();
        try {
            int n = Integer.parseInt(t);
            return n >= 1 && n <= options.size() ? n - 1 : -1;
        } catch (NumberFormatException ignored) {
            // fall through
        }
        if (t.length() == 1) {
            int i = Character.toLowerCase(t.charAt(0)) - 'a';
            if (i >= 0 && i < options.size()) {
                return i;
            }
        }
        for (int i = 0; i < options.size(); i++) {
            if (Answers.norm(options.get(i)).equals(Answers.norm(t))) {
                return i;
            }
        }
        return -1;
    }

    private static void say(ServerPlayer p, List<Component> screen, Component c) {
        if (screen != null) {
            screen.add(c);
        } else {
            p.sendSystemMessage(c);
        }
    }

    /** What the player answered, as readable text (the option text for choice questions). */
    private static String givenText(Question q, String given) {
        if (given == null || given.isBlank()) {
            return "";
        }
        if (q.isChoice()) {
            int i = parseChoice(given.trim(), q.options);
            return i >= 0 ? q.options.get(i) : given;
        }
        return given;
    }

    private static void finish(ServerPlayer p, PlayerData d, Question q, Verdict v, String given) {
        UUID id = p.getUUID();
        d.grade(q.item, v);
        int combo = COMBO.getOrDefault(id, 0);
        // with the mod on the client the verdict goes on a centred screen (the game stays paused until the player has read it); otherwise into the chat
        List<Component> screen = Net.supportsScreen(p) && Net.testDriver == null ? new ArrayList<>() : null;
        if (screen != null) {
            screen.add(Component.literal(" "));
        }
        switch (v) {
            case CORRECT -> {
                combo++;
                COMBO.put(id, combo);
                MutableComponent ok = Msg.bi("✔ Richtig!", "Correct!", ChatFormatting.GREEN);
                if (combo >= 2) {
                    ok.append(Component.literal("  Kombo x" + combo).withStyle(ChatFormatting.GOLD));
                }
                say(p, screen, screen != null ? ok.withStyle(ChatFormatting.BOLD) : ok);
                Msg.sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f + Math.min(combo, 10) * 0.05f);
                p.giveExperiencePoints(3);
                rewardsAfterCorrect(p, d, combo);
            }
            case ALMOST -> {
                COMBO.put(id, 0);
                String why = q.hinted ? "Mit Hinweis — fast! " : whyAlmost(q, given);
                if (screen != null) {
                    screen.add(Msg.bi("~ Fast!", "Almost!", ChatFormatting.YELLOW).withStyle(ChatFormatting.BOLD));
                    screen.add(Component.literal(why.trim()).withStyle(ChatFormatting.GRAY));
                    String g = givenText(q, given);
                    if (!g.isEmpty()) {
                        screen.add(Component.literal("Du: " + g).withStyle(ChatFormatting.GRAY));
                    }
                    screen.add(Component.literal("Richtig: ").withStyle(ChatFormatting.GRAY)
                            .append(Component.literal(expected(q)).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)));
                } else {
                    p.sendSystemMessage(Msg.bi("~ Fast! ", "Almost! ", ChatFormatting.YELLOW)
                            .append(Component.literal(why + "Richtig: ").withStyle(ChatFormatting.GRAY))
                            .append(Component.literal(expected(q)).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)));
                }
                Msg.sound(p, SoundEvents.NOTE_BLOCK_BIT, 1.0f);
            }
            case WRONG -> {
                COMBO.put(id, 0);
                if (screen != null) {
                    screen.add(Msg.bi("✘ Leider falsch", "Sorry, wrong", ChatFormatting.RED).withStyle(ChatFormatting.BOLD));
                    String g = givenText(q, given);
                    if (!g.isEmpty()) {
                        screen.add(Component.literal("Du: " + g).withStyle(ChatFormatting.GRAY));
                    }
                    screen.add(Component.literal("Richtig: ").withStyle(ChatFormatting.GRAY)
                            .append(Component.literal(expected(q)).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)));
                } else {
                    p.sendSystemMessage(Msg.bi("✘ Leider falsch. ", "Sorry, wrong. ", ChatFormatting.RED)
                            .append(Component.literal("Richtig: ").withStyle(ChatFormatting.GRAY))
                            .append(Component.literal(expected(q)).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)));
                }
                Msg.sound(p, SoundEvents.NOTE_BLOCK_BASS, 0.8f);
            }
        }
        if (q.gram != null) {
            if (screen != null) {
                screen.add(Component.literal(" "));
            }
            say(p, screen, Component.literal(screen != null ? "Regel: " : "   Regel: ").withStyle(ChatFormatting.DARK_AQUA)
                    .append(Msg.bi(q.gram.ruleDe(), q.gram.ruleEn(), ChatFormatting.GRAY)));
        } else if (v != Verdict.CORRECT || q.fresh) {
            if (screen != null) {
                screen.add(Component.literal(" "));
            }
            say(p, screen, screen != null ? card(q.word) : Component.literal("  ").append(card(q.word)));
        }
        if (v == Verdict.CORRECT) {
            Punish.onCorrect(p);
        } else if (v == Verdict.WRONG) { // every wrong answer, also the ones with a callback (bed riddle, loot, chests, finds ...)
            Punish.onWrong(p, d, q.word != null ? q.word.full() : Grammar.TOPICS.get(q.gram.topic()) + ": " + q.gram.firstAnswer());
        }
        LearningGlue.record(d, q, v, System.currentTimeMillis());
        Milestones.check(p, d);
        DeutschQuestEvents.fireAnswered(p, q.item.id(), v.name(), false);
        Runnable next = () -> {
            if (q.callback != null) {
                q.callback.accept(v);
            } else {
                afterQuestion(p, d, v, q);
            }
        };
        if (screen != null) {
            screen.add(Component.literal(" "));
            if (Net.result(p, screen, next)) {
                return; // continues when the player closes the screen
            }
        }
        next.run();
    }

    private static String whyAlmost(Question q, String given) {
        if (q.kind == Kind.TYPE_TO_DE && q.word.isNoun() && Answers.norm(given).equals(Answers.norm(q.word.de()))) {
            return "Vergiss den Artikel nicht! ";
        }
        return "Kleiner Tippfehler. ";
    }

    private static void afterQuestion(ServerPlayer p, PlayerData d, Verdict v, Question q) {
        UUID id = p.getUUID();
        int[] r = ROUNDS.get(id);
        if (r != null) {
            r[0]--;
            r[2]++;
            if (v == Verdict.CORRECT) {
                r[1]++;
            }
            if (r[0] > 0) {
                next(p, CATEGORY.get(id));
            } else {
                ROUNDS.remove(id);
                endRound(p, r);
            }
            return;
        }
    }

    private static void endRound(ServerPlayer p, int[] r) {
        int right = r[1];
        int total = r[2];
        p.sendSystemMessage(Component.literal("\n── ").withStyle(ChatFormatting.DARK_GRAY)
                .append(Msg.bi("Runde beendet: ", "Round finished: ", ChatFormatting.GOLD))
                .append(Component.literal(right + " / " + total + " richtig").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)));
        p.giveExperiencePoints(right * 2);
        if (total >= 3 && right == total) {
            give(p, new ItemStack(Items.EMERALD, 1));
            p.sendSystemMessage(Msg.bi("Perfekt! Bonus: 1 Smaragd.", "Perfect! Bonus: 1 emerald.", ChatFormatting.GREEN));
            Msg.sound(p, SoundEvents.PLAYER_LEVELUP, 1.0f);
        }
    }

    // ================================================================== hints & skip

    public static void hint(ServerPlayer p) {
        Question q = PENDING.get(p.getUUID());
        if (q == null) {
            p.sendSystemMessage(Msg.bi("Keine offene Frage. /deutsch quiz", "No open question. /deutsch quiz", ChatFormatting.YELLOW));
            return;
        }
        if (q.callback != null) {
            p.sendSystemMessage(Msg.bi("Hier gibt es keinen Hinweis.", "No hints here.", ChatFormatting.RED));
            return;
        }
        q.hinted = true;
        String text;
        if (q.gram != null) {
            text = q.gram.hasOptions() ? "Mögliche Antworten: " + String.join(", ", q.gram.options()) : "Regel: " + q.gram.ruleDe();
        } else {
            Word w = q.word;
            switch (q.kind) {
                case TYPE_TO_DE -> text = mask(w.isNoun() ? w.de() : w.full()) + (w.isNoun() ? "   (" + w.de().length() + " Buchstaben)" : "");
                case TYPE_TO_EN -> text = mask(w.primaryEn());
                case CLOZE -> text = mask(String.join(" ", w.clozeAnswers()));
                default -> text = w.hasExample() ? w.exampleFull() : "Kategorie: " + Vocab.CATEGORIES.get(w.category());
            }
        }
        Component hintText = Msg.bi("Hinweis: ", "Hint: ", ChatFormatting.YELLOW).append(Component.literal(text).withStyle(ChatFormatting.WHITE));
        if (Net.supportsScreen(p)) {
            Net.sendHint(p, hintText);
        } else {
            p.sendSystemMessage(hintText);
        }
    }

    /** "Apfel" becomes "A _ _ _ _". */
    static String mask(String s) {
        StringBuilder sb = new StringBuilder();
        boolean wordStart = true;
        for (char ch : s.toCharArray()) {
            if (ch == ' ') {
                sb.append("   ");
                wordStart = true;
            } else if (wordStart) {
                sb.append(ch).append(' ');
                wordStart = false;
            } else {
                sb.append("_ ");
            }
        }
        return sb.toString().trim();
    }

    /** Drops any open question without feedback (used when starting a fresh round). */
    public static void skipSilently(ServerPlayer p) {
        PENDING.remove(p.getUUID());
        ROUNDS.remove(p.getUUID());
    }

    public static void skip(ServerPlayer p) {
        Question q = PENDING.get(p.getUUID());
        if (q == null) {
            p.sendSystemMessage(Msg.bi("Keine offene Frage.", "No open question.", ChatFormatting.YELLOW));
            return;
        }
        if (q.callback != null) { // skipping a challenge counts as wrong
            PENDING.remove(p.getUUID());
            finish(p, DeutschQuest.data(p), q, Verdict.WRONG, "");
            return;
        }
        PENDING.remove(p.getUUID());
        ROUNDS.remove(p.getUUID());
        if (Net.result(p, List.of(Component.literal(" "), Msg.bi("Übersprungen", "Skipped", ChatFormatting.GRAY).withStyle(ChatFormatting.BOLD),
                Component.literal("Richtig: ").withStyle(ChatFormatting.GRAY).append(Component.literal(expected(q)).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)),
                Component.literal(" ")), () -> {})) {
            return;
        }
        p.sendSystemMessage(Msg.bi("Übersprungen. Antwort: ", "Skipped. Answer: ", ChatFormatting.GRAY)
                .append(Component.literal(expected(q)).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)));
    }

    // ================================================================== rewards

    private static void rewardsAfterCorrect(ServerPlayer p, PlayerData d, int combo) {
        if (d.noteStudy()) {
            p.sendSystemMessage(Msg.bi("Tagesserie: " + d.streak + (d.streak == 1 ? " Tag" : " Tage") + "!",
                    "Day streak: " + d.streak + (d.streak == 1 ? " day" : " days") + "!", ChatFormatting.GOLD));
            if (d.streak > 1 && (d.streak == 3 || d.streak == 7 || d.streak % 7 == 0 || d.streak == 30)) {
                int diamonds = d.streak >= 30 ? 3 : d.streak >= 14 ? 2 : 1;
                give(p, new ItemStack(Items.DIAMOND, diamonds));
                Msg.title(p, Msg.bi(d.streak + " Tage in Folge!", d.streak + " days in a row!", ChatFormatting.GOLD),
                        Msg.bi("Belohnung: " + diamonds + " Diamant" + (diamonds > 1 ? "en" : ""), "Reward: diamonds", ChatFormatting.AQUA));
            }
        }
        if (combo > 0 && combo % 5 == 0) {
            ItemStack stack = comboReward(combo);
            give(p, stack);
            p.sendSystemMessage(Msg.bi("Kombo-Belohnung: ", "Combo reward: ", ChatFormatting.GOLD)
                    .append(Component.literal(stack.getCount() + "x ").withStyle(ChatFormatting.WHITE))
                    .append(stack.getHoverName().copy().withStyle(ChatFormatting.WHITE)));
        }
        if (!d.goalRewarded && d.todayRight >= d.dailyGoal) {
            d.goalRewarded = true;
            d.bonusUntil = System.currentTimeMillis() + 30 * 60_000L;
            give(p, new ItemStack(Items.EMERALD, 3));
            p.giveExperienceLevels(5);
            Msg.title(p, Msg.bi("Tagesziel erreicht!", "Daily goal reached!", ChatFormatting.GREEN),
                    Msg.bi("30 Minuten Eile und Glück", "30 minutes of Haste and Luck", ChatFormatting.GRAY));
            Msg.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
        }
    }

    private static ItemStack comboReward(int combo) {
        if (combo >= 25 && combo % 25 == 0) {
            return new ItemStack(Items.DIAMOND, 1);
        }
        ItemStack[] pool = {
            new ItemStack(Items.BREAD, 3), new ItemStack(Items.COOKED_BEEF, 2), new ItemStack(Items.ARROW, 8),
            new ItemStack(Items.IRON_INGOT, 2), new ItemStack(Items.GOLD_INGOT, 1), new ItemStack(Items.EMERALD, 1),
            new ItemStack(Items.COAL, 4), new ItemStack(Items.EXPERIENCE_BOTTLE, 2),
        };
        return pool[RNG.nextInt(pool.length)];
    }

    public static void give(ServerPlayer p, ItemStack stack) {
        p.getInventory().placeItemBackInInventory(stack);
    }
}
