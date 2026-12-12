package unam.fc.concurrent.p5monitores.ejercicios;

/*
 * MultiWriterReadWriteLock.java
 *
 * Practica 5, Ejercicio 2.
 * Variante de FifoReadWriteLock (Herlihy y Shavit, Cap. 8) en la que se cumple:
 *
 *   (a) Si un lector esta en su seccion critica, ningun escritor puede entrar
 *       a su propia seccion critica.
 *   (b) Si un escritor esta en su seccion critica, ningun LECTOR puede entrar
 *       a su propia seccion critica.
 *
 * Es decir, lectores y escritores se excluyen como grupos, pero varios
 * escritores pueden estar dentro al mismo tiempo (igual que varios lectores).
 *
 * Idea: se conserva el "levantar la mano" de FifoReadWriteLock, pero la bandera
 * boolean writer se cambia por un contador writers = escritores que estan
 * dentro o que ya levantaron la mano. Un escritor ya no espera a otros
 * escritores; solo espera a que salgan los lectores que estaban dentro.
 */

import java.util.concurrent.TimeUnit;
import unam.fc.concurrent.p5monitores.ReadWriteLock;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class MultiWriterReadWriteLock implements ReadWriteLock {
    int readAcquires;     // lectores que han entrado desde el inicio (solo sube)
    int readReleases;     // lectores que han salido desde el inicio (solo sube)
    int writers;          // escritores dentro + escritores con la mano levantada
    Lock lock;            // candado interno del monitor
    Condition condition;  // sala de espera unica
    Lock readLock, writeLock;

    public MultiWriterReadWriteLock() {
        readAcquires = 0;
        readReleases = 0;
        writers = 0;
        lock = new ReentrantLock();
        condition = lock.newCondition();
        readLock = new ReadLock();
        writeLock = new WriteLock();
    }

    public Lock readLock()  { return readLock; }
    public Lock writeLock() { return writeLock; }

    class ReadLock implements Lock {
        public void lock() {
            MultiWriterReadWriteLock.this.lock.lock();
            boolean interrupted = false;
            try {
                while (writers > 0) {              // hay escritor dentro o esperando
                    try {
                        condition.await();
                    } catch (InterruptedException e) {
                        interrupted = true;        // lock() no es interrumpible:
                    }                              // seguimos esperando
                }
                readAcquires++;
            } finally {
                MultiWriterReadWriteLock.this.lock.unlock();
                if (interrupted) Thread.currentThread().interrupt();
            }
        }

        public void unlock() {
            MultiWriterReadWriteLock.this.lock.lock();
            try {
                readReleases++;
                if (readAcquires == readReleases)  // salio el ultimo lector:
                    condition.signalAll();         // despierto a los escritores
            } finally {
                MultiWriterReadWriteLock.this.lock.unlock();
            }
        }

        public void lockInterruptibly() { throw new UnsupportedOperationException(); }
        public boolean tryLock() { throw new UnsupportedOperationException(); }
        public boolean tryLock(long time, TimeUnit unit) { throw new UnsupportedOperationException(); }
        public Condition newCondition() { throw new UnsupportedOperationException(); }
    }

    class WriteLock implements Lock {
        public void lock() {
            MultiWriterReadWriteLock.this.lock.lock();
            boolean interrupted = false;
            try {
                writers++;                                 // 1. levanto la mano (ya no espero a otros escritores)
                while (readAcquires != readReleases) {     // 2. espero a los lectores actuales
                    try {
                        condition.await();
                    } catch (InterruptedException e) {
                        interrupted = true;
                    }
                }
            } finally {
                MultiWriterReadWriteLock.this.lock.unlock();
                if (interrupted) Thread.currentThread().interrupt();
            }
        }

        public void unlock() {
            MultiWriterReadWriteLock.this.lock.lock();
            try {
                writers--;
                if (writers == 0)              // salio el ultimo escritor:
                    condition.signalAll();     // despierto a los lectores
            } finally {
                MultiWriterReadWriteLock.this.lock.unlock();
            }
        }

        public void lockInterruptibly() { throw new UnsupportedOperationException(); }
        public boolean tryLock() { throw new UnsupportedOperationException(); }
        public boolean tryLock(long time, TimeUnit unit) { throw new UnsupportedOperationException(); }
        public Condition newCondition() { throw new UnsupportedOperationException(); }
    }
}
