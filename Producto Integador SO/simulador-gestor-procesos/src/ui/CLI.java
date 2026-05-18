package ui;

import core.*;
import ipc.*;

import java.util.*;

/**
 * Interfaz de línea de comandos (CLI) del simulador de gestor de procesos.
 * Permite interactuar con todos los componentes del sistema.
 */
public class CLI {

    private ProcessManager manager;
    private final Scanner scanner;

    // Colores ANSI para terminal
    private static final String RESET  = "\u001B[0m";
    private static final String GREEN  = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String CYAN   = "\u001B[36m";
    private static final String RED    = "\u001B[31m";
    private static final String BOLD   = "\u001B[1m";

    public CLI() {
        this.scanner = new Scanner(System.in);
        initManager("fcfs");
    }

    private void initManager(String algo) {
        ResourceManager resources = new ResourceManager(4, 1024);
        Scheduler sched = buildScheduler(algo, 3);
        this.manager = new ProcessManager(resources, sched);
    }

    private Scheduler buildScheduler(String algo, int quantum) {
        return switch (algo.toLowerCase()) {
            case "sjf"      -> new SJFScheduler();
            case "rr"       -> new RoundRobinScheduler(quantum);
            case "priority" -> new PriorityScheduler();
            default         -> new FCFSScheduler();
        };
    }

    // ── Bucle principal ───────────────────────────────────────────────

    public void start() {
        printBanner();
        printHelp();

        while (true) {
            System.out.print(BOLD + CYAN + "\nsim> " + RESET);
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) continue;

            String[] parts = line.split("\\s+");
            String cmd = parts[0].toLowerCase();

            try {
                if (!handleCommand(cmd, parts)) break;
            } catch (Exception e) {
                System.out.println(RED + "Error: " + e.getMessage() + RESET);
            }
        }

