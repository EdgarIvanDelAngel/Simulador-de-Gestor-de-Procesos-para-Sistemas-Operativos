# Simulador de Gestor de Procesos
**Materia:** Sistemas Operativos  
**Institución:** Universidad Autonoma de Tamaulipas
#Primer semestre de 2026
**Profesor:** Muñoz Quintero Dante Adolfo
**Integrantes del equipo:** Del Angel Vargas Edgar Ivan, Ponce Medina Jesús y Quintero García Carlos Alejandro 

**Lenguaje:** Java 21

---

## Descripción
Simulador completo de un gestor de procesos con los 6 componentes requeridos:

| # | Componente | Archivos clave |
|---|-----------|----------------|
| 1 | PCB y estados (NEW/READY/RUNNING/BLOCKED/SUSPENDED/TERMINATED) | `core/PCB.java`, `core/ProcessState.java` |
| 2 | Asignación de recursos (CPU + memoria con semáforos) | `core/ResourceManager.java` |
| 3 | Algoritmos de planificación (FCFS, SJF, RR, Priority+aging) | `core/FCFSScheduler.java`, `core/SJFScheduler.java`, `core/RoundRobinScheduler.java`, `core/PriorityScheduler.java` |
| 4 | IPC: canales de mensajes + semáforos | `ipc/MessageChannel.java`, `ipc/SimSemaphore.java`, `ipc/ProducerConsumerDemo.java` |
| 5 | Terminación de procesos (normal y forzada) | `core/ProcessManager.java` |
| 6 | Interfaz CLI interactiva | `ui/CLI.java`, `ui/Logger.java` |

## Estructura
```
simulador-gestor-procesos/
├── Main.java
├── compile.sh
├── src/
│   ├── core/
│   │   ├── ProcessState.java    — Enum de estados
│   │   ├── PCB.java             — Process Control Block
│   │   ├── Scheduler.java       — Interfaz común
│   │   ├── FCFSScheduler.java   — First Come First Served
│   │   ├── SJFScheduler.java    — Shortest Job First
│   │   ├── RoundRobinScheduler.java — Round Robin preemptivo
│   │   ├── PriorityScheduler.java   — Por prioridad con aging
│   │   ├── ResourceManager.java — CPU y memoria
│   │   └── ProcessManager.java  — Orquestador principal
│   ├── ipc/
│   │   ├── Message.java             — Estructura de mensaje
│   │   ├── MessageChannel.java      — Canal bloqueante
│   │   ├── SimSemaphore.java        — Semáforo con logging
│   │   └── ProducerConsumerDemo.java— Demo productor-consumidor
│   └── ui/
│       ├── CLI.java             — Interfaz de comandos
│       └── Logger.java          — Log centralizado
└── out/                         — Clases compiladas
```

## Compilar y ejecutar
```bash
chmod +x compile.sh && ./compile.sh
java -cp out Main
```

## Comandos CLI

| Comando | Descripción |
|---------|-------------|
| `create <nombre> [prio] [burst] [mem]` | Crea un proceso |
| `admit` | Admite procesos NEW → READY |
| `dispatch [n]` | Despacha n procesos a CPU |
| `run [n]` | Crea + admite + despacha n procesos |
| `kill <PID>` | Termina un proceso forzosamente |
| `suspend <PID>` | Suspende un proceso RUNNING |
| `resume <PID>` | Reanuda un proceso SUSPENDED |
| `block <PID>` | Bloquea un proceso |
| `unblock <PID>` | Desbloquea un proceso BLOCKED |
| `ps` | Lista todos los procesos y estados |
| `queue` | Muestra la cola READY |
| `resources` | Estado de CPU y memoria |
| `stats` | Estadísticas (WT, TAT) |
| `scheduler <fcfs\|sjf\|rr\|priority> [q]` | Cambia el algoritmo |
| `log` | Log de eventos del simulador |
| `ipc` | Demo productor-consumidor |
| `demo [fcfs\|sjf\|rr\|priority\|ipc]` | Demostraciones automáticas |
| `exit` | Salir |

## Decisiones de diseño

- **PCB con máquina de estados**: Cada transición valida el estado anterior, lanzando `IllegalStateException` si es inválida.
- **ResourceManager con Semaphore**: `Semaphore(cpuCores, true)` con fairness=true garantiza equidad en la asignación de CPU.
- **Scheduler intercambiable**: Patrón Strategy — todos implementan `Scheduler`. Se puede cambiar en caliente preservando la cola.
- **IPC con BlockingQueue**: `LinkedBlockingQueue` es el equivalente Java del canal mpsc de Rust.
- **Aging en PriorityScheduler**: Cada 3 ciclos mejora la prioridad de los procesos en espera para evitar inanición.
- **Ejecución concurrente**: `ExecutorService` con pool de 4 hilos simula paralelismo de CPU.
