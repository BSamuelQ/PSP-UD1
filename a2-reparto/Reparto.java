/*
 * Ejecutar desde esta carpeta con JDK 21: java Reparto.java 8
 * Divide [2, 20000000) en rangos consecutivos y suma sus recuentos.
 * Predicción formulada antes de medir, como borrador generado con IA:
 * para 2, 4 y 8 procesos espero 0,60 T, 0,40 T y 0,33 T respectivamente.
 * Medición en ms, una ejecución descartada y cinco pasadas por N.
 * AMD Ryzen 5 5600X, 6 núcleos, 12 procesadores lógicos. Windows.
 * Microsoft OpenJDK 21.0.13.1+2 LTS. Una ejecución cada vez.
 * Las aplicaciones habituales siguieron abiertas. La carga de fondo no se controló.
 * Procesos | Cal. | Cinco pasadas                    | Mediana | Mejora
 *        1 | 8125 | 8545, 8249, 8313, 8470, 8251     |    8313 | 1,00×
 *        2 | 5707 | 5675, 5804, 5698, 5736, 5653     |    5698 | 1,46×
 *        4 | 3958 | 3726, 3853, 3962, 3773, 4084     |    3853 | 2,16×
 *        8 | 3645 | 3478, 4055, 3613, 3697, 3564     |    3613 | 2,30×
 * Se obtuvo 1.270.607 primos en todas las pasadas. Con ocho procesos se tardó
 * 0,43 T, frente al 0,33 T previsto. Preparar los rangos y reunir los recuentos
 * son pasos secuenciales. Crear JVM, compilar en modo fuente y escribir logs
 * añade trabajo. Además, intervalos de igual longitud no cuestan lo mismo.
 *
 * Concurrente, paralelo y distribuido
 * Concurrente: varias tareas progresan durante un intervalo común.
 * Paralelo: varias tareas ejecutan instrucciones en el mismo instante.
 * Distribuido: varios equipos coordinan por red partes de un trabajo.
 * NGINX alterna conexiones en un trabajador: https://blog.nginx.org/nginx-architecture
 * ForkJoinPool puede ocupar varios núcleos: https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/ForkJoinPool.html
 * Hadoop MapReduce coordina un clúster: https://hadoop.apache.org/docs/stable1/mapred_tutorial.html
 * Dimensión     | Concurrente          | Paralelo                | Distribuido
 * Instante      | Avance por turnos    | Ejecución simultánea   | Nodos a ritmos distintos
 * Memoria       | Depende del diseño   | Compartida o separada  | Propia de cada equipo
 * Comunicación | Eventos o colas      | Memoria o IPC          | Red, p. ej. HTTP en Hadoop
 * Fallo         | Depende del alcance  | Puede invalidar la suma| Hadoop puede reejecutar
 * Dos tareas simultáneas también progresan durante un intervalo común. Un
 * trabajador que alterna conexiones es concurrente aun con un solo núcleo.
 * Este reparto usa procesos concurrentes y puede ejecutarlos en paralelo en
 * una máquina. Con cuatro portátiles habría que enviar rangos por red, recoger
 * los recuentos y tratar desconexiones o reintentos antes de sumar.
 */
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

public class Reparto {
    static final long DESDE = 2, HASTA = 20_000_000;
    static final long LIMITE_NS = TimeUnit.SECONDS.toNanos(90);

    public static void main(String[] args) throws Exception {
        int n = args.length == 0 ? 0 : Integer.parseInt(args[0]);
        if (args.length != 1 || n < 1 || n > 16) {
            System.err.println("Uso: java Reparto.java <1..16>");
            System.exit(2);
        }
        Path salida = Path.of(".");
        List<Process> hijos = new ArrayList<>();
        long[] plazos = new long[n];
        long paso = (HASTA - DESDE) / n;
        long inicio = System.nanoTime();
        long total = 0;
        boolean error = false;
        try {
            for (int i = 0; i < n; i++) {
                long a = DESDE + i * paso;
                long b = i == n - 1 ? HASTA : a + paso;
                String desde = Long.toString(a);
                Process hijo = new ProcessBuilder(javaEjecutable(), "Calculo.java", desde, Long.toString(b))
                        .redirectErrorStream(true).redirectOutput(log(salida, i).toFile()).start();
                hijos.add(hijo);
                plazos[i] = System.nanoTime() + LIMITE_NS;
                
            }
            for (int i = 0; i < n; i++) {
                int codigo = esperar(hijos.get(i), plazos[i]);
                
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
    

    static String javaEjecutable() {
        String binario = System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java";
        return Path.of(System.getProperty("java.home"), "bin", binario).toString();
    }
}
