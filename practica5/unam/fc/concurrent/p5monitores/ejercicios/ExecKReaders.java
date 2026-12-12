package unam.fc.concurrent.p5monitores.ejercicios;

/*
 * ExecKReaders.java
 *
 * Practica 5, Ejercicio 3: programa de prueba de KReadersReadWriteLock.
 *
 * Parte 1 (prueba de estres): lectores y escritores entran muchas veces.
 *   Dentro de la seccion critica se revisa:
 *     lector   -> escritoresDentro == 0 y lectoresDentro <= K   (b) y (c)
 *     escritor -> lectoresDentro == 0 y escritoresDentro == 1   (a) y (b)
 *   Debe haber 0 violaciones y el maximo de lectores simultaneos debe ser K.
 *
 * Parte 2 (pregunta del ejercicio): ejecucion dirigida que muestra que NO basta
 *   con que ReadLock.unlock() llame a signalAll() solo cuando readers == 0.
 *   Se usa la variante SoloEnCero (identica, salvo por ese if) con K = 2:
 *     L1 y L2 entran (cupo lleno), L3 se duerme, L1 sale (readers = 1).
 *   Con SoloEnCero, L3 sigue dormido aunque hay un lugar libre.
 *   Con KReadersReadWriteLock, L3 entra.
 *
 * Uso: java -cp out unam.fc.concurrent.p5monitores.ejercicios.ExecKReaders [K] [lectores] [escritores] [rondas]
 */

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import unam.fc.concurrent.p5monitores.CountDownLatch;
import unam.fc.concurrent.p5monitores.ReadWriteLock;

public class ExecKReaders {
    static final AtomicInteger lectoresDentro   = new AtomicInteger(0);
    static final AtomicInteger escritoresDentro = new AtomicInteger(0);
    static final AtomicInteger maxLectores      = new AtomicInteger(0);
    static final AtomicInteger maxEscritores    = new AtomicInteger(0);
    static final AtomicInteger violaciones      = new AtomicInteger(0);

    // ------------------------------------------------------------------
    // Parte 1: prueba de estres
    // ------------------------------------------------------------------

    static void lector(ReadWriteLock rw, int K, int rondas, CountDownLatch salida) {
        String nombre = Thread.currentThread().getName();
        try { salida.await(); } catch (InterruptedException e) { return; }
        for (int i = 0; i < rondas; i++) {
            rw.readLock().lock();
            try {
                int dentro = lectoresDentro.incrementAndGet();
                maxLectores.accumulateAndGet(dentro, Math::max);
                if (dentro > K) {                                   // propiedad (c)
                    violaciones.incrementAndGet();
                    System.out.println("VIOLACION (c): " + nombre + " ve " + dentro + " lectores");
                }
                if (escritoresDentro.get() != 0) {                  // propiedad (b)
                    violaciones.incrementAndGet();
                    System.out.println("VIOLACION (b): " + nombre + " lee con escritor dentro");
                }
                Thread.sleep(1);
                lectoresDentro.decrementAndGet();
            } catch (InterruptedException e) {
                lectoresDentro.decrementAndGet();
                Thread.currentThread().interrupt();
            } finally {
                rw.readLock().unlock();
            }
        }
    }

    static void escritor(ReadWriteLock rw, int rondas, CountDownLatch salida) {
        String nombre = Thread.currentThread().getName();
        try { salida.await(); } catch (InterruptedException e) { return; }
        for (int i = 0; i < rondas; i++) {
            rw.writeLock().lock();
            try {
                int dentro = escritoresDentro.incrementAndGet();
                maxEscritores.accumulateAndGet(dentro, Math::max);
                if (dentro != 1) {                                  // propiedad (b)
                    violaciones.incrementAndGet();
                    System.out.println("VIOLACION (b): " + nombre + " con otro escritor dentro");
                }
                if (lectoresDentro.get() != 0) {                    // propiedad (a)
                    violaciones.incrementAndGet();
                    System.out.println("VIOLACION (a): " + nombre + " con lectores dentro");
                }
                Thread.sleep(1);
                escritoresDentro.decrementAndGet();
            } catch (InterruptedException e) {
                escritoresDentro.decrementAndGet();
                Thread.currentThread().interrupt();
            } finally {
                rw.writeLock().unlock();
            }
        }
    }

    static boolean pruebaEstres(int K, int numLectores, int numEscritores, int rondas)
            throws InterruptedException {
        ReadWriteLock rw = new KReadersReadWriteLock(K);
        CountDownLatch salida = new CountDownLatch(1);
        Thread[] hilos = new Thread[numLectores + numEscritores];
        for (int i = 0; i < numLectores; i++) {
            hilos[i] = new Thread(() -> lector(rw, K, rondas, salida), "Lector-" + i);
        }
        for (int i = 0; i < numEscritores; i++) {
            hilos[numLectores + i] = new Thread(() -> escritor(rw, rondas, salida), "Escritor-" + i);
        }
        for (Thread t : hilos) t.start();
        salida.countDown();
        for (Thread t : hilos) t.join();

        System.out.println("=== Parte 1: KReadersReadWriteLock, prueba de estres ===");
        System.out.println("K = " + K + ", lectores: " + numLectores + ", escritores: "
                + numEscritores + ", rondas por hilo: " + rondas);
        System.out.println("Maximo de lectores simultaneos:   " + maxLectores.get() + " (limite K = " + K + ")");
        System.out.println("Maximo de escritores simultaneos: " + maxEscritores.get());
        System.out.println("Violaciones de (a), (b) o (c): " + violaciones.get());
        boolean ok = violaciones.get() == 0 && maxLectores.get() <= K && maxEscritores.get() == 1;
        System.out.println(ok ? "OK" : "FALLO");
        return ok;
    }

