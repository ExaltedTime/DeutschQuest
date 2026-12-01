package dev.deutschquest.scenario;

import java.util.Map;

/**
 * A tiny integer expression evaluator for scenario data: {@code + - * /}, parentheses, comparisons ({@code < <= > >= == !=}) and {@code &&}.
 * Variables come from a map. A comparison yields 1 or 0. This is what makes scenario transitions and constraints deterministic data, never model output.
 */
public final class Expr {
    private final String s;
    private final Map<String, Integer> vars;
    private int pos;

    private Expr(String s, Map<String, Integer> vars) {
        this.s = s;
        this.vars = vars;
    }

    public static int eval(String expression, Map<String, Integer> vars) {
        Expr e = new Expr(expression, vars);
        int v = e.and();
        e.ws();
        if (e.pos != e.s.length()) {
            throw new IllegalArgumentException("unexpected '" + e.s.substring(e.pos) + "' in: " + expression);
        }
        return v;
    }

    public static boolean test(String expression, Map<String, Integer> vars) {
        return expression == null || expression.isBlank() || eval(expression, vars) != 0;
    }

    private void ws() {
        while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) {
            pos++;
        }
    }

    private boolean eat(String t) {
        ws();
        if (s.startsWith(t, pos)) {
            pos += t.length();
            return true;
        }
        return false;
    }

    private int and() {
        int v = cmp();
        while (eat("&&")) {
            int r = cmp();
            v = (v != 0 && r != 0) ? 1 : 0;
        }
        return v;
    }

    private int cmp() {
        int l = add();
        ws();
        if (eat("<=")) return l <= add() ? 1 : 0;
        if (eat(">=")) return l >= add() ? 1 : 0;
        if (eat("==")) return l == add() ? 1 : 0;
        if (eat("!=")) return l != add() ? 1 : 0;
        if (eat("<")) return l < add() ? 1 : 0;
        if (eat(">")) return l > add() ? 1 : 0;
        return l;
    }

    private int add() {
        int v = mul();
        while (true) {
            if (eat("+")) v += mul();
            else if (eat("-")) v -= mul();
            else return v;
        }
    }

    private int mul() {
        int v = atom();
        while (true) {
            if (eat("*")) v *= atom();
            else if (eat("/")) {
                int d = atom();
                if (d == 0) throw new ArithmeticException("division by zero");
                v /= d;
            } else return v;
        }
    }

    private int atom() {
        ws();
        if (eat("(")) {
            int v = and();
            if (!eat(")")) throw new IllegalArgumentException("missing ) in: " + s);
            return v;
        }
        if (eat("-")) return -atom();
        int start = pos;
        if (pos < s.length() && Character.isDigit(s.charAt(pos))) {
            while (pos < s.length() && Character.isDigit(s.charAt(pos))) pos++;
            return Integer.parseInt(s.substring(start, pos));
        }
        while (pos < s.length() && (Character.isLetterOrDigit(s.charAt(pos)) || s.charAt(pos) == '_')) pos++;
        if (start == pos) throw new IllegalArgumentException("unexpected character at " + pos + " in: " + s);
        String name = s.substring(start, pos);
        Integer v = vars.get(name);
        if (v == null) throw new IllegalArgumentException("unknown variable " + name + " in: " + s);
        return v;
    }
}
