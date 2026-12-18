package ds;

public class HashTable<K, V> {
    private static class Node<K, V> {
        K key; V value; Node<K, V> next;
        Node(K key, V value) { this.key = key; this.value = value; }
    }

    private Node<K, V>[] table;
    private int size;

    @SuppressWarnings("unchecked")
    public HashTable() { table = (Node<K, V>[]) new Node[16]; }

    private int index(K key) { return (key.hashCode() & 0x7fffffff) % table.length; }

    public void put(K key, V value) {
        int i = index(key);
        for (Node<K, V> n = table[i]; n != null; n = n.next) {
            if (n.key.equals(key)) { n.value = value; return; }
        }
        Node<K, V> node = new Node<>(key, value);
        node.next = table[i];
        table[i] = node;
        size++;
        if (size > table.length * 0.75) resize();
    }

    public V get(K key) {
        for (Node<K, V> n = table[index(key)]; n != null; n = n.next) {
            if (n.key.equals(key)) return n.value;
        }
        return null;
    }

    public boolean containsKey(K key) { return get(key) != null; }
    public int size() { return size; }

    @SuppressWarnings("unchecked")
    public void clear() {
        table = (Node<K, V>[]) new Node[16];
        size = 0;
    }

    @SuppressWarnings("unchecked")
    private void resize() {
        Node<K, V>[] old = table;
        table = (Node<K, V>[]) new Node[old.length * 2];
        size = 0;
        for (Node<K, V> head : old) {
            for (Node<K, V> n = head; n != null; n = n.next) put(n.key, n.value);
        }
    }
}