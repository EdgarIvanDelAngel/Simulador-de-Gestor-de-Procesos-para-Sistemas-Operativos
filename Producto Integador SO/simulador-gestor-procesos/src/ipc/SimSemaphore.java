package ipc;

import java.util.concurrent.Semaphore;

/**
 * Semáforo para sincronización entre procesos (IPC).
 * Envuelve java.util.concurrent.Semaphore con logging y nombre.
 * Equivalente al Mutex/Arc de la especificación en Rust.
 */
public class SimSemaphore {

    private final String name;
    private final Semaphore semaphore;
    private volatile int currentValue;

    public SimSemaphore(String name, int initialPermits) {
        this.name         = name;
        this.semaphore    = new Semaphore(initialPermits, true); // fair=true
        this.currentValue = initialPermits;
    }

    /**
     * Wait / P / down — decrementa el semáforo (bloqueante).
     */
    public void acquire(int pid) throws InterruptedException {
        System.out.printf("[Semaphore:%s] PID %d -> wait() | valor actual: %d%n",
            name, pid, currentValue);
        semaphore.acquire();
        currentValue--;
        System.out.printf("[Semaphore:%s] PID %d adquirió | valor: %d%n",
            name, pid, currentValue);
    }

    /**
     * Signal / V / up — incrementa el semáforo.
     */
    public void release(int pid) {
        semaphore.release();
        currentValue++;
        System.out.printf("[Semaphore:%s] PID %d -> signal() | valor: %d%n",
            name, pid, currentValue);
    }

    /**
     * Intento no bloqueante. Retorna true si adquirió.
     */
    public boolean tryAcquire(int pid) {
        boolean ok = semaphore.tryAcquire();
        if (ok) currentValue--;
        System.out.printf("[Semaphore:%s] PID %d -> tryWait() = %s%n", name, pid, ok);
        return ok;
    }

    public int getValue()   { return currentValue; }
    public String getName() { return name; }

    @Override
    public String toString() {
        return String.format("Semaphore[%s | valor=%d | waiting=%d]",
            name, currentValue, semaphore.getQueueLength());
    }
}
