package core;

/**
 * Estados posibles de un proceso en el simulador.
 * Diagrama de transiciones:
 *   NEW -> READY -> RUNNING -> TERMINATED
 *                     |
 *                  BLOCKED (esperando recurso/IPC)
 *                     |
 *                  READY  (recurso liberado)
 *                  RUNNING -> SUSPENDED (voluntario)
 */
public enum ProcessState {
    NEW,        // Proceso recién creado, aún no admitido
    READY,      // Listo para ejecutarse, esperando CPU
    RUNNING,    // Ejecutándose en CPU
    BLOCKED,    // Bloqueado esperando un recurso o IPC
    SUSPENDED,  // Suspendido voluntariamente
    TERMINATED  // Terminado (normal o forzado)
}