        manager.shutdown();
        System.out.println(GREEN + "Simulador terminado. ¡Hasta luego!" + RESET);
    }

    // ── Dispatcher de comandos ────────────────────────────────────────

    private boolean handleCommand(String cmd, String[] args) {
        switch (cmd) {
            case "create", "cr"  -> cmdCreate(args);
            case "admit", "adm"  -> cmdAdmit();
            case "dispatch", "dp"-> cmdDispatch(args);
            case "run"           -> cmdRun(args);
            case "kill"          -> cmdKill(args);
            case "suspend", "sp" -> cmdSuspend(args);
            case "resume", "rs"  -> cmdResume(args);
            case "block", "bl"   -> cmdBlock(args);
            case "unblock", "ub" -> cmdUnblock(args);
            case "ps"            -> cmdPs();
            case "queue", "q"    -> cmdQueue();
            case "resources","res"->cmdResources();
            case "stats"         -> cmdStats();
            case "scheduler","sc"-> cmdScheduler(args);
            case "log"           -> cmdLog();
            case "ipc"           -> cmdIpc();
            case "demo"          -> cmdDemo(args);
            case "help", "h"     -> printHelp();
            case "clear"         -> clearScreen();
            case "exit", "quit"  -> { return false; }
            default -> System.out.println(YELLOW + "Comando desconocido: '" + cmd + "'. Escribe 'help'." + RESET);
        }
        return true;
    }

    // ── Implementaciones de comandos ──────────────────────────────────

    private void cmdCreate(String[] args) {
        // create <nombre> [prioridad] [burst] [memoria]
        String name = args.length > 1 ? args[1] : "proc-" + (int)(Math.random()*100);
        int prio    = args.length > 2 ? parseInt(args[2], 5)  : 5;
        int burst   = args.length > 3 ? parseInt(args[3], 10) : 10;
        int mem     = args.length > 4 ? parseInt(args[4], 64) : 64;
        PCB p = manager.createProcess(name, prio, burst, mem);
        System.out.printf(GREEN + "✓ Proceso creado: PID=%d Name=%s Priority=%d Burst=%dms Mem=%dMB%n" + RESET,
            p.getPid(), p.getName(), p.getPriority(), p.getBurstTime(), p.getMemoryRequired());
    }

    private void cmdAdmit() {
        manager.admitProcesses();
        System.out.println(GREEN + "✓ Procesos admitidos a la cola READY" + RESET);
    }

    private void cmdDispatch(String[] args) {
        int n = args.length > 1 ? parseInt(args[1], 1) : 1;
        for (int i = 0; i < n; i++) manager.dispatchNext();
        System.out.println(GREEN + "✓ " + n + " proceso(s) despachado(s)" + RESET);
    }

    private void cmdRun(String[] args) {
        // run <n> — crea, admite y despacha n procesos automáticamente
        int n = args.length > 1 ? parseInt(args[1], 3) : 3;
        String[] names = {"alfa","beta","gamma","delta","epsilon","zeta","eta","theta"};
        Random rnd = new Random();
        for (int i = 0; i < n; i++) {
            String nm = names[i % names.length] + "-" + (i+1);
            manager.createProcess(nm, rnd.nextInt(10), rnd.nextInt(10)+2, 32 + rnd.nextInt(128));
        }
        manager.admitProcesses();
        for (int i = 0; i < n; i++) manager.dispatchNext();
        System.out.println(GREEN + "✓ " + n + " procesos creados, admitidos y despachados" + RESET);
    }

    private void cmdKill(String[] args) {
        if (args.length < 2) { System.out.println("Uso: kill <PID>"); return; }
        int pid = parseInt(args[1], -1);
        boolean ok = manager.killProcess(pid);
        System.out.println(ok
            ? RED + "✓ PID " + pid + " terminado forzosamente" + RESET
            : YELLOW + "PID " + pid + " no encontrado o ya terminado" + RESET);
    }

    private void cmdSuspend(String[] args) {
        if (args.length < 2) { System.out.println("Uso: suspend <PID>"); return; }
        int pid = parseInt(args[1], -1);
        boolean ok = manager.suspendProcess(pid);
        System.out.println(ok
            ? YELLOW + "✓ PID " + pid + " suspendido" + RESET
            : "PID " + pid + " no está en RUNNING");
    }

    private void cmdResume(String[] args) {
        if (args.length < 2) { System.out.println("Uso: resume <PID>"); return; }
        int pid = parseInt(args[1], -1);
        boolean ok = manager.resumeProcess(pid);
        System.out.println(ok
            ? GREEN + "✓ PID " + pid + " reanudado -> READY" + RESET
            : "PID " + pid + " no está suspendido");
    }

    private void cmdBlock(String[] args) {
        if (args.length < 2) { System.out.println("Uso: block <PID>"); return; }
        int pid = parseInt(args[1], -1);
        boolean ok = manager.blockProcess(pid);
        System.out.println(ok ? YELLOW + "✓ PID " + pid + " bloqueado" + RESET : "No se pudo bloquear PID " + pid);
    }

    private void cmdUnblock(String[] args) {
        if (args.length < 2) { System.out.println("Uso: unblock <PID>"); return; }
        int pid = parseInt(args[1], -1);
        boolean ok = manager.unblockProcess(pid);
        System.out.println(ok ? GREEN + "✓ PID " + pid + " desbloqueado" + RESET : "No se pudo desbloquear PID " + pid);
    }

    private void cmdPs() {
        Map<Integer, PCB> table = manager.getProcessTable();
        if (table.isEmpty()) { System.out.println("Sin procesos registrados."); return; }
        System.out.println(BOLD + "\n  PID   NOMBRE              ESTADO        PRIO  BURST  REM   MEM" + RESET);
        System.out.println("  " + "─".repeat(65));
        for (PCB p : table.values()) {
            String stateColor = switch (p.getState()) {
                case RUNNING    -> GREEN;
                case READY      -> CYAN;
                case BLOCKED    -> RED;
                case SUSPENDED  -> YELLOW;
                case TERMINATED -> "\u001B[90m";
                default         -> RESET;
            };
            System.out.printf("  %-5d %-18s %s%-12s%s %-5d %-6d %-5d %-5d%n",
                p.getPid(), p.getName(),
                stateColor, p.getState(), RESET,
                p.getPriority(), p.getBurstTime(), p.getRemainingTime(), p.getMemoryRequired());
        }
        System.out.println();
    }

    private void cmdQueue() {
        List<PCB> queue = manager.getScheduler().getReadyQueue();
        System.out.println(BOLD + "\nCola READY — " + manager.getScheduler().getName() + RESET);
        if (queue.isEmpty()) { System.out.println("  (vacía)\n"); return; }
        System.out.println("  Orden de ejecución:");
        for (int i = 0; i < queue.size(); i++) {
            PCB p = queue.get(i);
            System.out.printf("  %2d. PID=%-5d %-15s prio=%d rem=%dms%n",
                i+1, p.getPid(), p.getName(), p.getPriority(), p.getRemainingTime());
        }
        System.out.println();
    }

    private void cmdResources() {
        ResourceManager res = manager.getResources();
        System.out.println(BOLD + "\n  Estado de Recursos" + RESET);
        printBar("CPU",    res.getUsedCpuCores(),   res.getTotalCpuCores(),   "núcleos");
        printBar("RAM",    res.getUsedMemoryMB(),    res.getTotalMemoryMB(),   "MB");
        System.out.println();
    }

    private void printBar(String label, int used, int total, String unit) {
        int barLen = 30;
        int filled = total > 0 ? (int)((double)used / total * barLen) : 0;
        String bar = "█".repeat(filled) + "░".repeat(barLen - filled);
        System.out.printf("  %-4s [%s] %d/%d %s%n", label, bar, used, total, unit);
    }

    private void cmdStats() {
        System.out.println(BOLD + "\n  Estadísticas del Simulador" + RESET);
        System.out.println("  " + manager.globalStats());
        System.out.printf("  Algoritmo activo: %s%n%n", manager.getScheduler().getName());
    }

    private void cmdScheduler(String[] args) {
        if (args.length < 2) {
            System.out.println("Uso: scheduler <fcfs|sjf|rr|priority> [quantum]");
            System.out.println("Actual: " + manager.getScheduler().getName());
            return;
        }
        int quantum = args.length > 2 ? parseInt(args[2], 3) : 3;
        Scheduler sched = buildScheduler(args[1], quantum);
        manager.setScheduler(sched);
        System.out.println(GREEN + "✓ Algoritmo cambiado a: " + sched.getName() + RESET);
    }

    private void cmdLog() {
        System.out.println(BOLD + "\n────── LOG DE EVENTOS ──────" + RESET);
        List<String> log = manager.getEventLog();
        if (log.isEmpty()) { System.out.println("  (sin eventos)"); }
        else log.forEach(e -> System.out.println("  " + e));
        System.out.println("────────────────────────────\n");
    }

    private void cmdIpc() {
        System.out.println(GREEN + "\n→ Ejecutando demo Productor-Consumidor (IPC + semáforos)...\n" + RESET);
        new ProducerConsumerDemo().run();
    }

    private void cmdDemo(String[] args) {
        String tipo = args.length > 1 ? args[1] : "all";
        switch (tipo) {
            case "fcfs"     -> demoAlgo("fcfs");
            case "sjf"      -> demoAlgo("sjf");
            case "rr"       -> demoAlgo("rr");
            case "priority" -> demoAlgo("priority");
            case "ipc"      -> cmdIpc();
            default         -> {
                demoAlgo("fcfs");
                demoAlgo("rr");
                cmdIpc();
            }
        }
    }

    private void demoAlgo(String algo) {
        System.out.println(BOLD + "\n══ DEMO: " + algo.toUpperCase() + " ══" + RESET);
        initManager(algo);
        String[] names = {"Alfa","Beta","Gamma","Delta"};
        int[][] params = {{3,8,64},{1,5,32},{5,12,128},{2,6,64}}; // prio,burst,mem
        for (int i = 0; i < 4; i++) {
            manager.createProcess(names[i], params[i][0], params[i][1], params[i][2]);
        }
        manager.admitProcesses();
        for (int i = 0; i < 4; i++) manager.dispatchNext();
        try { Thread.sleep(800); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        cmdPs();
        cmdStats();
    }

    // ── Utilidades ────────────────────────────────────────────────────

    private int parseInt(String s, int def) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return def; }
    }

    private void clearScreen() {
        System.out.print("\033[H\033[2J");
        System.out.flush();
    }

    private void printBanner() {
        System.out.println(CYAN + BOLD);
        System.out.println("  ╔══════════════════════════════════════════════╗");
        System.out.println("  ║     SIMULADOR DE GESTOR DE PROCESOS          ║");
        System.out.println("  ║     Sistemas Operativos — Java 21            ║");
        System.out.println("  ╚══════════════════════════════════════════════╝");
        System.out.println(RESET);
    }

    private void printHelp() {
        System.out.println(BOLD + "\n  Comandos disponibles:" + RESET);
        String[][] cmds = {
            {"create <nombre> [prio] [burst] [mem]", "Crea un proceso"},
            {"admit",                                "Admite procesos NEW -> READY"},
            {"dispatch [n]",                         "Despacha n procesos a CPU"},
            {"run [n]",                              "Crea+admite+despacha n procesos"},
            {"kill <PID>",                           "Termina un proceso forzosamente"},
            {"suspend <PID>",                        "Suspende un proceso en RUNNING"},
            {"resume <PID>",                         "Reanuda un proceso SUSPENDED"},
            {"block <PID>",                          "Bloquea un proceso"},
            {"unblock <PID>",                        "Desbloquea un proceso BLOCKED"},
            {"ps",                                   "Lista todos los procesos"},
            {"queue",                                "Muestra la cola READY"},
            {"resources",                            "Estado de CPU y memoria"},
            {"stats",                                "Estadísticas globales"},
            {"scheduler <fcfs|sjf|rr|priority>",    "Cambia el algoritmo"},
            {"log",                                  "Muestra el log de eventos"},
            {"ipc",                                  "Demo Productor-Consumidor"},
            {"demo [fcfs|sjf|rr|priority|ipc]",     "Ejecuta demostraciones"},
            {"help",                                 "Muestra esta ayuda"},
            {"exit",                                 "Sale del simulador"},
        };
        for (String[] c : cmds) {
            System.out.printf("  " + CYAN + "%-42s" + RESET + " %s%n", c[0], c[1]);
        }
        System.out.println();
    }
}
