package ds;

public class PriorityQueue<T extends Comparable<T>> {
    private final MaxHeap<T> heap = new MaxHeap<>();

    public void enqueue(T item) { heap.insert(item); }
    public T dequeue() { return heap.extractMax(); }
    public T peek() { return heap.peek(); }
    public boolean isEmpty() { return heap.isEmpty(); }
    public int size() { return heap.size(); }
}