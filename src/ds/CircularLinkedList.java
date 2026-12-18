package ds;

import java.util.Iterator;

public class CircularLinkedList<T> implements Iterable<T> {
    private static class Node<T> {
        T data;
        Node<T> next;
        Node(T data) { this.data = data; }
    }

    private Node<T> tail;          // tail.next = head
    private int size;
    private final int maxSize;

    public CircularLinkedList(int maxSize) { this.maxSize = maxSize; }

    // When full, automatically remove the oldest log entry.
    public void add(T item) {
        if (size == maxSize) removeOldest();
        Node<T> n = new Node<>(item);
        if (tail == null) { tail = n; n.next = n; }
        else { n.next = tail.next; tail.next = n; tail = n; }
        size++;
    }

    public T removeOldest() {
        if (tail == null) throw new RuntimeException("The list is empty");
        Node<T> head = tail.next;
        T d = head.data;
        if (head == tail) tail = null;
        else tail.next = head.next;
        size--;
        return d;
    }

    public T getOldest() {
        if (tail == null) throw new RuntimeException("The list is empty");
        return tail.next.data;
    }

    public T getNewest() {
        if (tail == null) throw new RuntimeException("The list is empty");
        return tail.data;
    }

    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            Node<T> cur = (tail == null) ? null : tail.next;
            int count = 0;
            public boolean hasNext() { return count < size; }
            public T next() { T d = cur.data; cur = cur.next; count++; return d; }
        };
    }
}