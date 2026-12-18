package ds;

public class Trie {
    private static class Node {
        Node[] children = new Node[128];
        boolean end;
    }

    private final Node root = new Node();

    public void clear() {
        for (int i = 0; i < root.children.length; i++) root.children[i] = null;
        root.end = false;
    }

    public void insert(String word) {
        Node cur = root;
        for (char c : word.toCharArray()) {
            if (c >= 128) throw new IllegalArgumentException("Only ASCII characters are allowed");
            if (cur.children[c] == null) cur.children[c] = new Node();
            cur = cur.children[c];
        }
        cur.end = true;
    }

    public boolean search(String word) {
        Node n = find(word);
        return n != null && n.end;
    }

    public boolean startsWith(String prefix) { return find(prefix) != null; }

    private Node find(String s) {
        Node cur = root;
        for (char c : s.toCharArray()) {
            if (c >= 128 || cur.children[c] == null) return null;
            cur = cur.children[c];
        }
        return cur;
    }

    public SinglyLinkedList<String> wordsWithPrefix(String prefix) {
        SinglyLinkedList<String> result = new SinglyLinkedList<>();
        Node n = find(prefix);
        if (n != null) collect(n, new StringBuilder(prefix), result);
        return result;
    }

    private void collect(Node n, StringBuilder sb, SinglyLinkedList<String> result) {
        if (n.end) result.add(sb.toString());
        for (int i = 0; i < 128; i++) {
            if (n.children[i] != null) {
                sb.append((char) i);
                collect(n.children[i], sb, result);
                sb.deleteCharAt(sb.length() - 1);
            }
        }
    }
}