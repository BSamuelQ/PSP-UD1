/*
 * Qué hace
 * Cuenta primos con Java 21 desde esta carpeta: java Reparto.java 8
 * Para reproducir el fallo del trozo 5: java Reparto.java 8 --fallo
 * Para repetir la comparación secuencial: java Reparto.java 8 --secuencial
 *
 * Cómo reparte
 * Divide [2, 20000000) en N intervalos. El último incluye el resto.
 * Lanza un Calculo.java por intervalo. La salida y los errores de cada
 * hijo van a trozo-i.log. Tras recoger los códigos se suman los recuentos.
 * En --fallo los registros se escriben en trazas/. Para guardar también
 * la salida del padre en PowerShell: java Reparto.java 8 --fallo *> trazas/padre.log
 * Las horas de la traza indican cuándo el padre recoge cada código de salida.
 *
 * Medición
 * AMD Ryzen 5 5600X, 6 núcleos, 12 procesadores lógicos. Windows.
 * Microsoft OpenJDK 21.0.13.1+2 LTS. Una ejecución cada vez.
 * Las aplicaciones habituales siguieron abiertas. La carga de fondo no se controló.
 * Una ejecución descartada y cinco pasadas por N. Tiempos en ms con nanoTime,
 * desde antes de lanzar el primer hijo hasta la suma de los resultados.
 * Procesos | Cal. | Cinco pasadas                    | Mediana | Mejora
 *        1 | 8266 | 8817, 8433, 8297, 8350, 8293     |    8350 | 1,00×
 *        2 | 5711 | 5740, 5722, 5716, 5795, 5743     |    5740 | 1,45×
 *        4 | 3891 | 3918, 3928, 3863, 3856, 4038     |    3918 | 2,13×
 *        8 | 3482 | 3661, 3609, 3674, 3503, 3475     |    3609 | 2,31×
 *       16 | 4887 | 4752, 4681, 4767, 4819, 4902     |    4767 | 1,75×
 * Con espera dentro del bucle, 8 trozos secuenciales tardaron 12.309 ms
 * en una pasada. Con espera después de todos los arranques, la mediana fue 3.609 ms.
 *
 * Interpretación
 * El mejor valor observado fue el de 8 procesos. Pasar de 8 a 16 aumentó el tiempo
 * de 3.609 a 4.767 ms. El padre prepara rangos y reúne resultados en serie.
 * Cada JVM añade tiempo de arranque, compilación y escritura de su registro.
 * Los rangos más altos suelen costar más por la división hasta la raíz.
 * Con 16 hijos y 12 procesadores lógicos, varios hijos compiten por tiempo de CPU.
 *
 * Errores
 * Se recoge el código de cada hijo y se indica el trozo y su fichero.
 * El plazo de 90 s por hijo deja margen frente a los tiempos observados.
 * Al vencer el plazo se intenta cerrar el hijo y se usa 124 en la traza.
 * Se aborta con código 1 al menos con un fallo y se evita publicar una suma parcial.
 * Se pierde la posibilidad de devolver un avance provisional, pero quedan los logs.
 */
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

public class Reparto {
    static final long DESDE = 2, HASTA = 20_000_000;
    static final long LIMITE_NS = TimeUnit.SECONDS.toNanos(90);

    public static void main(String[] args) throws Exception {
        int n = args.length == 0 ? 0 : Integer.parseInt(args[0]);
        if (n < 1 || n > 16) {
            System.err.println("Uso: java Reparto.java <1..16> [--fallo|--secuencial]");
            System.exit(2);
        }
        boolean fallo = args.length == 2 && args[1].equals("--fallo");
        boolean secuencial = args.length == 2 && args[1].equals("--secuencial");
        if ((fallo && n != 8) || (args.length != 1 && !fallo && !secuencial)) {
            System.err.println("Modo inválido: --fallo requiere 8 procesos.");
            System.exit(2);
        }
        Path salida = fallo ? Path.of("trazas") : Path.of(".");
        Files.createDirectories(salida);
        List<Process> hijos = new ArrayList<>();
        long[] plazos = new long[n];
        int[] codigos = new int[n];
        long paso = (HASTA - DESDE) / n;
        long inicio = System.nanoTime();
        long total = 0;
        boolean error = false;
        try {
            for (int i = 0; i < n; i++) {
                long a = DESDE + i * paso;
                long b = i == n - 1 ? HASTA : a + paso;
                String desde = fallo && i == 5 ? "x" : Long.toString(a);
                Process hijo = new ProcessBuilder(javaEjecutable(), "Calculo.java", desde, Long.toString(b))
                        .redirectErrorStream(true).redirectOutput(log(salida, i).toFile()).start();
                hijos.add(hijo);
                plazos[i] = System.nanoTime() + LIMITE_NS;
                traza(i, "lanzado PID " + hijo.pid() + " rango=[" + a + "," + b + ")");
                if (secuencial) codigos[i] = esperar(hijo, plazos[i]);
            }
            for (int i = 0; i < n; i++) {
                int codigo = secuencial ? codigos[i] : esperar(hijos.get(i), plazos[i]);
                traza(i, "terminado con código " + codigo);
                if (codigo != 0) {
                    System.err.printf("Trozo %d falló con código %d. Véase %s%n", i, codigo, log(salida, i));
                    error = true;
                    continue;
                }
                String linea = Files.readString(log(salida, i)).trim();
                total += Long.parseLong(linea.substring("primos=".length(), linea.indexOf(' ')));
            }
        } finally {
            for (Process hijo : hijos) {
                if (hijo.isAlive()) hijo.destroyForcibly();
            }
        }
        if (error) {
            System.err.println("ABORTADO: al menos un trozo falló");
            System.exit(1);
        }
        System.out.printf("TOTAL %d procesos: %d ms, primos=%d%n",
                n, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicio), total);
    }

    static Path log(Path carpeta, int i) {
        return carpeta.resolve("trozo-" + i + ".log");
    }

    static int esperar(Process hijo, long plazo) throws InterruptedException {
        long restante = Math.max(0, plazo - System.nanoTime());
        if (hijo.waitFor(restante, TimeUnit.NANOSECONDS)) return hijo.exitValue();
        hijo.destroy();
        if (!hijo.waitFor(1, TimeUnit.SECONDS)) hijo.destroyForcibly().waitFor();
        return 124;
    }
    
    static void traza(int i, String mensaje) {
        System.out.printf("%tT.%<tL [trozo %d] %s%n", new Date(), i, mensaje);
    }

    static String javaEjecutable() {
        String binario = System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java";
        return Path.of(System.getProperty("java.home"), "bin", binario).toString();
    }
}
