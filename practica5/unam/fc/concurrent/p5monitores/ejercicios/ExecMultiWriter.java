package unam.fc.concurrent.p5monitores.ejercicios;

/*
 * ExecMultiWriter.java
 *
 * Practica 5, Ejercicio 2: programa de prueba de MultiWriterReadWriteLock.
 *
 * Lanza lectores y escritores que entran muchas veces a su seccion critica.
 * Dentro de la seccion critica cada hilo:
 *   - incrementa el contador de su tipo (lectoresDentro o escritoresDentro),
 *   - revisa la propiedad que le toca:
 *       lector  -> escritoresDentro debe ser 0   (propiedad b)
 *       escritor-> lectoresDentro debe ser 0     (propiedad a)
 *   - registra el maximo de escritores simultaneos observado,
 *   - duerme un poco para provocar traslapes,
 *   - decrementa su contador y sale.
 *
 * Al final imprime el numero de violaciones (debe ser 0) y el maximo de
 * escritores que coexistieron (debe ser > 1).
 *
 * Uso: java -cp out unam.fc.concurrent.p5monitores.ejercicios.ExecMultiWriter [lectores] [escritores] [rondas]
 */

import java.util.concurrent.atomic.AtomicInteger;
import unam.fc.concurrent.p5monitores.CountDownLatch;
import unam.fc.concurrent.p5monitores.ReadWriteLock;

public class ExecMultiWriter {
    static final AtomicInteger lectoresDentro   = new AtomicInteger(0);
    static final AtomicInteger escritoresDentro = new AtomicInteger(0);
    static final AtomicInteger maxEscritores    = new AtomicInteger(0);
    static final AtomicInteger maxLectores      = new AtomicInteger(0);
    static final AtomicInteger violaciones      = new AtomicInteger(0);
    static final AtomicInteger entradasLector   = new AtomicInteger(0);
    static final AtomicInteger entradasEscritor = new AtomicInteger(0);

    static void actualizaMax(AtomicInteger max, int valor) {
        max.accumulateAndGet(valor, Math::max);
    }

    static void lector(ReadWriteLock rw, int rondas, CountDownLatch salida) {
        String nombre = Thread.currentThread().getName();
        try { salida.await(); } catch (InterruptedException e) { return; }
        for (int i = 0; i < rondas; i++) {
            rw.readLock().lock();                 // lock() va ANTES del try
            try {
                int dentro = lectoresDentro.incrementAndGet();
                actualizaMax(maxLectores, dentro);
                entradasLector.incrementAndGet();
                if (escritoresDentro.get() != 0) {          // propiedad (b)
                    violaciones.incrementAndGet();
                    System.out.println("VIOLACION (b): " + nombre + " lee con escritores dentro");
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
                actualizaMax(maxEscritores, dentro);
                entradasEscritor.incrementAndGet();
                if (lectoresDentro.get() != 0) {            // propiedad (a)
                    violaciones.incrementAndGet();
                    System.out.println("VIOLACION (a): " + nombre + " escribe con lectores dentro");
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

    public static void main(String[] args) throws InterruptedException {
        int numLectores   = args.length > 0 ? Integer.parseInt(args[0]) : 6;
        int numEscritores = args.length > 1 ? Integer.parseInt(args[1]) : 6;
        int rondas        = args.length > 2 ? Integer.parseInt(args[2]) : 200;

        ReadWriteLock rw = new MultiWriterReadWriteLock();
        CountDownLatch salida = new CountDownLatch(1);   // todos arrancan juntos
        Thread[] hilos = new Thread[numLectores + numEscritores];

        // se intercalan lectores y escritores
        int l = 0, w = 0;
        for (int i = 0; i < hilos.length; i++) {
            if ((i % 2 == 0 && l < numLectores) || w == numEscritores) {
                String nombre = "Lector-" + (l++);
                hilos[i] = new Thread(() -> lector(rw, rondas, salida), nombre);
            } else {
                String nombre = "Escritor-" + (w++);
                hilos[i] = new Thread(() -> escritor(rw, rondas, salida), nombre);
            }
            hilos[i].start();
        }

        long inicio = System.currentTimeMillis();
        salida.countDown();
        for (Thread t : hilos) t.join();
        long fin = System.currentTimeMillis();

        System.out.println("=== MultiWriterReadWriteLock (Ejercicio 2) ===");
        System.out.println("Lectores: " + numLectores + ", escritores: " + numEscritores
                + ", rondas por hilo: " + rondas);
        System.out.println("Entradas de lectores:   " + entradasLector.get());
        System.out.println("Entradas de escritores: " + entradasEscritor.get());
        System.out.println("Maximo de lectores simultaneos:   " + maxLectores.get());
        System.out.println("Maximo de escritores simultaneos: " + maxEscritores.get());
        System.out.println("Violaciones de (a) o (b): " + violaciones.get());
        System.out.println("Tiempo: " + (fin - inicio) + " ms");
        System.out.println(violaciones.get() == 0 && maxEscritores.get() > 1
                ? "OK: se cumplen (a) y (b) y coexistieron varios escritores."
                : "FALLO");
    }
}
