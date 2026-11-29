/*
 * java MiProceso.java [fichero-grande]
 * Imprime el PID, espera Intro, lee el fichero indicado y vuelve a esperar.
 * Recuento de consola con Get-Process: 348 procesos. tasklist devolvió acceso denegado.
 * Equipo Windows: 6 núcleos físicos y 12 procesadores lógicos, los 12 visibles para Java.
 * Aplicación de usuario | Servicio o proceso del sistema | Auxiliar de otra aplicación
 * Codex, 12360: interfaz de trabajo abierta por el usuario. | services, 704: gestor de servicios de Windows. | conhost, 3564: aloja una consola para programas de terminal.
 * PowerShell, 28528: intérprete que ejecuta órdenes de usuario. | lsass, 892: valida credenciales y aplica seguridad local. |
 * Get-Process localizó el PID 30112 durante la medición de CPU.
 * captura.png muestra una segunda ejecución en vivo (PID 33988) con Java 21.
 * Espera de 2 s: 0,00 ms de CPU. El hilo principal está bloqueado esperando entrada.
 * Con Intro vuelve a estar listo y el planificador puede asignarle CPU.
 * En la lectura de 2 GiB (8 pasadas de 256 MiB), consumió 656,25 ms de CPU.
 * Leer y copiar los bloques requiere CPU. Si la E/S se demora, el hilo puede volver a bloquearse.
 * La terminación externa con TerminateProcess produjo código 1 en esta prueba.
 * Reservas: elegiría un proceso independiente si deben caducar con el servidor apagado.
 * 1. La BD conserva el estado y la fecha de vencimiento. La tarea puede trabajar solo con esos datos.
 * 2. Si la limpieza falla, se puede reiniciar el trabajador sin reiniciar el servidor web.
 * 3. Un planificador o servicio debe mantenerlo en marcha mientras el servidor web esté parado.
 * 4. La limpieza se ejecuta una vez por minuto. Un trabajador persistente evita arrancar una JVM por pasada.
 * Coste 1. Hay que desplegar, supervisar y reiniciar un segundo componente.
 * Coste 2. El proceso adicional consume memoria y mantiene su propia conexión a la BD.
 * Coste 3. El pago y la caducidad pueden competir. La actualización debe validar estado y plazo de forma atómica.
 */
import java.nio.file.Files;
import java.nio.file.Path;

public class MiProceso {
    public static void main(String[] args) throws Exception {
        System.out.println("PID: " + ProcessHandle.current().pid());
        System.out.println("Procesadores lógicos disponibles: " + Runtime.getRuntime().availableProcessors());
        System.out.println("Pulsa Intro para continuar...");
        if (System.in.read() == -1) return;
        if (args.length == 1) {
            Path fichero = Path.of(args[0]);
            byte[] bloque = new byte[65536];
            long bytes = 0;
            // Repetir la lectura permite observar el cambio incluso con caché de disco.
            for (int pasada = 0; pasada < 8; pasada++) {
                try (var entrada = Files.newInputStream(fichero)) {
                    int leidos;
                    while ((leidos = entrada.read(bloque)) != -1) bytes += leidos;
                }
            }
            System.out.println("Bytes leídos: " + bytes);
        }
        System.out.println("Pulsa Intro para salir...");
        if (System.in.available() > 0) System.in.read();
        System.in.read();
    }
}
