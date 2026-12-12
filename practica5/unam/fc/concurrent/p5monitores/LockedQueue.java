package unam.fc.concurrent.p5monitores;

/*
 * LockedQueue.java
 *
 * Monitor con dos variables de condicion: cola acotada de productores/consumidores.
 * Tomado de la Practica 5 (Monitores: candados y condiciones), Computo Concurrente 2026.
 *
 * Basado en "The Art of Multiprocessor Programming", Herlihy y Shavit, Cap. 8.
 */

import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class LockedQueue<T> {
    final Lock lock = new ReentrantLock();
    final Condition notFull  = lock.newCondition();
    final Condition notEmpty = lock.newCondition();
    final T[] items;
    int tail, head, count;

    @SuppressWarnings("unchecked")
    public LockedQueue(int capacity) {
        items = (T[]) new Object[capacity];
        head = 0;
        tail = 0;
        count = 0;
    }

    public void enq(T x) throws InterruptedException {
        lock.lock();
        try {
            while (count == items.length)
                notFull.await();               // duerme productor
            items[tail] = x;
            if (++tail == items.length) tail = 0;
            ++count;
            notEmpty.signal();                 // avisa consumidor
        } finally { lock.unlock(); }
    }

    public T deq() throws InterruptedException {
        lock.lock();
        try {
            while (count == 0)
                notEmpty.await();              // duerme consumidor
            T x = items[head];
            if (++head == items.length) head = 0;
            --count;
            notFull.signal();                  // avisa productor
            return x;
        } finally { lock.unlock(); }
    }
}
