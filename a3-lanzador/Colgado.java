// Ejecutar en Windows: java Colgado.java
// Variante didáctica. Deja la tubería sin leer durante 5 s y luego la drena
// para comprobar que el proceso puede terminar al quedar espacio para escribir.
// Prueba: con 6000 ficheros en listado-prueba, seguía vivo tras 5 s;
// al drenar se leyeron 6000 líneas y el hijo terminó con código 0.
import java.util.concurrent.TimeUnit;

public class Colgado {
    public static void main(String[] args) throws Exception {
        Process hijo = new ProcessBuilder("cmd", "/c", "dir", "/s", "/b", listado())
                .redirectErrorStream(true).start();
        try {
            if (hijo.waitFor(5, TimeUnit.SECONDS)) {
                System.out.println("El listado terminó antes de saturar la tubería. Código: " + hijo.exitValue());
                return;
            }
            System.out.println("Tras 5 s el hijo sigue vivo y el padre aún no ha leído la tubería.");
            try (var entrada = hijo.inputReader()) {
                System.out.println("Se drenaron " + entrada.lines().count() + " líneas.");
            }
            if (!hijo.waitFor(5, TimeUnit.SECONDS)) throw new IllegalStateException("El listado no terminó.");
            System.out.println("Código tras drenar: " + hijo.exitValue());
        } finally {
            if (hijo.isAlive()) hijo.destroyForcibly();
        }
    }

    static String listado() {
        return new java.io.File("listado-prueba").isDirectory()
                ? "listado-prueba" : System.getenv("SystemRoot");
    }
}
