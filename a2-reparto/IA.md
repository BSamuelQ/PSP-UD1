# Registro de uso de IA

## Solicitud original

«Puedes realizar esta practica», con el PDF del cuaderno. En el siguiente
mensaje se facilitó el código de `Calculo.java`.

## Comparación del paso 10

Pregunta del cuaderno utilizada como guía para el borrador, sin enviarla
como solicitud independiente al modelo: «Compara concurrencia,
paralelismo y distribución por instante de ejecución, memoria, comunicación
y fallos. Da ejemplos documentados y aplica los conceptos a este reparto».

| Imprecisión en la primera respuesta | Corrección aplicada |
| --- | --- |
| «Los nodos se comunican por red», sin explicar cómo se materializa en el ejemplo. | Hadoop copia por HTTP la salida intermedia de los mapas al nodo que ejecuta cada reduce. |
| «Un nodo puede fallar mientras los demás siguen activos», sin explicar si se recupera el trabajo. | Hadoop puede volver a ejecutar tareas fallidas. La recuperación del trabajo depende del sistema. |

Fuentes verificables

- [Arquitectura de NGINX](https://blog.nginx.org/nginx-architecture)
- [ForkJoinPool, documentación de Java 21](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/ForkJoinPool.html)
- [Tutorial de Apache Hadoop MapReduce](https://hadoop.apache.org/docs/stable1/mapred_tutorial.html)

El repartidor, la predicción y el texto de esta versión también fueron
preparados con IA. Esta versión sirve de referencia. El paso de predicción
personal y la revisión de la comparación corresponden al estudiante.

## Comprobación posterior

Se usó el Calculo.java facilitado por el usuario. La suma de los cuatro
registros se comprobó contra el total de 1.270.607 primos del cuaderno.
La predicción de la cabecera se registró antes de la primera tanda y se
conservó al repetir el experimento con Java 21. La autoría es de la IA.
