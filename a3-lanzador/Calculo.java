// Cuenta los primos del rango [desde, hasta) por división de prueba.
// java Calculo.java 2 300000
public class Calculo {
    public static void main(String[] args) {
        if (args.length != 2) {
            System.err.println("Uso: java Calculo.java <desde> <hasta>   (cuenta los primos del rango [desde, hasta))");
            System.exit(2);
        }
        long desde = Long.parseLong(args[0]), hasta = Long.parseLong(args[1]);
        long n = 0;
        for (long x = desde; x < hasta; x++) if (esPrimo(x)) n++;
        System.out.println("primos=" + n + " rango=[" + desde + "," + hasta + ")");
    }

    static boolean esPrimo(long x) {
        if (x < 2) return false;
        for (long d = 2; d * d <= x; d++) if (x % d == 0) return false;
        return true;
    }
}
