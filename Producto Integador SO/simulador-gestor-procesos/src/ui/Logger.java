package ui;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Logger centralizado del simulador.
 * Registra todos los eventos con timestamp y permite exportar a archivo.
 */
public class Logger {

    public enum Level { INFO, WARN, ERROR, EVENT }

    private static Logger instance;
    private final List<LogEntry> entries = Collections.synchronizedList(new ArrayList<>());
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");
    private boolean printToConsole = true;

    private Logger() {}

    public static Logger getInstance() {
        if (instance == null) instance = new Logger();
        return instance;
    }

    public void log(Level level, String source, String message) {
        String timestamp = LocalDateTime.now().format(FMT);
        LogEntry entry = new LogEntry(timestamp, level, source, message);
        entries.add(entry);
        if (printToConsole) {
            System.out.println(entry);
        }
    }

    public void info(String source, String msg)  { log(Level.INFO,  source, msg); }
    public void warn(String source, String msg)  { log(Level.WARN,  source, msg); }
    public void error(String source, String msg) { log(Level.ERROR, source, msg); }
    public void event(String source, String msg) { log(Level.EVENT, source, msg); }

    public List<LogEntry> getEntries() { return Collections.unmodifiableList(entries); }

    public void setPrintToConsole(boolean v) { this.printToConsole = v; }

    public void exportToFile(String path) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(path))) {
            entries.forEach(e -> pw.println(e));
            System.out.println("[Logger] Log exportado a: " + path);
        } catch (IOException e) {
            System.err.println("[Logger] Error al exportar: " + e.getMessage());
        }
    }

    public void printAll() {
        System.out.println("\n────── LOG DE EVENTOS ──────");
        entries.forEach(System.out::println);
        System.out.println("────────────────────────────\n");
    }

    public static class LogEntry {
        public final String timestamp;
        public final Level level;
        public final String source;
        public final String message;

        public LogEntry(String ts, Level lvl, String src, String msg) {
            this.timestamp = ts; this.level = lvl; this.source = src; this.message = msg;
        }

        @Override
        public String toString() {
            return String.format("[%s] [%-5s] [%s] %s", timestamp, level, source, message);
        }
    }
}
