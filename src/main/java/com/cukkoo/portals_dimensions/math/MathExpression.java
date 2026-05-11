package com.cukkoo.portals_dimensions.math;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class MathExpression {

    private static final Map<String, CompiledExpression> CACHE = new ConcurrentHashMap<>();

    public record ParseError(String message, int position) {
        @Override public String toString() { return message + " at position " + position; }
    }

    public static CompiledExpression compile(String source) {
        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException("Empty expression");
        }
        CompiledExpression cached = CACHE.get(source);
        if (cached != null) return cached;
        List<Token> tokens = tokenize(source);
        Parser parser = new Parser(tokens, source);
        ASTNode root = parser.parseExpression();
        if (parser.pos < tokens.size()) {
            Token t = tokens.get(parser.pos);
            throw new IllegalArgumentException("Unexpected token '" + t.text + "' at " + t.pos);
        }
        CompiledExpression expr = new CompiledExpression(root, source);
        CACHE.put(source, expr);
        return expr;
    }

    public static int cacheSize() { return CACHE.size(); }

    public static void clearCache() { CACHE.clear(); }

    // ---- Tokenizer ----

    private enum TokenKind { NUMBER, IDENT, OP, LPAREN, RPAREN, COMMA, EOF }

    private record Token(TokenKind kind, String text, int pos) {}

    private static List<Token> tokenize(String src) {
        List<Token> tokens = new ArrayList<>();
        int i = 0, len = src.length();
        while (i < len) {
            char c = src.charAt(i);
            if (Character.isWhitespace(c)) { i++; continue; }
            if (c >= '0' && c <= '9' || c == '.') {
                int start = i;
                while (i < len && (Character.isDigit(src.charAt(i)) || src.charAt(i) == '.')) i++;
                tokens.add(new Token(TokenKind.NUMBER, src.substring(start, i), start));
                continue;
            }
            if (Character.isLetter(c) || c == '_') {
                int start = i;
                while (i < len && (Character.isLetterOrDigit(src.charAt(i)) || src.charAt(i) == '_')) i++;
                tokens.add(new Token(TokenKind.IDENT, src.substring(start, i), start));
                continue;
            }
            if (c == '>' || c == '<' || c == '=' || c == '!') {
                int start = i; i++;
                if (i < len && src.charAt(i) == '=') i++;
                tokens.add(new Token(TokenKind.OP, src.substring(start, i), start));
                continue;
            }
            switch (c) {
                case '(' -> { tokens.add(new Token(TokenKind.LPAREN, "(", i)); i++; }
                case ')' -> { tokens.add(new Token(TokenKind.RPAREN, ")", i)); i++; }
                case ',' -> { tokens.add(new Token(TokenKind.COMMA, ",", i)); i++; }
                case '+', '-', '*', '/', '^', '%' -> {
                    tokens.add(new Token(TokenKind.OP, String.valueOf(c), i)); i++;
                }
                default -> throw new IllegalArgumentException(
                    "Unexpected character '" + c + "' at position " + i);
            }
        }
        return tokens;
    }

    // ---- Parser (recursive descent) ----

    private static class Parser {
        List<Token> tokens;
        String source;
        int pos;

        Parser(List<Token> tokens, String source) { this.tokens = tokens; this.source = source; }

        Token peek() { return pos < tokens.size() ? tokens.get(pos) : new Token(TokenKind.EOF, "", source.length()); }
        Token next() { return pos < tokens.size() ? tokens.get(pos++) : peek(); }

        ASTNode parseExpression() {
            return parseComparison();
        }

        ASTNode parseComparison() {
            ASTNode left = parseAddSub();
            while (peek().kind == TokenKind.OP
                   && isComparison(peek().text)) {
                String op = next().text;
                ASTNode right = parseAddSub();
                left = new BinaryOpNode(left, op, right);
            }
            return left;
        }

        boolean isComparison(String op) {
            return op.equals(">") || op.equals("<") || op.equals(">=")
                || op.equals("<=") || op.equals("==") || op.equals("!=");
        }

        ASTNode parseAddSub() {
            ASTNode left = parseTerm();
            while (peek().kind == TokenKind.OP
                   && (peek().text.equals("+") || peek().text.equals("-"))) {
                String op = next().text;
                ASTNode right = parseTerm();
                left = new BinaryOpNode(left, op, right);
            }
            return left;
        }

        ASTNode parseTerm() {
            ASTNode left = parseFactor();
            while (peek().kind == TokenKind.OP
                   && (peek().text.equals("*") || peek().text.equals("/")
                       || peek().text.equals("%"))) {
                String op = next().text;
                ASTNode right = parseFactor();
                left = new BinaryOpNode(left, op, right);
            }
            return left;
        }

        ASTNode parseFactor() {
            if (peek().kind == TokenKind.OP && peek().text.equals("-")) {
                next();
                return new UnaryOpNode("-", parsePower());
            }
            if (peek().kind == TokenKind.OP && peek().text.equals("+")) {
                next();
                return parsePower();
            }
            return parsePower();
        }

        ASTNode parsePower() {
            ASTNode left = parsePrimary();
            if (peek().kind == TokenKind.OP && peek().text.equals("^")) {
                next();
                ASTNode right = parsePower(); // right-associative
                return new BinaryOpNode(left, "^", right);
            }
            return left;
        }

        ASTNode parsePrimary() {
            Token t = peek();
            if (t.kind == TokenKind.NUMBER) {
                next();
                return new NumberNode(Double.parseDouble(t.text));
            }
            if (t.kind == TokenKind.IDENT) {
                next();
                String name = t.text;
                // Check for function call
                if (peek().kind == TokenKind.LPAREN) {
                    next(); // consume '('
                    List<ASTNode> args = new ArrayList<>();
                    if (peek().kind != TokenKind.RPAREN) {
                        args.add(parseExpression());
                        while (peek().kind == TokenKind.COMMA) {
                            next();
                            args.add(parseExpression());
                        }
                    }
                    if (peek().kind != TokenKind.RPAREN) {
                        throw new IllegalArgumentException(
                            "Expected ')' after function arguments at " + peek().pos);
                    }
                    next(); // consume ')'
                    return new FunctionNode(name.toLowerCase(), args);
                }
                // Check for constant
                if (MathFormulaFunctions.isConstant(name)) {
                    return new NumberNode(MathFormulaFunctions.getConstant(name));
                }
                // Must be variable
                if (name.length() == 1 && (name.charAt(0) == 'x' || name.charAt(0) == 'z'
                    || name.charAt(0) == 'y')) {
                    return new VariableNode(name.charAt(0));
                }
                throw new IllegalArgumentException(
                    "Unknown identifier '" + name + "' at position " + t.pos);
            }
            if (t.kind == TokenKind.LPAREN) {
                next();
                ASTNode expr = parseExpression();
                if (peek().kind != TokenKind.RPAREN) {
                    throw new IllegalArgumentException(
                        "Expected ')' at position " + peek().pos);
                }
                next();
                return expr;
            }
            throw new IllegalArgumentException(
                "Unexpected token '" + t.text + "' at position " + t.pos);
        }
    }

    // ---- AST Nodes ----

    interface ASTNode {
        double eval(double x, double y, double z);
        default double eval2d(double x, double z) { return eval(x, 0, z); }
    }

    record NumberNode(double value) implements ASTNode {
        public double eval(double x, double y, double z) { return value; }
    }

    record VariableNode(char name) implements ASTNode {
        public double eval(double x, double y, double z) {
            return switch (name) {
                case 'y' -> y;
                case 'z' -> z;
                default -> x;
            };
        }
    }

    record BinaryOpNode(ASTNode left, String op, ASTNode right) implements ASTNode {
        public double eval(double x, double y, double z) {
            double l = left.eval(x, y, z);
            double r = right.eval(x, y, z);
            return switch (op) {
                case "+" -> l + r;
                case "-" -> l - r;
                case "*" -> l * r;
                case "/" -> l / r;
                case "%" -> l % r;
                case "^" -> Math.pow(l, r);
                case ">"  -> l > r ? 1 : 0;
                case "<"  -> l < r ? 1 : 0;
                case ">=" -> l >= r ? 1 : 0;
                case "<=" -> l <= r ? 1 : 0;
                case "==" -> l == r ? 1 : 0;
                case "!=" -> l != r ? 1 : 0;
                default -> 0;
            };
        }
    }

    record UnaryOpNode(String op, ASTNode operand) implements ASTNode {
        public double eval(double x, double y, double z) {
            double v = operand.eval(x, y, z);
            return "-".equals(op) ? -v : v;
        }
    }

    record FunctionNode(String name, List<ASTNode> args) implements ASTNode {
        public double eval(double x, double y, double z) {
            double[] values = new double[args.size()];
            for (int i = 0; i < args.size(); i++) {
                values[i] = args.get(i).eval(x, y, z);
            }
            MathFormulaFunctions.MathFunction fn = MathFormulaFunctions.get(name);
            if (fn == null) throw new IllegalArgumentException("Unknown function: " + name);
            return fn.apply(values);
        }
    }

    // ---- Compiled Expression ----

    public static class CompiledExpression {
        private final ASTNode root;
        private final String source;
        private final boolean hasY;

        CompiledExpression(ASTNode root, String source) {
            this.root = root;
            this.source = source;
            this.hasY = source.matches(".*\\by\\b.*");
        }

        public boolean is3D() { return hasY; }

        public double eval(double x, double z) {
            double result = root.eval(x, 0, z);
            if (!Double.isFinite(result)) return 0;
            return result;
        }

        public double eval3d(double x, double y, double z) {
            double result = root.eval(x, y, z);
            if (!Double.isFinite(result)) return 0;
            return result;
        }

        @Override
        public String toString() { return source; }
    }
}
