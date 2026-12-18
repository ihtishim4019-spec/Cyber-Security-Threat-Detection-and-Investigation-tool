package engine;

import ds.HashTable;
import ds.Stack;

public class ExpressionEvaluator {

    // Digits are used directly; letters are read from the variable table.
    public static int operandValue(char c, HashTable<String, Integer> vars) {
        if (Character.isDigit(c)) return c - '0';
        Integer v = (vars == null) ? null : vars.get(String.valueOf(c));
        if (v == null) throw new RuntimeException("No value provided for: " + c);
        return v;
    }

    public static int apply(char op, int a, int b) {
        switch (op) {
            case '+': return a + b;
            case '-': return a - b;
            case '*': return a * b;
            case '/':
                if (b == 0) throw new RuntimeException("Division by zero is not allowed");
                return a / b;
            case '^':
                int result = 1;
                for (int i = 0; i < b; i++) result *= a;
                return result;
            case '&': return (a != 0 && b != 0) ? 1 : 0;
            case '|': return (a != 0 || b != 0) ? 1 : 0;
            default: throw new RuntimeException("Invalid operator: " + op);
        }
    }

    public static int evaluatePostfix(String postfix, HashTable<String, Integer> vars) {
        Stack<Integer> st = new Stack<>();
        for (char c : postfix.toCharArray()) {
            if (Character.isLetterOrDigit(c)) {
                st.push(operandValue(c, vars));
            } else {
                int b = st.pop();
                int a = st.pop();
                st.push(apply(c, a, b));
            }
        }
        return st.pop();
    }

    public static int evaluatePrefix(String prefix, HashTable<String, Integer> vars) {
        Stack<Integer> st = new Stack<>();
        for (int i = prefix.length() - 1; i >= 0; i--) {
            char c = prefix.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                st.push(operandValue(c, vars));
            } else {
                int a = st.pop();
                int b = st.pop();
                st.push(apply(c, a, b));
            }
        }
        return st.pop();
    }
}