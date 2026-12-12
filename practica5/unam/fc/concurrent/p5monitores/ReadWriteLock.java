package unam.fc.concurrent.p5monitores;

/*
 * ReadWriteLock.java
 *
 * Interfaz de un candado de lectores/escritores.
 * Tomada de la Practica 5 (Monitores: candados y condiciones), Computo Concurrente 2026.
 */

import java.util.concurrent.locks.Lock;

public interface ReadWriteLock {
    Lock readLock();
    Lock writeLock();
}
