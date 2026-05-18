package core;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Process Control Block (PCB).
 * Contiene toda la información que el SO necesita para administrar un proceso.
 */
public class PCB {

    // Contador global para asignar PIDs únicos
    private static final AtomicInteger pidCounter = new AtomicInteger(1000);

    // ── Identificación ──────────────────────────────────────────────
    private final int pid;
    private final String name;

    // ── Estado ──────────────────────────────────────────────────────
    private volatile ProcessState state;

    // ── Planificación ───────────────────────────────────────────────
    private int priority;          // 0 = máxima prioridad
    private int burstTime;         // Tiempo de CPU requerido (ms simulados)
    private int remainingTime;     // Tiempo restante de CPU
    private int waitingTime;       // Tiempo acumulado en READY
    private int turnaroundTime;    // Tiempo total desde creación hasta terminación

    // ── Recursos ────────────────────────────────────────────────────
    private int memoryRequired;    // MB de memoria requeridos
    private boolean cpuAssigned;   // ¿Tiene CPU asignada?

    // ── Tiempo ──────────────────────────────────────────────────────
    private final long createdAt;  // Marca de tiempo de creación (ms)
    private long startTime;        // Primer instante en RUNNING
    private long endTime;          // Instante de terminación

    // ── Constructor ─────────────────────────────────────────────────
    public PCB(String name, int priority, int burstTime, int memoryRequired) {
        this.pid             = pidCounter.getAndIncrement();
        this.name            = name;
        this.priority        = priority;
        this.burstTime       = burstTime;
        this.remainingTime   = burstTime;
        this.memoryRequired  = memoryRequired;
        this.state           = ProcessState.NEW;
        this.createdAt       = System.currentTimeMillis();
        this.cpuAssigned     = false;
        this.waitingTime     = 0;
        this.turnaroundTime  = 0;
        this.startTime       = -1;
        this.endTime         = -1;
    }

    // ── Transiciones de estado ───────────────────────────────────────
    /**
     * Admite el proceso: NEW -> READY
     */
    public synchronized void admit() {
        requireState(ProcessState.NEW, "admit");
        this.state = ProcessState.READY;
    }

    /**
     * Despacha el proceso a CPU: READY -> RUNNING
     */
    public synchronized void dispatch() {
        requireState(ProcessState.READY, "dispatch");
        this.state = ProcessState.RUNNING;
        this.cpuAssigned = true;
        if (startTime == -1) {
            startTime = System.currentTimeMillis();
        }
    }

    /**
     * Interrumpe (preempt): RUNNING -> READY
     */
    public synchronized void preempt() {
        requireState(ProcessState.RUNNING, "preempt");
        this.state = ProcessState.READY;
        this.cpuAssigned = false;
    }

    /**
     * Bloquea el proceso: RUNNING -> BLOCKED
     */
    public synchronized void block() {
        requireState(ProcessState.RUNNING, "block");
        this.state = ProcessState.BLOCKED;
        this.cpuAssigned = false;
    }

    /**
     * Desbloquea el proceso: BLOCKED -> READY
     */
    public synchronized void unblock() {
        requireState(ProcessState.BLOCKED, "unblock");
        this.state = ProcessState.READY;
    }

    /**
     * Suspende el proceso: RUNNING -> SUSPENDED
     */
    public synchronized void suspend() {
        requireState(ProcessState.RUNNING, "suspend");
        this.state = ProcessState.SUSPENDED;
        this.cpuAssigned = false;
    }

    /**
     * Reanuda el proceso: SUSPENDED -> READY
     */
    public synchronized void resume() {
        requireState(ProcessState.SUSPENDED, "resume");
        this.state = ProcessState.READY;
    }

    /**
     * Termina el proceso desde cualquier estado activo.
     */
    public synchronized void terminate() {
        if (state == ProcessState.TERMINATED) return;
        this.state       = ProcessState.TERMINATED;
        this.cpuAssigned = false;
        this.endTime     = System.currentTimeMillis();
        long start       = (startTime == -1) ? createdAt : startTime;
        this.turnaroundTime = (int)(endTime - createdAt);
        this.waitingTime    = turnaroundTime - burstTime;
        if (this.waitingTime < 0) this.waitingTime = 0;
    }

    // ── Helpers ─────────────────────────────────────────────────────
    private void requireState(ProcessState expected, String op) {
        if (this.state != expected) {
            throw new IllegalStateException(
                String.format("[PCB] PID %d: operación '%s' inválida en estado %s", pid, op, state));
        }
    }

    /** Descuenta tiempo de CPU consumido; retorna true si terminó. */
    public synchronized boolean consumeCpu(int timeUnits) {
        if (state != ProcessState.RUNNING) return false;
        remainingTime -= timeUnits;
        if (remainingTime <= 0) {
            remainingTime = 0;
            return true; // burst completado
        }
        return false;
    }

    /** Acumula tiempo de espera mientras está en READY. */
    public synchronized void addWaitingTime(int units) {
        if (state == ProcessState.READY) {
            waitingTime += units;
        }
    }

    // ── Getters ─────────────────────────────────────────────────────
    public int getPid()             { return pid; }
    public String getName()         { return name; }
    public ProcessState getState()  { return state; }
    public int getPriority()        { return priority; }
    public int getBurstTime()       { return burstTime; }
    public int getRemainingTime()   { return remainingTime; }
    public int getWaitingTime()     { return waitingTime; }
    public int getTurnaroundTime()  { return turnaroundTime; }
    public int getMemoryRequired()  { return memoryRequired; }
    public boolean isCpuAssigned()  { return cpuAssigned; }
    public long getCreatedAt()      { return createdAt; }
    public long getStartTime()      { return startTime; }
    public long getEndTime()        { return endTime; }

    // ── Setters necesarios ───────────────────────────────────────────
    public void setPriority(int p)  { this.priority = p; }

    @Override
    public String toString() {
        return String.format(
            "PCB[PID=%d, Name=%-10s, State=%-10s, Priority=%d, Burst=%d, Remaining=%d, Mem=%dMB]",
            pid, name, state, priority, burstTime, remainingTime, memoryRequired);
    }
}
