package ds;

import java.util.Iterator;

public class DoublyLinkedList<T> implements Iterable<T> {
    private static class Node<T> {
        T data;
        Node<T> prev, next;
        Node(T data) { this.data = data; }
    }

    private Node<T> head, tail;
    private int size;

    public void addLast(T item) {
        Node<T> n = new Node<>(item);
        if (tail == null) head = tail = n;
        else { tail.next = n; n.prev = tail; tail = n; }
        size++;
    }

    public void addFirst(T item) {
        Node<T> n = new Node<>(item);
        if (head == null) head = tail = n;
        else { n.next = head; head.prev = n; head = n; }
        size++;
    }

    public T removeFirst() {
        if (head == null) throw new RuntimeException("The list is empty");
        T d = head.data;
        head = head.next;
        if (head == null) tail = null; else head.prev = null;
        size--;
        return d;
    }

    public T removeLast() {
        if (tail == null) throw new RuntimeException("The list is empty");
        T d = tail.data;
        tail = tail.prev;
        if (tail == null) head = null; else tail.next = null;
        size--;
        return d;
    }

    public T getFirst() {
        if (head == null) throw new RuntimeException("The list is empty");
        return head.data;
    }

    public T getLast() {
        if (tail == null) throw new RuntimeException("The list is empty");
        return tail.data;
    }

    /** Returns the item at index, or throws if the index is outside the list. */
    public T get(int index) {
        if (index < 0 || index >= size) throw new IndexOutOfBoundsException();
        Node<T> cur = index < size / 2 ? head : tail;
        if (index < size / 2) {
            for (int i = 0; i < index; i++) cur = cur.next;
        } else {
            for (int i = size - 1; i > index; i--) cur = cur.prev;
        }
        return cur.data;
    }

    public void printBackward() {
        for (Node<T> c = tail; c != null; c = c.prev) System.out.println(c.data);
    }

    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }

    public void clear() {
        head = tail = null;
        size = 0;
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            Node<T> cur = head;
            public boolean hasNext() { return cur != null; }
            public T next() { T d = cur.data; cur = cur.next; return d; }
        };
    }
}