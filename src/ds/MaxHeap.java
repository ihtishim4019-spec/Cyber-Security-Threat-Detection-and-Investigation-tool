package ds;

import java.util.Arrays;

public class MaxHeap<T extends Comparable<T>> {
    private Object[] data = new Object[16];
    private int size;

    @SuppressWarnings("unchecked")
    private T at(int i) { return (T) data[i]; }

    private void swap(int a, int b) {
        Object t = data[a]; data[a] = data[b]; data[b] = t;
    }

    public void insert(T item) {
        if (size == data.length) data = Arrays.copyOf(data, size * 2);
        data[size] = item;
        int i = size++;
        while (i > 0 && at(i).compareTo(at((i - 1) / 2)) > 0) {
            swap(i, (i - 1) / 2);
            i = (i - 1) / 2;
        }
    }

    public T extractMax() {
        if (size == 0) throw new RuntimeException("The heap is empty");
        T max = at(0);
        data[0] = data[--size];
        data[size] = null;
        int i = 0;
        while (true) {
            int l = 2 * i + 1, r = 2 * i + 2, largest = i;
            if (l < size && at(l).compareTo(at(largest)) > 0) largest = l;
            if (r < size && at(r).compareTo(at(largest)) > 0) largest = r;
            if (largest == i) break;
            swap(i, largest);
            i = largest;
        }
        return max;
    }

    public T peek() {
        if (size == 0) throw new RuntimeException("Heap as empty");
        return at(0);
    }

    public boolean isEmpty() { return size == 0; }
    public int size() { return size; }
}