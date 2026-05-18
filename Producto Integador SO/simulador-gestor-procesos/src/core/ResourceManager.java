package core;

import java.util.concurrent.Semaphore;

/**
 * Gestor de recursos: CPU (núcleos) y memoria RAM.
 * Usa semáforos para controlar acceso concurrente.
 */
public class ResourceManager {

    private final int totalCpuCores;
    private final int totalMemoryMB;

    private int availableCpuCores;
    private int availableMemoryMB;

    private final Semaphore cpuSemaphore;
    private final Object memLock = new Object();

    public ResourceManager(int cpuCores, int memoryMB) {
        this.totalCpuCores    = cpuCores;
        this.totalMemoryMB    = memoryMB;
        this.availableCpuCores = cpuCores;
        this.availableMemoryMB = memoryMB;
        this.cpuSemaphore     = new Semaphore(cpuCores, true);
    }

    // ── CPU ──────────────────────────────────────────────────────────

    /**
     * Asigna un núcleo de CPU al proceso (bloqueante si no hay disponibles).
     */
    public boolean assignCpu(PCB process) {
        try {
            cpuSemaphore.acquire();
            synchronized (this) { availableCpuCores--; }
            process.dispatch();
            log("CPU asignada a PID " + process.getPid() + " (" + process.getName() + ")");
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Asignación no bloqueante: retorna false si no hay CPU disponible.
     */
    public boolean tryAssignCpu(PCB process) {
        if (cpuSemaphore.tryAcquire()) {
            synchronized (this) { availableCpuCores--; }
            process.dispatch();
            log("CPU asignada (try) a PID " + process.getPid());
            return true;
        }
        return false;
    }

    /**
     * Libera el núcleo de CPU ocupado por el proceso.
     */
    public void releaseCpu(PCB process) {
        cpuSemaphore.release();
        synchronized (this) { availableCpuCores++; }
        log("CPU liberada por PID " + process.getPid());
    }

    // ── Memoria ──────────────────────────────────────────────────────

    /**
     * Reserva memoria para el proceso. Retorna false si no hay suficiente.
     */
    public boolean allocateMemory(PCB process) {
        synchronized (memLock) {
            if (availableMemoryMB >= process.getMemoryRequired()) {
                availableMemoryMB -= process.getMemoryRequired();
                log(String.format("Memoria asignada: %dMB a PID %d (disponible: %dMB)",
                    process.getMemoryRequired(), process.getPid(), availableMemoryMB));
                return true;
            }
            log(String.format("Sin memoria para PID %d (necesita %dMB, disponible %dMB)",
                process.getPid(), process.getMemoryRequired(), availableMemoryMB));
            return false;
        }
    }

    /**
     * Libera la memoria que tenía reservada el proceso.
     */
    public void freeMemory(PCB process) {
        synchronized (memLock) {
            availableMemoryMB += process.getMemoryRequired();
            log(String.format("Memoria liberada: %dMB de PID %d (disponible: %dMB)",
                process.getMemoryRequired(), process.getPid(), availableMemoryMB));
        }
    }

    // ── Consultas ────────────────────────────────────────────────────

    public synchronized int getAvailableCpuCores()  { return availableCpuCores; }
    public synchronized int getAvailableMemoryMB()  { return availableMemoryMB; }
    public int getTotalCpuCores()                   { return totalCpuCores; }
    public int getTotalMemoryMB()                   { return totalMemoryMB; }
    public int getUsedMemoryMB()                    { return totalMemoryMB - availableMemoryMB; }
    public int getUsedCpuCores()                    { return totalCpuCores - availableCpuCores; }

    public String statusReport() {
        return String.format(
            "Recursos -> CPU: %d/%d núcleos libres | Memoria: %dMB/%dMB disponibles",
            availableCpuCores, totalCpuCores, availableMemoryMB, totalMemoryMB);
    }

    private void log(String msg) {
        System.out.println("[ResourceManager] " + msg);
    }
}
