package ds;

public class CircularQueue<T> {
    private final Object[] data;
    private int front = 0, rear = -1, count = 0;

    public CircularQueue(int capacity) { data = new Object[capacity]; }

    public boolean enqueue(T item) {
        if (isFull()) return false;
        rear = (rear + 1) % data.length;
        data[rear] = item;
        count++;
        return true;
    }

    @SuppressWarnings("unchecked")
    public T dequeue() {
        if (isEmpty()) throw new RuntimeException("Buffer as empty");
        T item = (T) data[front];
        data[front] = null;
        front = (front + 1) % data.length;
        count--;
        return item;
    }

    public boolean isEmpty() { return count == 0; }
    public boolean isFull() { return count == data.length; }
    public int size() { return count; }

    @SuppressWarnings("unchecked")
    public T get(int index) {
        if (index < 0 || index >= count) throw new IndexOutOfBoundsException();
        return (T) data[(front + index) % data.length];
    }
}