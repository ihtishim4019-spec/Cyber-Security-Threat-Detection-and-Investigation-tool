package engine;

import ds.Stack;

public class ExpressionConverter {

    // Operators: | (OR) < & (AND) < + - < * / < ^ (power)
    public static int precedence(char c) {
        switch (c) {
            case '|': return 1;
            case '&': return 2;
            case '+': case '-': return 3;
            case '*': case '/': return 4;
            case '^': return 5;
            default: return -1;
        }
    }

    public static boolean isOperator(char c) { return precedence(c) > 0; }

    public static String infixToPostfix(String infix) {
        return convert(infix, false);
    }

    public static String infixToPrefix(String infix) {
        StringBuilder rev = new StringBuilder();
        for (int i = infix.length() - 1; i >= 0; i--) {
            char c = infix.charAt(i);
            if (c == '(') rev.append(')');
            else if (c == ')') rev.append('(');
            else rev.append(c);
        }
        String post = convert(rev.toString(), true);
        return new StringBuilder(post).reverse().toString();
    }

    private static String convert(String expr, boolean forPrefix) {
        StringBuilder out = new StringBuilder();
        Stack<Character> st = new Stack<>();

        for (char c : expr.toCharArray()) {
            if (c == ' ') continue;

            if (Character.isLetterOrDigit(c)) {
                out.append(c);
            } else if (c == '(') {
                st.push(c);
            } else if (c == ')') {
                while (!st.isEmpty() && st.peek() != '(') out.append(st.pop());
                if (st.isEmpty()) throw new RuntimeException("Unbalanced brackets");
                st.pop();
            } else if (isOperator(c)) {
                while (!st.isEmpty() && st.peek() != '(') {
                    int top = precedence(st.peek());
                    int cur = precedence(c);
                    boolean pop = forPrefix
                            ? (top > cur || (top == cur && c == '^'))
                            : (top > cur || (top == cur && c != '^'));
                    if (!pop) break;
                    out.append(st.pop());
                }
                st.push(c);
            } else {
                throw new RuntimeException("Invalid character: " + c);
            }
        }

        while (!st.isEmpty()) {
            char t = st.pop();
            if (t == '(') throw new RuntimeException("Unbalanced brackets");
            out.append(t);
        }
        return out.toString();
    }
}