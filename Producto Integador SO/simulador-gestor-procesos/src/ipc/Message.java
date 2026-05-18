package ipc;

/**
 * Mensaje intercambiado entre procesos a través de un canal IPC.
 */
public class Message {

    public enum Type { DATA, SIGNAL, ACK, ERROR }

    private final int senderPid;
    private final int receiverPid;
    private final String content;
    private final Type type;
    private final long timestamp;

    public Message(int senderPid, int receiverPid, String content, Type type) {
        this.senderPid   = senderPid;
        this.receiverPid = receiverPid;
        this.content     = content;
        this.type        = type;
        this.timestamp   = System.currentTimeMillis();
    }

    // Constructor simplificado para mensajes de datos
    public Message(int senderPid, int receiverPid, String content) {
        this(senderPid, receiverPid, content, Type.DATA);
    }

    public int getSenderPid()   { return senderPid; }
    public int getReceiverPid() { return receiverPid; }
    public String getContent()  { return content; }
    public Type getType()       { return type; }
    public long getTimestamp()  { return timestamp; }

    @Override
    public String toString() {
        return String.format("Msg[%s -> %s | type=%s | '%s']",
            senderPid, receiverPid, type, content);
    }
}
