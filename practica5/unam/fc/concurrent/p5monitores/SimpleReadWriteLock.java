package unam.fc.concurrent.p5monitores;

/*
 * SimpleReadWriteLock.java
 *
 * Candado de lectores/escritores con un monitor global.
 * Tomado de la Practica 5 (Monitores: candados y condiciones), Computo Concurrente 2026.
 *
 * Basado en "The Art of Multiprocessor Programming", Herlihy y Shavit, Cap. 8.
 *
 * NOTA: en el enunciado se omiten los metodos restantes de la interfaz Lock y el
 * manejo de InterruptedException. Aqui se incluyen para que la clase compile tal cual;
 * los metodos no usados lanzan UnsupportedOperationException.
 */

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class SimpleReadWriteLock implements ReadWriteLock {
    int readers;          // lectores activos
    boolean writer;       // escritor activo
    Lock lock;
    Condition condition;  // monitor global
    Lock readLock, writeLock;

    public SimpleReadWriteLock() {
        writer = false;
        readers = 0;
        lock = new ReentrantLock();
        readLock = new ReadLock();
        writeLock = new WriteLock();
        condition = lock.newCondition();
    }

    public Lock readLock()  { return readLock; }
    public Lock writeLock() { return writeLock; }

    class ReadLock implements Lock {
        public void lock() {
            SimpleReadWriteLock.this.lock.lock();
            try {
                while (writer) condition.await();
                readers++;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally { SimpleReadWriteLock.this.lock.unlock(); }
        }

        public void unlock() {
            SimpleReadWriteLock.this.lock.lock();
            try {
                readers--;
                if (readers == 0) condition.signalAll();
            } finally { SimpleReadWriteLock.this.lock.unlock(); }
        }

        // demas metodos de Lock omitidos en el enunciado
        public void lockInterruptibly() { throw new UnsupportedOperationException(); }
        public boolean tryLock() { throw new UnsupportedOperationException(); }
        public boolean tryLock(long time, TimeUnit unit) { throw new UnsupportedOperationException(); }
        public Condition newCondition() { throw new UnsupportedOperationException(); }
    }

    class WriteLock implements Lock {
        public void lock() {
            SimpleReadWriteLock.this.lock.lock();
            try {
                while (readers > 0 || writer) condition.await();
                writer = true;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally { SimpleReadWriteLock.this.lock.unlock(); }
        }

        public void unlock() {
            SimpleReadWriteLock.this.lock.lock();
            try {
                writer = false;
                condition.signalAll();
            } finally { SimpleReadWriteLock.this.lock.unlock(); }
        }

        // demas metodos de Lock omitidos en el enunciado
        public void lockInterruptibly() { throw new UnsupportedOperationException(); }
        public boolean tryLock() { throw new UnsupportedOperationException(); }
        public boolean tryLock(long time, TimeUnit unit) { throw new UnsupportedOperationException(); }
        public Condition newCondition() { throw new UnsupportedOperationException(); }
    }
}
