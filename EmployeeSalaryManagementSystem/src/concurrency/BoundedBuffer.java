package concurrency;

import java.util.ArrayDeque;
import java.util.Queue;

/** Generic fixed-size buffer for producer-consumer coordination using wait/notifyAll. */
public class BoundedBuffer<T> {
    private final Queue<T> items = new ArrayDeque<>();
    private final int capacity;
    private boolean closed;

    public BoundedBuffer(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("Capacity must be positive.");
        this.capacity = capacity;
    }

    public synchronized void put(T item) throws InterruptedException {
        while (items.size() == capacity) wait();
        if (closed) throw new IllegalStateException("Buffer is closed.");
        items.add(item);
        notifyAll();
    }

    /** Returns null once the buffer is closed and empty. */
    public synchronized T take() throws InterruptedException {
        while (items.isEmpty() && !closed) wait();
        T item = items.poll();
        notifyAll();
        return item;
    }

    /** Tells consumers that no more items will arrive. */
    public synchronized void close() {
        closed = true;
        notifyAll();
    }
}
