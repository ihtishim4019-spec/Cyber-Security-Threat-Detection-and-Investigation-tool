package defaultpackage;

import ds.*;
import model.*;

public class Phase2Test {
    public static void main(String[] args) {

        // 1) Doubly Linked List: investigation history
        System.out.println("--- Investigation History (aage se) ---");
        DoublyLinkedList<String> history = new DoublyLinkedList<>();
        history.addLast("Alert open kiya");
        history.addLast("IP check ki");
        history.addLast("Note add kiya");
        for (String s : history) System.out.println(s);
        System.out.println("--- Backward traversal ---");
        history.printBackward();

        // 2) Circular Linked List: retain only the last three logs
        System.out.println("\n--- Log Rotation (max 3) ---");
        CircularLinkedList<String> logs = new CircularLinkedList<>(3);
        for (int i = 1; i <= 5; i++) logs.add("Log " + i);
        for (String s : logs) System.out.println(s);

        // 3) Priority Queue: alerts
        System.out.println("\n--- Priority Queue ---");
        PriorityQueue<Alert> pq = new PriorityQueue<>();
        pq.enqueue(new Alert(1, "Unknown IP", Severity.MEDIUM, "203.0.113.5"));
        pq.enqueue(new Alert(2, "Brute force", Severity.CRITICAL, "10.0.0.66"));
        pq.enqueue(new Alert(3, "Port scan", Severity.HIGH, "172.16.5.9"));
        while (!pq.isEmpty()) System.out.println(pq.dequeue());

        // 4) Binary Tree traversals
        System.out.println("\n--- Binary Tree ---");
        BinaryTree<String> tree = new BinaryTree<>();
        tree.insert("Traffic Check");
        tree.insert("Failed Login?");
        tree.insert("Unknown IP?");
        tree.insert("Brute Force");
        tree.insert("Normal");
        System.out.print("Preorder: ");  tree.preorder();
        System.out.print("Inorder: ");   tree.inorder();
        System.out.print("Postorder: "); tree.postorder();

        // 5) Compare BST and AVL behavior for sorted inserts
        System.out.println("\n--- BST vs AVL (sorted insert 1 to 7) ---");
        BinarySearchTree<Integer> bst = new BinarySearchTree<>();
        AVLTree<Integer> avl = new AVLTree<>();
        for (int i = 1; i <= 7; i++) { bst.insert(i); avl.insert(i); }
        System.out.println("BST height: " + bst.height());
        System.out.println("AVL height: " + avl.height());
        System.out.println("AVL contains 5? " + avl.contains(5));

        // 6) Trie: IP prefix search
        System.out.println("\n--- Trie ---");
        Trie trie = new Trie();
        trie.insert("192.168.1.5");
        trie.insert("192.168.1.10");
        trie.insert("192.168.2.7");
        trie.insert("10.0.0.66");
        System.out.println("Search 10.0.0.66: " + trie.search("10.0.0.66"));
        System.out.println("Prefix 192.168.1.: ");
        for (String ip : trie.wordsWithPrefix("192.168.1.")) System.out.println("  " + ip);
    }
}