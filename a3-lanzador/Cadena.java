/*
 * Desde esta carpeta: java Cadena.java [300000|abc|--fallo-compresion]
 * Calcula y comprime en trazas/. Si falla el cálculo, se cancela la compresión
 * y se conserva su log. Si falla jar, se conserva el TXT válido para recuperarlo.
 * 15 s para cálculo más compilación en modo fuente y 8 s para comprimir un TXT
 * de una línea. Al superar el límite, se detiene al hijo y se devuelve 124.
 */
import java.nio.file.*;
import java.util.concurrent.TimeUnit;

public class Cadena {
    public static void main(String[] args) throws Exception {
        boolean falloZip = args.length > 0 && args[0].equals("--fallo-compresion");
        String fin = args.length == 0 || falloZip ? "300000" : args[0];
        Path carpeta = Files.createDirectories(Path.of("trazas"));
        long marca = System.currentTimeMillis();
        String nombre = "resultado-" + marca;
        Path texto = carpeta.resolve(nombre + ".txt");
        Path zip = carpeta.resolve(nombre + ".zip");
        int calculo = ejecutar("1 (cálculo)", 15,
                new ProcessBuilder(herramienta("java"), "Calculo.java", "2", fin)
                        .redirectOutput(texto.toFile())
                        .redirectError(carpeta.resolve("paso1-" + marca + ".log").toFile()));
        if (calculo != 0) {
            Files.deleteIfExists(texto);
            System.exit(calculo);
        }
        String entrada = falloZip ? "inexistente-" + marca + ".txt" : texto.getFileName().toString();
        int compresion = ejecutar("2 (compresión)", 8,
                new ProcessBuilder(herramienta("jar"), "--create", "--no-manifest", "--file",
                        zip.toString(), "-C", carpeta.toString(), entrada)
                        .redirectErrorStream(true)
                        .redirectOutput(carpeta.resolve("paso2-" + marca + ".log").toFile()));
        if (compresion != 0) {
            Files.deleteIfExists(zip);
            System.err.println("Se conserva " + texto);
            System.exit(compresion);
        }
        System.out.println("Completado: " + zip);
    }

    static int ejecutar(String paso, int segundos, ProcessBuilder orden) throws Exception {
        Process hijo = orden.start();
        System.out.printf("[paso %s] PID %d -> %s%n", paso, hijo.pid(), String.join(" ", orden.command()));
        int codigo;
        if (hijo.waitFor(segundos, TimeUnit.SECONDS)) {
            codigo = hijo.exitValue();
        } else {
            hijo.destroy();
            if (!hijo.waitFor(2, TimeUnit.SECONDS)) hijo.destroyForcibly().waitFor();
            codigo = 124;
        }
        if (codigo != 0) System.err.printf("ABORTADO en el paso %s con código %d%n", paso, codigo);
        return codigo;
    }

    static String herramienta(String nombre) {
        String extension = System.getProperty("os.name").startsWith("Windows") ? ".exe" : "";
        return java.nio.file.Path.of(System.getProperty("java.home"), "bin",
                nombre + extension).toString();
    }
}
