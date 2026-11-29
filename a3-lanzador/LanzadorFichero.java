// java LanzadorFichero.java [listado|calculo]
// Redirige salida y errores a un fichero. El modo calculo demuestra el plazo de 3 s.
import java.io.File;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class LanzadorFichero {
    public static void main(String[] args) throws Exception {
        boolean calculo = args.length > 0 && args[0].equals("calculo");
        List<String> orden = calculo ? List.of(herramienta("java"), "Calculo.java", "2", "20000000")
                : List.of("cmd", "/c", "dir", "/s", "/b", listado());
        int segundos = calculo ? 3 : 60;
        File salida = new File("lanzador-" + System.currentTimeMillis() + ".log");
        Process hijo = new ProcessBuilder(orden).redirectErrorStream(true).redirectOutput(salida).start();
        if (!hijo.waitFor(segundos, TimeUnit.SECONDS)) {
            hijo.destroy();
            if (!hijo.waitFor(5, TimeUnit.SECONDS)) hijo.destroyForcibly().waitFor();
            System.err.printf("El hijo superó %d s y se detuvo. Véase %s%n", segundos, salida);
            System.exit(124);
        }
        int codigo = hijo.exitValue();
        System.out.printf("Código: %d. Salida: %s%n", codigo, salida);
        System.exit(codigo);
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
