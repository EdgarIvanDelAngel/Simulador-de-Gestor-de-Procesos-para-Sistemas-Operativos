package core;

import java.util.*;

/**
 * First-Come First-Served (FCFS) — no preemptivo.
 * Los procesos se atienden en el orden en que llegan a la cola de listos.
 */
public class FCFSScheduler implements Scheduler {

    private final Queue<PCB> readyQueue = new LinkedList<>();

    @Override public String getName() { return "FCFS (First-Come First-Served)"; }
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
        return new ArrayList<>(readyQueue);
    }
}
