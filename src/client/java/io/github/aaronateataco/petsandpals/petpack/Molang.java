package io.github.aaronateataco.petsandpals.petpack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A tiny, safe subset of Molang, the expression language Bedrock animations use, for
 * values like {@code "math.sin(query.anim_time * 90) * 5"}. It only does arithmetic: numbers,
 * {@code + - * /}, comparisons, {@code && || !}, {@code ? :}, a handful of {@code math.*}
 * functions and the {@code query.anim_time} / {@code query.life_time} inputs. Anything else
 * (variables, other queries) reads as 0. Expressions are parsed once, with length and depth
 * caps, into a tree that can't loop or touch anything outside it.
 */
public final class Molang {
    private Molang() {}

    public static final int MAX_LENGTH = 512;
    private static final int MAX_DEPTH = 32;

    /** Inputs an expression can read. */
    public static final class Context {
        public float animTime;
        public float lifeTime;
    }

    /** A parsed expression. */
    public interface Expr {
        float eval(Context context);
    }

    public static final class InvalidExpressionException extends Exception {
        InvalidExpressionException(String message) {
            super(message);
        }
    }

    /** A constant, for plain numbers in animation files. */
    public static Expr constant(float value) {
        return context -> value;
    }

    public static Expr parse(String text) throws InvalidExpressionException {
        if (text == null || text.length() > MAX_LENGTH) throw new InvalidExpressionException("expression too long");
        String source = text.toLowerCase(Locale.ROOT).trim();
        // "return x;" and multi-statement forms: use the last statement's value, or the return
        int ret = source.lastIndexOf("return ");
        if (ret >= 0) source = source.substring(ret + 7);
        int semicolon = source.indexOf(';');
        if (semicolon >= 0) source = source.substring(0, semicolon);
        if (source.isEmpty()) return constant(0.0F);
        Parser parser = new Parser(source);
        Expr expr = parser.ternary(0);
        parser.skipSpaces();
        if (parser.pos != source.length()) throw new InvalidExpressionException("unexpected '" + source.charAt(parser.pos) + "'");
        return expr;
    }

    private static final class Parser {
        final String s;
        int pos = 0;

        Parser(String s) {
            this.s = s;
        }

        void skipSpaces() {
            while (this.pos < this.s.length() && Character.isWhitespace(this.s.charAt(this.pos))) this.pos++;
        }

        boolean eat(String token) {
            skipSpaces();
            if (this.s.startsWith(token, this.pos)) {
                this.pos += token.length();
                return true;
            }
            return false;
        }

        void depth(int depth) throws InvalidExpressionException {
            if (depth > MAX_DEPTH) throw new InvalidExpressionException("expression nested too deeply");
        }

        Expr ternary(int depth) throws InvalidExpressionException {
            depth(depth);
            Expr condition = or(depth + 1);
            if (eat("?")) {
                Expr yes = ternary(depth + 1);
                if (!eat(":")) throw new InvalidExpressionException("missing ':'");
                Expr no = ternary(depth + 1);
                return c -> condition.eval(c) != 0.0F ? yes.eval(c) : no.eval(c);
            }
            return condition;
        }

        Expr or(int depth) throws InvalidExpressionException {
            Expr left = and(depth);
            while (eat("||")) {
                Expr a = left, b = and(depth);
                left = c -> (a.eval(c) != 0.0F || b.eval(c) != 0.0F) ? 1.0F : 0.0F;
            }
            return left;
        }

        Expr and(int depth) throws InvalidExpressionException {
            Expr left = compare(depth);
            while (eat("&&")) {
                Expr a = left, b = compare(depth);
                left = c -> (a.eval(c) != 0.0F && b.eval(c) != 0.0F) ? 1.0F : 0.0F;
            }
            return left;
        }

        Expr compare(int depth) throws InvalidExpressionException {
            Expr left = sum(depth);
            while (true) {
                Expr a = left;
                if (eat("<=")) { Expr b = sum(depth); left = c -> a.eval(c) <= b.eval(c) ? 1 : 0; }
                else if (eat(">=")) { Expr b = sum(depth); left = c -> a.eval(c) >= b.eval(c) ? 1 : 0; }
                else if (eat("==")) { Expr b = sum(depth); left = c -> a.eval(c) == b.eval(c) ? 1 : 0; }
                else if (eat("!=")) { Expr b = sum(depth); left = c -> a.eval(c) != b.eval(c) ? 1 : 0; }
                else if (eat("<")) { Expr b = sum(depth); left = c -> a.eval(c) < b.eval(c) ? 1 : 0; }
                else if (eat(">")) { Expr b = sum(depth); left = c -> a.eval(c) > b.eval(c) ? 1 : 0; }
                else return left;
            }
        }

        Expr sum(int depth) throws InvalidExpressionException {
            Expr left = product(depth);
            while (true) {
                Expr a = left;
                if (eat("+")) { Expr b = product(depth); left = c -> a.eval(c) + b.eval(c); }
                else if (eat("-")) { Expr b = product(depth); left = c -> a.eval(c) - b.eval(c); }
                else return left;
            }
        }

