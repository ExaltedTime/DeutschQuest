package dev.deutschquest.scenario;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Data-pack validation: a scenario that cannot be played correctly is rejected at load time, with every problem listed. Checks required fields, unique stage ids,
 * that every expression parses against the variables that exist at that point, that every option combination reaches a resolve stage, that numeric questions have
 * answers consistent with the facts, and that rewards are bounded.
 */
public final class ScenarioValidator {
    public static final int MAX_STAGE_XP = 60;
    public static final int MAX_TOTAL_XP = 250;
    public static final int MAX_EMERALDS = 12;

    private ScenarioValidator() {}

    public static List<String> validate(Scenario sc, Set<String> knownSkills) {
        List<String> p = new ArrayList<>();
        if (sc.id.isBlank() || sc.title.isBlank()) p.add("id and title are required");
        if (!List.of("A1", "A2", "B1", "B2", "C1").contains(sc.cefr)) p.add("cefr must be A1..C1");
        if (sc.skills.isEmpty()) p.add("at least one skill tag is required");
        for (String s : sc.skills) if (!knownSkills.contains(s)) p.add("unknown skill tag " + s);
        if (sc.stages.isEmpty()) p.add("no stages");
        Set<String> ids = new HashSet<>();
        Map<String, Integer> vars = new HashMap<>(sc.facts);
        // derived values must evaluate against the facts and (later) the decision variables, which start at 0
        for (Scenario.Stage st : sc.stages) {
            if (st.type() == Scenario.Type.DECIDE && !st.variable().isBlank()) vars.putIfAbsent(st.variable(), 0);
            if (st.type() == Scenario.Type.EVENT) st.set().keySet().forEach(k -> vars.putIfAbsent(k, 0));
        }
        for (Map.Entry<String, String> d : sc.derived.entrySet()) {
            try {
                vars.put(d.getKey(), Expr.eval(d.getValue(), vars));
            } catch (RuntimeException e) {
                p.add("derived " + d.getKey() + ": " + e.getMessage());
            }
        }
        int xp = 0;
        int emeralds = 0;
        boolean resolve = false;
        for (Scenario.Stage st : sc.stages) {
            if (!ids.add(st.id())) p.add("duplicate stage id " + st.id());
            switch (st.type()) {
                case READ -> {
                    if (st.textDe().isEmpty()) p.add(st.id() + ": a read stage needs text");
                    for (Scenario.Question q : st.questions()) {
                        if (q.text().isBlank()) p.add(st.id() + ": empty question");
                        if (!q.expr().isBlank()) {
                            try {
                                Expr.eval(q.expr(), vars);
                            } catch (RuntimeException e) {
                                p.add(st.id() + ": answerExpr: " + e.getMessage());
                            }
                        }
                    }
                }
                case DECIDE -> {
                    if (st.variable().isBlank() || st.options().size() < 2) p.add(st.id() + ": a decision needs a variable and at least two options");
                    Set<Integer> seen = new HashSet<>();
                    for (Scenario.Option o : st.options()) if (!seen.add(o.value())) p.add(st.id() + ": duplicate option value " + o.value());
                }
                case WRITE -> {
                    if (st.minWords() <= 0 || st.maxWords() < st.minWords()) p.add(st.id() + ": word bounds invalid");
                    if (st.rubric().isEmpty()) p.add(st.id() + ": a write stage needs rubric dimensions");
                    if (st.fallbackDe().isBlank()) p.add(st.id() + ": fallback text is required (the stage must work without the model)");
                    if (st.xp() < 0 || st.xp() > MAX_STAGE_XP) p.add(st.id() + ": xp out of bounds (0.." + MAX_STAGE_XP + ")");
                    xp += st.xp();
                    for (Scenario.Challenge c : st.challenges()) {
                        try {
                            Expr.test(c.when(), vars);
                        } catch (RuntimeException e) {
                            p.add(st.id() + ": challenge condition: " + e.getMessage());
                        }
                    }
                    if (!st.challenges().isEmpty() && st.challenges().stream().noneMatch(c -> c.when().isBlank())) p.add(st.id() + ": challenges need a default (empty condition)");
                }
                case EVENT -> {
                    if (st.set().isEmpty()) p.add(st.id() + ": an event must set a variable");
                    for (String k : st.set().keySet()) if (!vars.containsKey(k)) p.add(st.id() + ": event sets unknown variable " + k);
                }
                case RESOLVE -> {
                    resolve = true;
                    try {
                        Expr.test(st.objective(), vars);
                    } catch (RuntimeException e) {
                        p.add(st.id() + ": objective: " + e.getMessage());
                    }
                    if (st.xpSuccess() < 0 || st.xpSuccess() > MAX_STAGE_XP) p.add(st.id() + ": xpSuccess out of bounds");
                    if (st.emeralds() < 0 || st.emeralds() > MAX_EMERALDS) p.add(st.id() + ": emeralds out of bounds");
                    xp += st.xpSuccess();
                    emeralds += st.emeralds();
                }
            }
        }
        if (!resolve) p.add("no resolve stage");
        if (!sc.stages.isEmpty() && sc.stages.get(sc.stages.size() - 1).type() != Scenario.Type.RESOLVE) p.add("the last stage must be a resolve stage");
        if (xp > MAX_TOTAL_XP) p.add("total xp " + xp + " exceeds " + MAX_TOTAL_XP);
        if (emeralds > MAX_EMERALDS) p.add("total emeralds exceed " + MAX_EMERALDS);
        p.addAll(reachability(sc, vars));
        return p;
    }

    /** Plays every combination of decision options and checks that the objective can be both met and missed, and that no expression fails on any path. */
    private static List<String> reachability(Scenario sc, Map<String, Integer> base) {
        List<String> p = new ArrayList<>();
        List<Scenario.Stage> decisions = sc.stages.stream().filter(s -> s.type() == Scenario.Type.DECIDE).toList();
        int[] idx = new int[decisions.size()];
        int met = 0;
        int missed = 0;
        outer:
        while (true) {
            Map<String, Integer> v = new HashMap<>(base);
            for (Scenario.Stage st : sc.stages) {
                try {
                    if (st.type() == Scenario.Type.DECIDE) {
                        int di = decisions.indexOf(st);
                        v.put(st.variable(), st.options().get(idx[di]).value());
                    } else if (st.type() == Scenario.Type.EVENT) {
                        v.putAll(st.set());
                    }
                    for (Map.Entry<String, String> d : sc.derived.entrySet()) v.put(d.getKey(), Expr.eval(d.getValue(), v));
                    if (st.type() == Scenario.Type.RESOLVE) {
                        if (Expr.test(st.objective(), v)) met++;
                        else missed++;
                    }
                } catch (RuntimeException e) {
                    p.add("path " + java.util.Arrays.toString(idx) + " fails in " + st.id() + ": " + e.getMessage());
                    break outer;
                }
            }
            int k = idx.length - 1;
            while (k >= 0 && ++idx[k] == decisions.get(k).options().size()) {
                idx[k--] = 0;
            }
            if (k < 0) break;
        }
        if (p.isEmpty() && met == 0) p.add("the objective can never be met");
        if (p.isEmpty() && missed == 0) p.add("the objective can never be missed (no real decision)");
        return p;
    }
}
