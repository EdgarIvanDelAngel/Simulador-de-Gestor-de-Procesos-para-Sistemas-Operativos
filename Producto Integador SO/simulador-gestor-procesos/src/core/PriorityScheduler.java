package core;

import java.util.*;

/**
 * Planificación por Prioridad — preemptivo.
 * Menor número = mayor prioridad (0 es máxima prioridad).
 * Incluye envejecimiento (aging) para evitar inanición.
 */
public class PriorityScheduler implements Scheduler {

    // Ordenado por priority ascendente (0 = más prioritario)
    private final PriorityQueue<PCB> readyQueue = new PriorityQueue<>(
        Comparator.comparingInt(PCB::getPriority)
    );

    // Cada cuántos ciclos de espera se incrementa la prioridad (aging)
    private static final int AGING_THRESHOLD = 3;
    private int cycleCount = 0;

    @Override public String getName() { return "Priority (preemptivo, con aging)"; }
    @Override public boolean isPreemptive() { return true; }

    @Override
    public synchronized void addProcess(PCB p) {
        readyQueue.add(p);
    }

    @Override
    public synchronized Optional<PCB> selectNext() {
        applyAging();
        return Optional.ofNullable(readyQueue.peek());
    }

    @Override
    public synchronized Optional<PCB> pollNext() {
        applyAging();
        return Optional.ofNullable(readyQueue.poll());
    }

    /**
     * Aging: cada AGING_THRESHOLD ciclos, mejora la prioridad de los procesos
     * en espera para evitar inanición.
     */
    private void applyAging() {
        cycleCount++;
        if (cycleCount % AGING_THRESHOLD == 0 && readyQueue.size() > 1) {
            List<PCB> list = new ArrayList<>(readyQueue);
            readyQueue.clear();
            for (PCB p : list) {
                int newPriority = Math.max(0, p.getPriority() - 1);
                p.setPriority(newPriority);
                readyQueue.add(p);
            }
        }
    }

    @Override
    public synchronized List<PCB> getReadyQueue() {
        List<PCB> list = new ArrayList<>(readyQueue);
        list.sort(Comparator.comparingInt(PCB::getPriority));
        return list;
    }
}
