package engine;

import ds.HashTable;
import ds.Stack;

public class ExpressionTree {
    private static class Node {
        char value;
        Node left, right;
        Node(char value) { this.value = value; }
    }

    private Node root;

    public void buildFromPostfix(String postfix) {
        Stack<Node> st = new Stack<>();
        for (char c : postfix.toCharArray()) {
            Node n = new Node(c);
            if (!Character.isLetterOrDigit(c)) {
                n.right = st.pop();
                n.left = st.pop();
            }
            st.push(n);
        }
        root = st.pop();
        if (!st.isEmpty()) throw new RuntimeException("Invalid expression");
    }

    public int evaluate(HashTable<String, Integer> vars) { return eval(root, vars); }

    private int eval(Node n, HashTable<String, Integer> vars) {
        if (Character.isLetterOrDigit(n.value)) return ExpressionEvaluator.operandValue(n.value, vars);
        return ExpressionEvaluator.apply(n.value, eval(n.left, vars), eval(n.right, vars));
    }

    public String toInfix() { return infix(root); }
    private String infix(Node n) {
        if (n.left == null && n.right == null) return String.valueOf(n.value);
        return "(" + infix(n.left) + n.value + infix(n.right) + ")";
    }

    public String toPrefix() { return prefix(root); }
    private String prefix(Node n) {
        if (n == null) return "";
        return n.value + prefix(n.left) + prefix(n.right);
    }

    public String toPostfix() { return postfix(root); }
    private String postfix(Node n) {
        if (n == null) return "";
        return postfix(n.left) + postfix(n.right) + n.value;
    }

    public int height() { return height(root); }
    private int height(Node n) {
        if (n == null) return 0;
        return 1 + Math.max(height(n.left), height(n.right));
    }

    // Print the tree rotated 90 degrees, with the root in the middle.
    public void printTree() { print(root, 0); }
    private void print(Node n, int level) {
        if (n == null) return;
        print(n.right, level + 1);
        System.out.println("    ".repeat(level) + n.value);
        print(n.left, level + 1);
    }

    public String treeAsText() {
        StringBuilder out = new StringBuilder();
        text(root, 0, out);
        return out.toString();
    }
    private void text(Node n, int level, StringBuilder out) {
        if (n == null) return;
        text(n.right, level + 1, out);
        for (int i = 0; i < level; i++) out.append("    ");
        out.append(n.value).append("\n");
        text(n.left, level + 1, out);
    }
}