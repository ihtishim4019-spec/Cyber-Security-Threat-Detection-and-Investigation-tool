package ds;

public class BinaryTree<T> {
    public static class Node<T> {
        public T data;
        public Node<T> left, right;
        public Node(T data) { this.data = data; }
    }

    private Node<T> root;
    private int size;

    // Insert level by level from left to right.
    public void insert(T item) {
        Node<T> n = new Node<>(item);
        size++;
        if (root == null) { root = n; return; }
        Queue<Node<T>> q = new Queue<>();
        q.enqueue(root);
        while (!q.isEmpty()) {
            Node<T> cur = q.dequeue();
            if (cur.left == null) { cur.left = n; return; }
            q.enqueue(cur.left);
            if (cur.right == null) { cur.right = n; return; }
            q.enqueue(cur.right);
        }
    }

    public void preorder() { pre(root); System.out.println(); }
    private void pre(Node<T> n) {
        if (n == null) return;
        System.out.print(n.data + " ");
        pre(n.left); pre(n.right);
    }

    public void inorder() { in(root); System.out.println(); }
    private void in(Node<T> n) {
        if (n == null) return;
        in(n.left);
        System.out.print(n.data + " ");
        in(n.right);
    }

    public void postorder() { post(root); System.out.println(); }
    private void post(Node<T> n) {
        if (n == null) return;
        post(n.left); post(n.right);
        System.out.print(n.data + " ");
    }

    public int height() { return height(root); }
    private int height(Node<T> n) {
        if (n == null) return 0;
        return 1 + Math.max(height(n.left), height(n.right));
    }

    public Node<T> getRoot() { return root; }
    public int size() { return size; }

    public SinglyLinkedList<T> inorderList() {
        SinglyLinkedList<T> list = new SinglyLinkedList<>();
        inorderList(root, list);
        return list;
    }
    private void inorderList(Node<T> n, SinglyLinkedList<T> list) {
        if (n == null) return;
        inorderList(n.left, list); list.add(n.data); inorderList(n.right, list);
    }
    public SinglyLinkedList<T> preorderList() {
        SinglyLinkedList<T> list = new SinglyLinkedList<>();
        preorderList(root, list);
        return list;
    }
    private void preorderList(Node<T> n, SinglyLinkedList<T> list) {
        if (n == null) return;
        list.add(n.data); preorderList(n.left, list); preorderList(n.right, list);
    }
    public SinglyLinkedList<T> postorderList() {
        SinglyLinkedList<T> list = new SinglyLinkedList<>();
        postorderList(root, list);
        return list;
    }
    private void postorderList(Node<T> n, SinglyLinkedList<T> list) {
        if (n == null) return;
        postorderList(n.left, list); postorderList(n.right, list); list.add(n.data);
    }
    public SinglyLinkedList<T> toList() { return inorderList(); }
}