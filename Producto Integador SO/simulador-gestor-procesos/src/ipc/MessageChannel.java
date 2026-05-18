package ipc;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Canal de mensajes para IPC (Inter-Process Communication).
 * Implementado con una BlockingQueue (equivalente a mpsc en Rust).
 * Permite comunicación productor-consumidor entre procesos.
 */
public class MessageChannel {

    private final String name;
    private final BlockingQueue<Message> queue;
    private final int capacity;

    public MessageChannel(String name, int capacity) {
        this.name     = name;
        this.capacity = capacity;
        this.queue    = new LinkedBlockingQueue<>(capacity);
    }

    /**
     * Envía un mensaje (bloqueante si el canal está lleno).
     */
    public void send(Message msg) throws InterruptedException {
        queue.put(msg);
        System.out.printf("[Channel:%s] Mensaje enviado de PID %d -> PID %d: '%s'%n",
            name, msg.getSenderPid(), msg.getReceiverPid(), msg.getContent());
    }

    /**
     * Envía un mensaje sin bloquear. Retorna false si el canal está lleno.
     */
    public boolean trySend(Message msg) {
        boolean sent = queue.offer(msg);
        if (sent) {
            System.out.printf("[Channel:%s] Mensaje enviado (try) PID %d -> PID %d: '%s'%n",
                name, msg.getSenderPid(), msg.getReceiverPid(), msg.getContent());
        }
        return sent;
    }

    /**
     * Recibe un mensaje (bloqueante hasta que haya uno disponible).
     */
    public Message receive() throws InterruptedException {
        Message msg = queue.take();
        System.out.printf("[Channel:%s] Mensaje recibido por PID %d: '%s'%n",
            name, msg.getReceiverPid(), msg.getContent());
        return msg;
    }

    /**
     * Recibe un mensaje con timeout. Retorna null si no hay mensaje en ese tiempo.
     */
    public Message receive(long timeoutMs) throws InterruptedException {
        return queue.poll(timeoutMs, TimeUnit.MILLISECONDS);
    }

    /**
     * Recibe sin bloquear. Retorna null si la cola está vacía.
     */
    public Message tryReceive() {
        return queue.poll();
    }

    public int getPending()  { return queue.size(); }
    public int getCapacity() { return capacity; }
    public String getName()  { return name; }
    public boolean isEmpty() { return queue.isEmpty(); }
    public boolean isFull()  { return queue.size() == capacity; }

    @Override
    public String toString() {
        return String.format("Channel[%s | %d/%d mensajes]", name, queue.size(), capacity);
    }
}
