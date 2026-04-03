package ca.mcgill.ecse420.a3;

import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.atomic.AtomicInteger;

public class BoundedTwoLockQueue<T> {
    private final T[] items;
    private volatile int head = 0;
    private volatile int tail = 0;

    private final ReentrantLock enqLock = new ReentrantLock();
    private final ReentrantLock deqLock = new ReentrantLock();

    private final Condition notFull = enqLock.newCondition();
    private final Condition notEmpty = deqLock.newCondition();

    private final AtomicInteger count = new AtomicInteger(0);
    private final int capacity;

    @SuppressWarnings("unchecked")
    public BoundedTwoLockQueue(int capacity) {
        this.capacity = capacity;
        this.items = (T[]) new Object[capacity];
    }

    public void enqueue(T item) throws InterruptedException {
        boolean shouldSignalNotEmpty = false;
        enqLock.lock();
        try {
            while (count.get() == capacity) {
                notFull.await();
            }
            items[tail] = item;
            tail = (tail + 1) % capacity;
            
            // If the queue was empty before this, we need to wake up consumers
            if (count.getAndIncrement() == 0) {
                shouldSignalNotEmpty = true;
            }
        } finally {
            enqLock.unlock();
        }

        // Only grab deqLock if we actually need to wake someone up
        if (shouldSignalNotEmpty) {
            deqLock.lock();
            try {
                notEmpty.signalAll();
            } finally {
                deqLock.unlock();
            }
        }
    }

    public T dequeue() throws InterruptedException {
        T item;
        boolean shouldSignalNotFull = false;
        deqLock.lock();
        try {
            while (count.get() == 0) {
                notEmpty.await();
            }
            item = items[head];
            items[head] = null; // Good practice for GC
            head = (head + 1) % capacity;
            
            // If the queue was full before this, we need to wake up producers
            if (count.getAndDecrement() == capacity) {
                shouldSignalNotFull = true;
            }
        } finally {
            deqLock.unlock();
        }

        // Only grab enqLock if we actually need to wake someone up
        if (shouldSignalNotFull) {
            enqLock.lock();
            try {
                notFull.signalAll();
            } finally {
                enqLock.unlock();
            }
        }
        return item;
    }
}

// Example usage
class BoundedQueueExample {
    public static void main(String[] args) {
        BoundedTwoLockQueue<String> queue = new BoundedTwoLockQueue<>(5);

        // Producer thread - adds items to the queue
        Thread producer = new Thread(() -> {
            try {
                for (int i = 1; i <= 10; i++) {
                    String item = "Item " + i;
                    queue.enqueue(item);
                    System.out.println("Produced: " + item);
                    Thread.sleep(100); // Simulate work
                }
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }, "Producer");

        // Consumer thread - removes items from the queue
        Thread consumer = new Thread(() -> {
            try {
                for (int i = 1; i <= 10; i++) {
                    String item = queue.dequeue();
                    System.out.println("Consumed: " + item);
                    Thread.sleep(200); // Simulate work
                }
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }, "Consumer");

        producer.start();
        consumer.start();

        try {
            producer.join();
            consumer.join();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        System.out.println("Done!");
    }
}