package core;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Gestor principal de procesos.
 * Orquesta: creación, planificación, ejecución, bloqueo y terminación de procesos.
 */
public class ProcessManager {

    private final ResourceManager resources;
    private Scheduler scheduler;

    // Tabla de procesos: PID -> PCB
    private final Map<Integer, PCB> processTable = new ConcurrentHashMap<>();

    // Cola de nuevos procesos pendientes de admisión
    private final Queue<PCB> newQueue = new ConcurrentLinkedQueue<>();

    // Procesos actualmente en CPU (simulación)
    private final Map<Integer, Future<?>> runningTasks = new ConcurrentHashMap<>();

    private final ExecutorService executor = Executors.newFixedThreadPool(4);
    private final AtomicBoolean running = new AtomicBoolean(true);

    // Log de eventos
    private final List<String> eventLog = Collections.synchronizedList(new ArrayList<>());

    public ProcessManager(ResourceManager resources, Scheduler scheduler) {
        this.resources = resources;
        this.scheduler = scheduler;
        log("Gestor iniciado con algoritmo: " + scheduler.getName());
    }

    // ── Operaciones sobre procesos ────────────────────────────────────

    /**
     * Crea un nuevo proceso y lo agrega a la cola NEW.
     */
    public PCB createProcess(String name, int priority, int burstTime, int memoryMB) {
        PCB pcb = new PCB(name, priority, burstTime, memoryMB);
        processTable.put(pcb.getPid(), pcb);
        newQueue.add(pcb);
        log(String.format("Proceso creado: PID=%d Name=%s Priority=%d Burst=%dms Mem=%dMB",
            pcb.getPid(), name, priority, burstTime, memoryMB));
        return pcb;
    }

    /**
     * Admite todos los procesos en NEW -> READY si hay memoria disponible.
     */
    public void admitProcesses() {
        Iterator<PCB> it = newQueue.iterator();
        while (it.hasNext()) {
            PCB p = it.next();
            if (resources.allocateMemory(p)) {
                p.admit();
                scheduler.addProcess(p);
                it.remove();
                log("PID " + p.getPid() + " admitido -> READY");
            } else {
                log("PID " + p.getPid() + " en espera de memoria");
            }
        }
    }

    /**
     * Despacha el siguiente proceso según el algoritmo de planificación.
     * Simula la ejecución en un hilo separado.
     */
    public void dispatchNext() {
        Optional<PCB> opt = scheduler.pollNext();
        if (opt.isEmpty()) return;

        PCB p = opt.get();

        if (!resources.tryAssignCpu(p)) {
            // Sin CPU disponible: devolver a la cola
            log("PID " + p.getPid() + " sin CPU disponible, vuelve a READY");
            scheduler.addProcess(p);
            return;
        }

        log(String.format("Despachando PID %d (%s) | algoritmo: %s",
            p.getPid(), p.getName(), scheduler.getName()));

        Future<?> task = executor.submit(() -> simulateExecution(p));
        runningTasks.put(p.getPid(), task);
    }