        Expr product(int depth) throws InvalidExpressionException {
            Expr left = unary(depth);
            while (true) {
                Expr a = left;
                if (eat("*")) { Expr b = unary(depth); left = c -> a.eval(c) * b.eval(c); }
                else if (eat("/")) { Expr b = unary(depth); left = c -> { float d = b.eval(c); return d == 0.0F ? 0.0F : a.eval(c) / d; }; }
                else return left;
            }
        }

        Expr unary(int depth) throws InvalidExpressionException {
            depth(depth);
            if (eat("-")) { Expr a = unary(depth + 1); return c -> -a.eval(c); }
            if (eat("+")) return unary(depth + 1);
            if (eat("!")) { Expr a = unary(depth + 1); return c -> a.eval(c) == 0.0F ? 1 : 0; }
            return primary(depth + 1);
        }

        Expr primary(int depth) throws InvalidExpressionException {
            depth(depth);
            skipSpaces();
            if (eat("(")) {
                Expr inner = ternary(depth + 1);
                if (!eat(")")) throw new InvalidExpressionException("missing ')'");
                return inner;
            }
            if (this.pos >= this.s.length()) throw new InvalidExpressionException("unexpected end");
            char ch = this.s.charAt(this.pos);
            if (Character.isDigit(ch) || ch == '.') {
                int start = this.pos;
                while (this.pos < this.s.length() && (Character.isDigit(this.s.charAt(this.pos)) || this.s.charAt(this.pos) == '.')) this.pos++;
                try {
                    float value = Float.parseFloat(this.s.substring(start, this.pos));
                    return constant(value);
                } catch (NumberFormatException e) {
                    throw new InvalidExpressionException("bad number");
                }
            }
            if (Character.isLetter(ch) || ch == '_') {
                int start = this.pos;
                while (this.pos < this.s.length() && (Character.isLetterOrDigit(this.s.charAt(this.pos)) || this.s.charAt(this.pos) == '_' || this.s.charAt(this.pos) == '.')) this.pos++;
                String name = this.s.substring(start, this.pos);
                if (eat("(")) {
                    List<Expr> args = new ArrayList<>();
                    if (!eat(")")) {
                        do {
                            if (args.size() >= 4) throw new InvalidExpressionException("too many arguments");
                            args.add(ternary(depth + 1));
                        } while (eat(","));
                        if (!eat(")")) throw new InvalidExpressionException("missing ')'");
                    }
                    return function(name, args);
                }
                return variable(name);
            }
            throw new InvalidExpressionException("unexpected '" + ch + "'");
        }
    }

    private static Expr arg(List<Expr> args, int index) {
        return index < args.size() ? args.get(index) : constant(0.0F);
    }

    private static Expr function(String name, List<Expr> args) {
        Expr a = arg(args, 0), b = arg(args, 1), d = arg(args, 2);
        float k = (float) (Math.PI / 180.0);
        switch (name) {
            case "math.sin": return c -> (float) Math.sin(a.eval(c) * k); // Molang trig takes degrees
            case "math.cos": return c -> (float) Math.cos(a.eval(c) * k);
            case "math.abs": return c -> Math.abs(a.eval(c));
            case "math.sqrt": return c -> (float) Math.sqrt(Math.max(0.0F, a.eval(c)));
            case "math.floor": return c -> (float) Math.floor(a.eval(c));
            case "math.ceil": return c -> (float) Math.ceil(a.eval(c));
            case "math.round": return c -> (float) Math.round(a.eval(c));
            case "math.trunc": return c -> (float) (long) a.eval(c);
            case "math.min": return c -> Math.min(a.eval(c), b.eval(c));
            case "math.max": return c -> Math.max(a.eval(c), b.eval(c));
            case "math.mod": return c -> { float m = b.eval(c); return m == 0.0F ? 0.0F : a.eval(c) % m; };
            case "math.pow": return c -> (float) Math.pow(a.eval(c), Math.max(-8.0F, Math.min(8.0F, b.eval(c))));
            case "math.clamp": return c -> Math.max(b.eval(c), Math.min(d.eval(c), a.eval(c)));
            case "math.lerp": return c -> { float t = d.eval(c); return a.eval(c) + (b.eval(c) - a.eval(c)) * t; };
            case "math.atan": return c -> (float) Math.toDegrees(Math.atan(a.eval(c)));
            case "math.atan2": return c -> (float) Math.toDegrees(Math.atan2(a.eval(c), b.eval(c)));
            default: return constant(0.0F);
        }
    }

    private static Expr variable(String name) {
        switch (name) {
            case "math.pi": return constant((float) Math.PI);
            case "query.anim_time": case "q.anim_time": return c -> c.animTime;
            case "query.life_time": case "q.life_time": return c -> c.lifeTime;
            default: return constant(0.0F);
        }
    }
}
