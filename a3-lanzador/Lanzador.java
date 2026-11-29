// Ejecutar desde esta carpeta: java Lanzador.java [version|carpeta|fallo|listado]
// Lee la tubería con otro hilo para poder imponer un plazo mientras llega salida.
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class Lanzador {
    public static void main(String[] args) throws Exception {
        String modo = args.length == 0 ? "version" : args[0];
        List<String> orden = switch (modo) {
            case "version" -> List.of(herramienta("java"), "-version");
            case "carpeta" -> List.of("cmd", "/c", "cd");
            case "fallo" -> List.of(herramienta("java"), "-opcion-que-no-existe");
            case "listado" -> List.of("cmd", "/c", "dir", "/s", "/b", listado());
            default -> throw new IllegalArgumentException("Modo desconocido: " + modo);
        };
        Process hijo = new ProcessBuilder(orden).directory(new File("."))
                .redirectErrorStream(true).start();
        ExecutorService lector = Executors.newSingleThreadExecutor();
        try {
            Future<Long> lectura = lector.submit(() -> {
                long lineas = 0;
                try (var entrada = hijo.inputReader()) {
                    String linea;
                    while ((linea = entrada.readLine()) != null) {
                        System.out.printf("%d | %s%n", hijo.pid(), linea);
                        lineas++;
                    }
                }
                return lineas;
            });
            int codigo;
            if (hijo.waitFor(60, TimeUnit.SECONDS)) {
                codigo = hijo.exitValue();
            } else {
                hijo.destroy();
                if (!hijo.waitFor(1, TimeUnit.SECONDS)) hijo.destroyForcibly().waitFor();
                codigo = 124;
            }
            System.out.println("Líneas: " + lectura.get(10, TimeUnit.SECONDS));
            System.out.printf("Código: %d (%s)%n", codigo, codigo == 0 ? "éxito" : "fallo");
            if (codigo != 0) System.exit(codigo);
        } finally {
            if (hijo.isAlive()) hijo.destroyForcibly();
            lector.shutdownNow();
        }
    }

    static String herramienta(String nombre) {
        String extension = System.getProperty("os.name").startsWith("Windows") ? ".exe" : "";
        return java.nio.file.Path.of(System.getProperty("java.home"), "bin",
                nombre + extension).toString();
    }

    static String listado() {
        return new java.io.File("listado-prueba").isDirectory()
                ? "listado-prueba" : System.getenv("SystemRoot");
    }
}
