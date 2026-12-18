package ds;

import java.util.Iterator;

public class SinglyLinkedList<T> implements Iterable<T> {
    private static class Node<T> {
        T data;
        Node<T> next;
        Node(T data) { this.data = data; }
    }

    private Node<T> head, tail;
    private int size;

    public void add(T item) {
        Node<T> node = new Node<>(item);
        if (head == null) head = tail = node;
        else { tail.next = node; tail = node; }
        size++;
    }

    public T get(int index) {
        if (index < 0 || index >= size) throw new IndexOutOfBoundsException();
        Node<T> cur = head;
        for (int i = 0; i < index; i++) cur = cur.next;
        return cur.data;
    }

    public T removeFirst() {
        if (head == null) throw new IllegalStateException("The list is empty");
        T item = head.data;
        head = head.next;
        if (head == null) tail = null;
        size--;
        return item;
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