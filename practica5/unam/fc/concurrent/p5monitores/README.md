# Práctica 5 – Monitores: Candados y Condiciones

## Estructura

```
practica5/
└── unam/fc/concurrent/p5monitores/
    ├── README.md
    ├── Concurrente_P5.pdf
    ├── ReadWriteLock.java                  
    ├── CountDownLatch.java                 
    ├── FifoReadWriteLock.java               
    ├── SimpleReadWriteLock.java              
    ├── LockedQueue.java                    
    ├── ExecReadersWriters.java             
    └── ejercicios/
        ├── MultiWriterReadWriteLock.java   ← Ejercicio 2 (monitor)
        ├── ExecMultiWriter.java            ← Ejercicio 2 (programa de prueba)
        ├── KReadersReadWriteLock.java      ← Ejercicio 3 (monitor)
        └── ExecKReaders.java               ← Ejercicio 3 (programa de prueba)
```

El Ejercicio 1 es teórico y su respuesta está en el reporte.

## Compilar (Java 21 LTS)

Desde la carpeta `practica5`:

```
javac --release 21 -d out unam/fc/concurrent/p5monitores/*.java unam/fc/concurrent/p5monitores/ejercicios/*.java
```

## Ejecutar

Ejercicio 2:

```
java -cp out unam.fc.concurrent.p5monitores.ejercicios.ExecMultiWriter
```

Ejercicio 3:

```
java -cp out unam.fc.concurrent.p5monitores.ejercicios.ExecKReaders
```

Los argumentos son opcionales. `ExecMultiWriter` recibe
`[lectores] [escritores] [rondas]` (por omisión 6, 6 y 200) y
`ExecKReaders` recibe `[K] [lectores] [escritores] [rondas]`
(por omisión 3, 8, 3 y 200). Por ejemplo:

```
java -cp out unam.fc.concurrent.p5monitores.ejercicios.ExecMultiWriter 8 8 100
```