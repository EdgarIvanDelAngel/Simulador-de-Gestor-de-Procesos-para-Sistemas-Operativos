import ui.CLI;

/**
 * Punto de entrada del Simulador de Gestor de Procesos.
 *
 * Compilación:
 *   javac -d out $(find src -name "*.java")
 *
 * Ejecución:
 *   java -cp out Main
 */
public class Main {
    public static void main(String[] args) {
        CLI cli = new CLI();
        cli.start();
    }
}
