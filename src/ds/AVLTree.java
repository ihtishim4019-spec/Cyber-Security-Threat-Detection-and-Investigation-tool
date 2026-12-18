package ds;

public class AVLTree<T extends Comparable<T>> {
    private static class Node<T> {
        T data;
        Node<T> left, right;
        int height = 1;
        Node(T data) { this.data = data; }
    }

    private Node<T> root;
    private int size;

    private int h(Node<T> n) { return n == null ? 0 : n.height; }
    private void update(Node<T> n) { n.height = 1 + Math.max(h(n.left), h(n.right)); }
    private int balance(Node<T> n) { return n == null ? 0 : h(n.left) - h(n.right); }

    private Node<T> rotateRight(Node<T> y) {
        Node<T> x = y.left;
        y.left = x.right;
        x.right = y;
        update(y); update(x);
        return x;
    }

    private Node<T> rotateLeft(Node<T> x) {
        Node<T> y = x.right;
        x.right = y.left;
        y.left = x;
        update(x); update(y);
        return y;
    }

    public void insert(T item) { root = insert(root, item); }
    private Node<T> insert(Node<T> n, T item) {
        if (n == null) { size++; return new Node<>(item); }
        int c = item.compareTo(n.data);
        if (c < 0) n.left = insert(n.left, item);
        else if (c > 0) n.right = insert(n.right, item);
        else return n;

        update(n);
        int b = balance(n);

        if (b > 1 && item.compareTo(n.left.data) < 0) return rotateRight(n);      // Left-Left
        if (b < -1 && item.compareTo(n.right.data) > 0) return rotateLeft(n);     // Right-Right
        if (b > 1 && item.compareTo(n.left.data) > 0) {                           // Left-Right
            n.left = rotateLeft(n.left);
            return rotateRight(n);
        }
        if (b < -1 && item.compareTo(n.right.data) < 0) {                         // Right-Left
            n.right = rotateRight(n.right);
            return rotateLeft(n);
        }
        return n;
    }

    public boolean contains(T item) {
        Node<T> cur = root;
        while (cur != null) {
            int c = item.compareTo(cur.data);
            if (c == 0) return true;
            cur = (c < 0) ? cur.left : cur.right;
        }
        return false;
    }

    public void inorder() { in(root); }
    private void in(Node<T> n) {
        if (n == null) return;
        in(n.left);
        System.out.println(n.data);
        in(n.right);
    }

    public int height() { return h(root); }
    public int size() { return size; }

    public void clear() {
        root = null;
        size = 0;
    }

    public SinglyLinkedList<T> toList() {
        SinglyLinkedList<T> list = new SinglyLinkedList<>();
        inList(root, list);
        return list;
    }
    private void inList(Node<T> n, SinglyLinkedList<T> list) {
        if (n == null) return;
        inList(n.left, list); list.add(n.data); inList(n.right, list);
    }
}