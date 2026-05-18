package core;

import java.util.List;
import java.util.Optional;

/**
 * Interfaz común para todos los algoritmos de planificación.
 */
public interface Scheduler {

    /** Nombre del algoritmo */
    String getName();

    /** Agrega un proceso a la cola de listos */
    void addProcess(PCB process);

    /** Selecciona el siguiente proceso a ejecutar (sin removerlo aún) */
    Optional<PCB> selectNext();

    /** Selecciona y remueve el siguiente proceso */
    Optional<PCB> pollNext();

    /** Retorna snapshot de la cola de listos (sin modificarla) */
    List<PCB> getReadyQueue();

    /** Informa si el algoritmo es preemptivo */
    boolean isPreemptive();

    /** Quantum en ms (solo aplicable a Round Robin; 0 para los demás) */
    default int getQuantum() { return 0; }
}
