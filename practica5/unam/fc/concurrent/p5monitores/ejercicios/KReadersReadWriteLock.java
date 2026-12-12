package unam.fc.concurrent.p5monitores.ejercicios;

/*
 * KReadersReadWriteLock.java
 *
 * Practica 5, Ejercicio 3.
 * Variante de SimpleReadWriteLock (Herlihy y Shavit, Cap. 8) en la que se cumple:
 *
 *   (a) Si un lector esta en su seccion critica, ningun escritor puede entrar
 *       a su propia seccion critica.
 *   (b) Si un escritor esta en su seccion critica, ningun escritor o lector
 *       puede entrar a su propia seccion critica.
 *   (c) A lo mas K lectores pueden estar simultaneamente en su seccion critica,
 *       donde K es un parametro del constructor.
 *
 * No es justo (igual que SimpleReadWriteLock): un escritor puede sufrir inanicion.
 */

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import unam.fc.concurrent.p5monitores.ReadWriteLock;

public class KReadersReadWriteLock implements ReadWriteLock {
    final int K;          // maximo de lectores simultaneos
    int readers;          // lectores activos
    boolean writer;       // escritor activo
    Lock lock;
    Condition condition;  // monitor global
    Lock readLock, writeLock;

    public KReadersReadWriteLock(int K) {
        if (K < 1) throw new IllegalArgumentException("K debe ser >= 1");
        this.K = K;
        writer = false;
        readers = 0;
        lock = new ReentrantLock();
        condition = lock.newCondition();
        readLock = new ReadLock();
        writeLock = new WriteLock();
    }

    public Lock readLock()  { return readLock; }
    public Lock writeLock() { return writeLock; }

    class ReadLock implements Lock {
        public void lock() {
            KReadersReadWriteLock.this.lock.lock();
            boolean interrupted = false;
            try {
                while (writer || readers == K) {   // escritor dentro o cupo lleno
                    try {
                        condition.await();
                    } catch (InterruptedException e) {
                        interrupted = true;
                    }
                }
                readers++;
            } finally {
                KReadersReadWriteLock.this.lock.unlock();
                if (interrupted) Thread.currentThread().interrupt();
            }
        }

        public void unlock() {
            KReadersReadWriteLock.this.lock.lock();
            try {
                readers--;
                // Siempre se avisa: si readers == 0 puede entrar un escritor,
                // y si readers == K-1 se libero un lugar para un lector que
                // dormia por cupo lleno. Ver la respuesta del ejercicio 3.
                condition.signalAll();
            } finally {
                KReadersReadWriteLock.this.lock.unlock();
            }
        }

        public void lockInterruptibly() { throw new UnsupportedOperationException(); }
        public boolean tryLock() { throw new UnsupportedOperationException(); }
        public boolean tryLock(long time, TimeUnit unit) { throw new UnsupportedOperationException(); }
        public Condition newCondition() { throw new UnsupportedOperationException(); }
    }

    class WriteLock implements Lock {
        public void lock() {
            KReadersReadWriteLock.this.lock.lock();
            boolean interrupted = false;
            try {
                while (readers > 0 || writer) {
                    try {
                        condition.await();
                    } catch (InterruptedException e) {
                        interrupted = true;
                    }
                }
                writer = true;
            } finally {
                KReadersReadWriteLock.this.lock.unlock();
                if (interrupted) Thread.currentThread().interrupt();
            }
        }

        public void unlock() {
            KReadersReadWriteLock.this.lock.lock();
            try {
                writer = false;
                condition.signalAll();
            } finally {
                KReadersReadWriteLock.this.lock.unlock();
            }
        }

        public void lockInterruptibly() { throw new UnsupportedOperationException(); }
        public boolean tryLock() { throw new UnsupportedOperationException(); }
        public boolean tryLock(long time, TimeUnit unit) { throw new UnsupportedOperationException(); }
        public Condition newCondition() { throw new UnsupportedOperationException(); }
    }
}
