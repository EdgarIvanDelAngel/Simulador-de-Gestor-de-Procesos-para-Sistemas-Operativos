package core;

import java.util.*;

/**
 * Shortest Job First (SJF) — no preemptivo.
 * Selecciona siempre el proceso con menor burst de CPU restante.
 */
public class SJFScheduler implements Scheduler {

    // Ordenado por remainingTime ascendente
    private final PriorityQueue<PCB> readyQueue = new PriorityQueue<>(
        Comparator.comparingInt(PCB::getRemainingTime)
    );

    @Override public String getName() { return "SJF (Shortest Job First)"; }
    @Override public boolean isPreemptive() { return false; }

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
        List<PCB> list = new ArrayList<>(readyQueue);
        list.sort(Comparator.comparingInt(PCB::getRemainingTime));
        return list;
    }
}
