package com.projectpilot.service;

import org.springframework.stereotype.Component;
import java.util.*;

@Component
public class FormulaEngine {

    // Security limits
    private static final int MAX_FORMULA_LENGTH = 10000;
    private static final int MAX_RECURSION_DEPTH = 50;
    private static final long EXECUTION_TIMEOUT_MS = 5000;

    // evaluate a formula expression with given field values
    public Object evaluate(String formula, Map<String, Object> fieldValues) {
        if (formula == null || formula.trim().isEmpty()) return null;

        // Check formula length
        if (formula.length() > MAX_FORMULA_LENGTH) {
            throw new RuntimeException("公式长度超过限制: " + MAX_FORMULA_LENGTH + " 字符");
        }

        // Execute with timeout
        final Object[] result = new Object[1];
        final Exception[] exception = new Exception[1];

        Thread executionThread = new Thread(() -> {
            try {
                Parser parser = new Parser(formula, fieldValues, MAX_RECURSION_DEPTH);
                result[0] = parser.parseExpression();
            } catch (Exception e) {
                exception[0] = e;
            }
        });

        executionThread.start();
        try {
            executionThread.join(EXECUTION_TIMEOUT_MS);
            if (executionThread.isAlive()) {
                executionThread.interrupt();
                throw new RuntimeException("公式执行超时: " + EXECUTION_TIMEOUT_MS + "ms");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("公式执行被中断");
        }

        if (exception[0] != null) {
            throw new RuntimeException("公式执行错误: " + exception[0].getMessage(), exception[0]);
        }

        return result[0];
    }

    // Extract all field references from a formula
    public List<String> extractFieldReferences(String formula) {
        List<String> refs = new ArrayList<>();
        if (formula == null) return refs;
        int i = 0;
        while (i < formula.length()) {
            if (formula.charAt(i) == '{') {
                int end = formula.indexOf('}', i);
                if (end > i) {
                    refs.add(formula.substring(i + 1, end));
                    i = end + 1;
                } else {
                    i++;
                }
            } else {
                i++;
            }
        }
        return refs;
    }

    // Inner recursive descent parser class
    private static class Parser {
        private final String formula;
        private final Map<String, Object> fieldValues;
        private int pos;
        private int depth;
        private final int maxDepth;

        Parser(String formula, Map<String, Object> fieldValues, int maxDepth) {
            this.formula = formula.trim();
            this.fieldValues = fieldValues != null ? fieldValues : Collections.emptyMap();
            this.pos = 0;
            this.depth = 0;
            this.maxDepth = maxDepth;
        }

        private void checkDepth() {
            if (depth > maxDepth) {
                throw new RuntimeException("公式递归深度超过限制: " + maxDepth);
            }
        }

        // Parse full expression (handles + and -)
        Object parseExpression() {
            depth++;
            checkDepth();
            try {
                Object left = parseTerm();
            while (pos < formula.length()) {
                skipWhitespace();
                if (pos >= formula.length()) break;
                char c = formula.charAt(pos);
                if (c == '+' || c == '-') {
                    pos++;
                    Object right = parseTerm();
                    if (c == '+') {
                        // String concatenation if either side is string
                        if (left instanceof String || right instanceof String) {
                            left = toString(left) + toString(right);
                        } else {
                            left = toDouble(left) + toDouble(right);
                        }
                    } else {
                        left = toDouble(left) - toDouble(right);
                    }
                } else {
                    break;
                }
            }
            return left;
            } finally {
                depth--;
            }
        }

        // Parse term (handles * and /)
        Object parseTerm() {
            depth++;
            checkDepth();
            try {
                Object left = parseComparison();
            while (pos < formula.length()) {
                skipWhitespace();
                if (pos >= formula.length()) break;
                char c = formula.charAt(pos);
                if (c == '*' || c == '/') {
                    pos++;
                    Object right = parseComparison();
                    if (c == '*') {
                        left = toDouble(left) * toDouble(right);
                    } else {
                        double divisor = toDouble(right);
                        if (divisor == 0) throw new RuntimeException("除零错误");
                        left = toDouble(left) / divisor;
                    }
                } else {
                    break;
                }
            }
            return left;
            } finally {
                depth--;
            }
        }

        // Parse comparison (handles >, <, >=, <=, ==, !=)
        Object parseComparison() {
            depth++;
            checkDepth();
            try {
                Object left = parsePrimary();
            skipWhitespace();
            if (pos < formula.length()) {
                String op = null;
                if (pos + 1 < formula.length()) {
                    String twoChar = formula.substring(pos, pos + 2);
                    if (twoChar.equals(">=") || twoChar.equals("<=") || twoChar.equals("==") || twoChar.equals("!=")) {
                        op = twoChar;
                        pos += 2;
                    }
                }
                if (op == null && pos < formula.length()) {
                    char c = formula.charAt(pos);
                    if (c == '>' || c == '<') {
                        op = String.valueOf(c);
                        pos++;
                    }
                }
                if (op != null) {
                    Object right = parsePrimary();
                    double l = toDouble(left);
                    double r = toDouble(right);
                    switch (op) {
                        case ">": return l > r;
                        case "<": return l < r;
                        case ">=": return l >= r;
                        case "<=": return l <= r;
                        case "==": return Objects.equals(toString(left), toString(right));
                        case "!=": return !Objects.equals(toString(left), toString(right));
                        default: return left;
                    }
                }
            }
            return left;
            } finally {
                depth--;
            }
        }

        // Parse primary: numbers, strings, field refs, function calls, parenthesized expressions
        Object parsePrimary() {
            skipWhitespace();
            if (pos >= formula.length()) return 0.0;

            char c = formula.charAt(pos);

            // Negative number
            if (c == '-' && pos + 1 < formula.length() && (Character.isDigit(formula.charAt(pos + 1)) || formula.charAt(pos + 1) == '.')) {
                pos++;
                Object num = parseNumber();
                return -toDouble(num);
            }

            // Parenthesized expression
            if (c == '(') {
                pos++;
                Object result = parseExpression();
                skipWhitespace();
                if (pos < formula.length() && formula.charAt(pos) == ')') pos++;
                return result;
            }

            // String literal
            if (c == '"' || c == '\'') {
                return parseString();
            }

            // Field reference {field_key}
            if (c == '{') {
                return parseFieldRef();
            }

            // Number
            if (Character.isDigit(c) || c == '.') {
                return parseNumber();
            }

            // Function call or boolean
            if (Character.isLetter(c)) {
                return parseFunctionOrKeyword();
            }

            pos++;
            return 0.0;
        }

        Object parseNumber() {
            int start = pos;
            while (pos < formula.length() && (Character.isDigit(formula.charAt(pos)) || formula.charAt(pos) == '.')) {
                pos++;
            }
            return Double.parseDouble(formula.substring(start, pos));
        }

        String parseString() {
            char quote = formula.charAt(pos);
            pos++;
            StringBuilder sb = new StringBuilder();
            while (pos < formula.length() && formula.charAt(pos) != quote) {
                if (formula.charAt(pos) == '\\' && pos + 1 < formula.length()) {
                    pos++;
                }
                sb.append(formula.charAt(pos));
                pos++;
            }
            if (pos < formula.length()) pos++; // skip closing quote
            return sb.toString();
        }

        Object parseFieldRef() {
            pos++; // skip {
            int start = pos;
            while (pos < formula.length() && formula.charAt(pos) != '}') pos++;
            String fieldKey = formula.substring(start, pos);
            if (pos < formula.length()) pos++; // skip }
            return fieldValues.getOrDefault(fieldKey, null);
        }

        Object parseFunctionOrKeyword() {
            int start = pos;
            while (pos < formula.length() && (Character.isLetterOrDigit(formula.charAt(pos)) || formula.charAt(pos) == '_')) {
                pos++;
            }
            String name = formula.substring(start, pos).toUpperCase();

            // Boolean keywords
            if (name.equals("TRUE")) return true;
            if (name.equals("FALSE")) return false;

            skipWhitespace();

            // Function call
            if (pos < formula.length() && formula.charAt(pos) == '(') {
                pos++; // skip (
                List<Object> args = new ArrayList<>();
                while (pos < formula.length() && formula.charAt(pos) != ')') {
                    skipWhitespace();
                    if (formula.charAt(pos) == ',') {
                        pos++;
                        continue;
                    }
                    if (formula.charAt(pos) == ')') break;
                    args.add(parseExpression());
                    skipWhitespace();
                }
                if (pos < formula.length()) pos++; // skip )
                return evaluateFunction(name, args);
            }

            return 0.0;
        }

        Object evaluateFunction(String name, List<Object> args) {
            switch (name) {
                case "SUM": {
                    double sum = 0;
                    for (Object arg : args) sum += toDouble(arg);
                    return sum;
                }
                case "AVG": {
                    if (args.isEmpty()) return 0.0;
                    double sum = 0;
                    int count = 0;
                    for (Object arg : args) {
                        if (arg != null) { sum += toDouble(arg); count++; }
                    }
                    return count > 0 ? sum / count : 0.0;
                }
                case "MIN": {
                    double min = Double.MAX_VALUE;
                    for (Object arg : args) {
                        double v = toDouble(arg);
                        if (v < min) min = v;
                    }
                    return args.isEmpty() ? 0.0 : min;
                }
                case "MAX": {
                    double max = -Double.MAX_VALUE;
                    for (Object arg : args) {
                        double v = toDouble(arg);
                        if (v > max) max = v;
                    }
                    return args.isEmpty() ? 0.0 : max;
                }
                case "COUNT": {
                    int count = 0;
                    for (Object arg : args) {
                        if (arg != null && !toString(arg).isEmpty()) count++;
                    }
                    return (double) count;
                }
                case "IF": {
                    if (args.size() < 2) throw new RuntimeException("IF函数需要至少2个参数");
                    boolean condition;
                    Object condVal = args.get(0);
                    if (condVal instanceof Boolean) {
                        condition = (Boolean) condVal;
                    } else {
                        condition = toDouble(condVal) != 0;
                    }
                    if (condition) {
                        return args.get(1);
                    } else {
                        return args.size() > 2 ? args.get(2) : null;
                    }
                }
                case "CONCAT": {
                    StringBuilder sb = new StringBuilder();
                    for (Object arg : args) sb.append(toString(arg));
                    return sb.toString();
                }
                default:
                    throw new RuntimeException("未知函数: " + name);
            }
        }

        void skipWhitespace() {
            while (pos < formula.length() && Character.isWhitespace(formula.charAt(pos))) pos++;
        }

        static double toDouble(Object val) {
            if (val == null) return 0.0;
            if (val instanceof Number) return ((Number) val).doubleValue();
            if (val instanceof Boolean) return ((Boolean) val) ? 1.0 : 0.0;
            try {
                return Double.parseDouble(val.toString().trim());
            } catch (NumberFormatException e) {
                // Log conversion failure for debugging
                System.err.println("警告: 类型转换失败，值 '" + val + "' 无法转换为数字，返回 0.0");
                return 0.0;
            }
        }

        static String toString(Object val) {
            if (val == null) return "";
            if (val instanceof Double) {
                double d = (Double) val;
                if (d == Math.floor(d) && !Double.isInfinite(d)) {
                    return String.valueOf((long) d);
                }
            }
            return val.toString();
        }
    }
}
