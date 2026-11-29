# Registro de uso de IA

La solicitud original fue «Puedes realizar esta practica», con el PDF
adjunto. La IA preparó una implementación de referencia a partir de
`Calculo.java` del usuario.

## Revisión de la gestión de procesos

Pregunta del cuaderno usada como criterio de revisión: «Revisa
Reparto.java buscando fallos de gestión de procesos».

- Un hijo puede bloquearse al escribir si el padre espera sin drenar la
  tubería. La implementación vuelca salida y errores a un log por trozo.
- Si cada llamada a `waitFor` empieza un plazo nuevo, un hijo que lleve
  mucho tiempo ejecutándose puede recibir más tiempo del previsto.
  Se calcula un vencimiento por hijo a partir de su arranque.
- La marca de «terminado» señala cuándo el padre recogió el código,
  puesto que espera en orden de trozo. Interpretarla como el instante
  exacto de salida produciría una cronología imprecisa.
- Dos ejecuciones simultáneas en el mismo directorio pueden compartir
  nombres de fichero. La práctica mide y prueba una ejecución cada vez.

La revisión de la IA se documenta aquí como parte del ejemplo.
La auditoría del estudiante y sus cambios quedan pendientes.

## Evidencia de la comprobación

La traza adjunta contiene los códigos de los ocho hijos. El trozo 5
recibe x, su registro contiene NumberFormatException y el padre
devuelve 1. Las ejecuciones válidas se contrastaron con el total de
1.270.607 primos. Se conserva la limitación de los nombres de log:
ejecutar una instancia cada vez por directorio.