    // ------------------------------------------------------------------
    // Parte 2: ejecucion dirigida para la pregunta del ejercicio 3
    // ------------------------------------------------------------------

    /** Igual que KReadersReadWriteLock pero solo avisa cuando readers == 0. */
    static class SoloEnCero implements ReadWriteLock {
        final int K;
        int readers;
        boolean writer;
        final Lock lock = new ReentrantLock();
        final Condition condition = lock.newCondition();
        final Lock readLock = new ReadLock(), writeLock = new WriteLock();

        SoloEnCero(int K) { this.K = K; }
        public Lock readLock()  { return readLock; }
        public Lock writeLock() { return writeLock; }

        class ReadLock extends SinUsar {
            public void lock() {
                lock.lock();
                try {
                    while (writer || readers == K) condition.awaitUninterruptibly();
                    readers++;
                } finally { lock.unlock(); }
            }
            public void unlock() {
                lock.lock();
                try {
                    readers--;
                    if (readers == 0) condition.signalAll();   // <- el if en cuestion
                } finally { lock.unlock(); }
            }
        }
        class WriteLock extends SinUsar {
            public void lock() {
                lock.lock();
                try {
                    while (readers > 0 || writer) condition.awaitUninterruptibly();
                    writer = true;
                } finally { lock.unlock(); }
            }
            public void unlock() {
                lock.lock();
                try { writer = false; condition.signalAll(); } finally { lock.unlock(); }
            }
        }
    }

    /** Metodos de Lock que no se usan. */
    static abstract class SinUsar implements Lock {
        public void lockInterruptibly() { throw new UnsupportedOperationException(); }
        public boolean tryLock() { throw new UnsupportedOperationException(); }
        public boolean tryLock(long t, TimeUnit u) { throw new UnsupportedOperationException(); }
        public Condition newCondition() { throw new UnsupportedOperationException(); }
    }

    /**
     * Escenario con K = 2:
     *   1. L1 y L2 entran (readers = 2 = K).
     *   2. L3 intenta entrar: cupo lleno, se duerme.
     *   3. L1 sale: readers = 1.
     *   4. Se espera 500 ms y se revisa si L3 logro entrar. L2 sigue dentro.
     * Devuelve true si L3 entro mientras L2 seguia dentro.
     */
    static boolean escenario(String titulo, ReadWriteLock rw) throws InterruptedException {
        System.out.println("--- " + titulo + " ---");
        AtomicBoolean l3Entro = new AtomicBoolean(false);
        CountDownLatch l1Sal = new CountDownLatch(1), l2Sal = new CountDownLatch(1);
        CountDownLatch l1Dentro = new CountDownLatch(1), l2Dentro = new CountDownLatch(1);

        Thread l1 = new Thread(() -> {
            rw.readLock().lock();
            try { System.out.println("  L1 entra"); l1Dentro.countDown(); l1Sal.await(); }
            catch (InterruptedException e) { }
            finally { rw.readLock().unlock(); System.out.println("  L1 sale"); }
        });
        Thread l2 = new Thread(() -> {
            rw.readLock().lock();
            try { System.out.println("  L2 entra"); l2Dentro.countDown(); l2Sal.await(); }
            catch (InterruptedException e) { }
            finally { rw.readLock().unlock(); System.out.println("  L2 sale"); }
        });
        Thread l3 = new Thread(() -> {
            System.out.println("  L3 intenta entrar (cupo lleno)");
            rw.readLock().lock();
            try { l3Entro.set(true); System.out.println("  L3 entra"); }
            finally { rw.readLock().unlock(); }
        });

        l1.start(); l2.start();
        l1Dentro.await(); l2Dentro.await();       // readers = 2 = K
        l3.start();
        Thread.sleep(200);                        // L3 ya esta dormido
        l1Sal.countDown(); l1.join();             // readers = 1: hay un lugar libre
        Thread.sleep(500);
        boolean resultado = l3Entro.get();
        System.out.println("  500 ms despues de que L1 salio, con L2 aun dentro: "
                + (resultado ? "L3 SI entro" : "L3 sigue DORMIDO aunque hay lugar"));
        l2Sal.countDown(); l2.join();             // readers = 0: ahora si hay signalAll
        l3.join();
        return resultado;
    }

    public static void main(String[] args) throws InterruptedException {
        int K             = args.length > 0 ? Integer.parseInt(args[0]) : 3;
        int numLectores   = args.length > 1 ? Integer.parseInt(args[1]) : 8;
        int numEscritores = args.length > 2 ? Integer.parseInt(args[2]) : 3;
        int rondas        = args.length > 3 ? Integer.parseInt(args[3]) : 200;

        pruebaEstres(K, numLectores, numEscritores, rondas);

        System.out.println();
        System.out.println("=== Parte 2: basta con signalAll() solo cuando readers == 0? (K = 2) ===");
        escenario("Variante SoloEnCero (signalAll solo si readers == 0)", new SoloEnCero(2));
        escenario("KReadersReadWriteLock (signalAll en cada unlock)", new KReadersReadWriteLock(2));
    }
}
