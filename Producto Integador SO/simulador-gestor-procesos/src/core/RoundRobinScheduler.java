package core;

import java.util.*;

/**
 * Round Robin (RR) — preemptivo con quantum configurable.
 * Cada proceso recibe un quantum de CPU; si no termina, vuelve al final de la cola.
 */
public class RoundRobinScheduler implements Scheduler {

    private final Queue<PCB> readyQueue = new LinkedList<>();
    private final int quantum; // ms simulados por turno

    public RoundRobinScheduler(int quantumMs) {
        if (quantumMs <= 0) throw new IllegalArgumentException("Quantum debe ser > 0");
        this.quantum = quantumMs;
    }

    @Override public String getName() { return "Round Robin (quantum=" + quantum + "ms)"; }
    @Override public boolean isPreemptive() { return true; }
    @Override public int getQuantum() { return quantum; }

    @Override
    public synchronized void addProcess(PCB p) {
        readyQueue.add(p);
    }

    @Override
    public synchronized Optional<PCB> selectNext() {
        return Optional.ofNullable(readyQueue.peek());
    }

    @Override
    public synchronized Optional<PCB> pollNext() {
        return Optional.ofNullable(readyQueue.poll());
    }

    @Override
    public synchronized List<PCB> getReadyQueue() {
        return new ArrayList<>(readyQueue);
    }
}
