package ds;

public class BinarySearchTree<T extends Comparable<T>> {
    private static class Node<T> {
        T data;
        Node<T> left, right;
        Node(T data) { this.data = data; }
    }

    private Node<T> root;
    private int size;

    public void insert(T item) { root = insert(root, item); }
    private Node<T> insert(Node<T> n, T item) {
        if (n == null) { size++; return new Node<>(item); }
        int c = item.compareTo(n.data);
        if (c < 0) n.left = insert(n.left, item);
        else if (c > 0) n.right = insert(n.right, item);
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

    public void delete(T item) { root = delete(root, item); }
    private Node<T> delete(Node<T> n, T item) {
        if (n == null) return null;
        int c = item.compareTo(n.data);
        if (c < 0) n.left = delete(n.left, item);
        else if (c > 0) n.right = delete(n.right, item);
        else {
            size--;
            if (n.left == null) return n.right;
            if (n.right == null) return n.left;
            Node<T> m = n.right;
            while (m.left != null) m = m.left;
            n.data = m.data;
            size++;
            n.right = delete(n.right, m.data);
        }
        return n;
    }

    public void inorder() { in(root); }
    private void in(Node<T> n) {
        if (n == null) return;
        in(n.left);
        System.out.println(n.data);
        in(n.right);
    }

    public int height() { return height(root); }
    private int height(Node<T> n) {
        if (n == null) return 0;
        return 1 + Math.max(height(n.left), height(n.right));
    }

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