package ipc;

/**
 * Demostración del patrón Productor-Consumidor usando canal IPC y semáforos.
 * Ilustra sincronización entre procesos concurrentes.
 */
public class ProducerConsumerDemo {

    private static final int BUFFER_SIZE = 5;
    private static final int NUM_ITEMS   = 10;

    private final MessageChannel channel;
    private final SimSemaphore   empty;   // espacios vacíos en el buffer
    private final SimSemaphore   full;    // elementos disponibles para consumir
    private final SimSemaphore   mutex;   // acceso exclusivo al buffer

    public ProducerConsumerDemo() {
        this.channel = new MessageChannel("buffer-PC", BUFFER_SIZE);
        this.empty   = new SimSemaphore("empty", BUFFER_SIZE);
        this.full    = new SimSemaphore("full",  0);
        this.mutex   = new SimSemaphore("mutex", 1);
    }

    public void run() {
        System.out.println("\n=== DEMO: Productor-Consumidor (IPC) ===");
        System.out.printf("Buffer: %d slots | Items a producir: %d%n%n", BUFFER_SIZE, NUM_ITEMS);

        // PID simulados
        int producerPid = 2001;
        int consumerPid = 2002;

        Thread producer = new Thread(() -> {
            for (int i = 1; i <= NUM_ITEMS; i++) {
                try {
                    empty.acquire(producerPid);   // espera espacio
                    mutex.acquire(producerPid);   // sección crítica

                    Message msg = new Message(producerPid, consumerPid, "item-" + i);
                    channel.send(msg);

                    mutex.release(producerPid);
                    full.release(producerPid);    // señala ítem disponible

                    Thread.sleep(150);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            System.out.println("[Productor PID=" + producerPid + "] Terminó de producir.");
        }, "Productor");

        Thread consumer = new Thread(() -> {
            for (int i = 1; i <= NUM_ITEMS; i++) {
                try {
                    full.acquire(consumerPid);    // espera ítem
                    mutex.acquire(consumerPid);   // sección crítica

                    Message msg = channel.receive();
                    System.out.printf("[Consumidor PID=%d] Procesando: %s%n",
                        consumerPid, msg.getContent());

                    mutex.release(consumerPid);
                    empty.release(consumerPid);   // señala espacio libre

                    Thread.sleep(300);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            System.out.println("[Consumidor PID=" + consumerPid + "] Terminó de consumir.");
        }, "Consumidor");

        producer.start();
        consumer.start();

        try {
            producer.join();
            consumer.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        System.out.println("\n=== Demo Productor-Consumidor COMPLETADA ===\n");
    }
}