    /**
     * Simula la ejecución de un proceso en CPU.
     */
    private void simulateExecution(PCB p) {
        int quantum = scheduler.getQuantum() > 0 ? scheduler.getQuantum() : p.getRemainingTime();

        try {
            // Simula tiempo de CPU (1ms simulado = 10ms real para demo rápida)
            int execTime = Math.min(quantum, p.getRemainingTime());
            Thread.sleep(execTime * 10L);

            boolean done = p.consumeCpu(execTime);

            if (done || p.getRemainingTime() <= 0) {
                // Proceso completó su burst
                resources.releaseCpu(p);
                resources.freeMemory(p);
                p.terminate();
                runningTasks.remove(p.getPid());
                log(String.format("PID %d (%s) TERMINADO | WT=%dms TAT=%dms",
                    p.getPid(), p.getName(), p.getWaitingTime(), p.getTurnaroundTime()));
            } else {
                // Round Robin: preempt y volver a la cola
                resources.releaseCpu(p);
                p.preempt();
                scheduler.addProcess(p);
                runningTasks.remove(p.getPid());
                log(String.format("PID %d preemptado, remaining=%dms, vuelve a READY",
                    p.getPid(), p.getRemainingTime()));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log("PID " + p.getPid() + " interrumpido");
        }
    }

    /**
     * Suspende un proceso en RUNNING.
     */
    public boolean suspendProcess(int pid) {
        PCB p = processTable.get(pid);
        if (p == null) { log("PID " + pid + " no encontrado"); return false; }
        if (p.getState() != ProcessState.RUNNING) {
            log("PID " + pid + " no está en RUNNING"); return false;
        }
        Future<?> task = runningTasks.get(pid);
        if (task != null) task.cancel(true);
        runningTasks.remove(pid);
        resources.releaseCpu(p);
        p.suspend();
        log("PID " + pid + " SUSPENDIDO");
        return true;
    }

    /**
     * Reanuda un proceso suspendido -> READY.
     */
    public boolean resumeProcess(int pid) {
        PCB p = processTable.get(pid);
        if (p == null || p.getState() != ProcessState.SUSPENDED) return false;
        p.resume();
        scheduler.addProcess(p);
        log("PID " + pid + " REANUDADO -> READY");
        return true;
    }

    /**
     * Termina forzosamente un proceso (kill).
     */
    public boolean killProcess(int pid) {
        PCB p = processTable.get(pid);
        if (p == null) { log("PID " + pid + " no encontrado"); return false; }
        if (p.getState() == ProcessState.TERMINATED) return false;

        Future<?> task = runningTasks.remove(pid);
        if (task != null) task.cancel(true);

        if (p.getState() == ProcessState.RUNNING || p.isCpuAssigned()) {
            resources.releaseCpu(p);
        }
        if (p.getState() != ProcessState.NEW) {
            resources.freeMemory(p);
        }
        p.terminate();
        log("PID " + pid + " TERMINADO forzosamente (kill)");
        return true;
    }

    /**
     * Bloquea un proceso (espera de recurso IPC).
     */
    public boolean blockProcess(int pid) {
        PCB p = processTable.get(pid);
        if (p == null || p.getState() != ProcessState.RUNNING) return false;
        Future<?> task = runningTasks.remove(pid);
        if (task != null) task.cancel(true);
        resources.releaseCpu(p);
        p.block();
        log("PID " + pid + " BLOQUEADO");
        return true;
    }

    /**
     * Desbloquea un proceso y lo devuelve a READY.
     */
    public boolean unblockProcess(int pid) {
        PCB p = processTable.get(pid);
        if (p == null || p.getState() != ProcessState.BLOCKED) return false;
        p.unblock();
        scheduler.addProcess(p);
        log("PID " + pid + " DESBLOQUEADO -> READY");
        return true;
    }

    // ── Cambio de algoritmo en caliente ──────────────────────────────

    public void setScheduler(Scheduler newScheduler) {
        // Mueve los procesos de la cola actual al nuevo planificador
        List<PCB> pending = scheduler.getReadyQueue();
        this.scheduler = newScheduler;
        pending.forEach(newScheduler::addProcess);
        log("Algoritmo cambiado a: " + newScheduler.getName());
    }

    // ── Consultas ─────────────────────────────────────────────────────

    public Map<Integer, PCB> getProcessTable()  { return Collections.unmodifiableMap(processTable); }
    public Scheduler getScheduler()             { return scheduler; }
    public ResourceManager getResources()       { return resources; }
    public List<String> getEventLog()           { return Collections.unmodifiableList(eventLog); }

    public List<PCB> getProcessesByState(ProcessState state) {
        List<PCB> result = new ArrayList<>();
        for (PCB p : processTable.values()) {
            if (p.getState() == state) result.add(p);
        }
        return result;
    }

    /** Estadísticas globales del simulador */
    public String globalStats() {
        List<PCB> terminated = getProcessesByState(ProcessState.TERMINATED);
        if (terminated.isEmpty()) return "Sin procesos terminados aún.";
        double avgWT  = terminated.stream().mapToInt(PCB::getWaitingTime).average().orElse(0);
        double avgTAT = terminated.stream().mapToInt(PCB::getTurnaroundTime).average().orElse(0);
        return String.format(
            "Procesos terminados: %d | Avg Waiting Time: %.1fms | Avg Turnaround: %.1fms",
            terminated.size(), avgWT, avgTAT);
    }

    public void shutdown() {
        running.set(false);
        executor.shutdownNow();
        log("Gestor de procesos detenido.");
    }

    private void log(String msg) {
        String entry = "[ProcessManager] " + msg;
        System.out.println(entry);
        eventLog.add(entry);
    }
}
