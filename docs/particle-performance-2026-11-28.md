# Partículas del dash con seis jugadores

**Decisión.** Mantener el impacto y la estela por defecto. En esta carga de seis jugadores, el mayor aumento observado de la media fue de 0,064 ms por tick en Paper 1.20. En Paper 26.3 la diferencia entre configuraciones fue menor que la variación entre rondas.

## Resultados

Cada fila agrupa 960 ticks y 192 dashes después del calentamiento. Los tiempos se expresan en milisegundos por tick. Los [datos por ronda](evidence/particle-performance-2026-11-28.csv) incluyen también el total de paquetes recibidos por los seis clientes.

| Servidor | Partículas | Media | P95 | P95 durante la ráfaga | Máximo | Ticks por encima de 50 ms |
| --- | --- | ---: | ---: | ---: | ---: | ---: |
| Paper 1.20 build 17 | Desactivadas | 0,533 | 0,976 | 1,406 | 3,795 | 0 |
| Paper 1.20 build 17 | Por defecto | 0,597 | 1,024 | 1,610 | 15,805 | 0 |
| Paper 26.3 build 194 | Desactivadas | 0,726 | 1,472 | 2,515 | 6,170 | 0 |
| Paper 26.3 build 194 | Por defecto | 0,711 | 1,347 | 2,421 | 8,961 | 0 |

Con las partículas activadas, cada cliente recibió **6 paquetes de impacto y 60 de estela por ráfaga**. Esos 66 paquetes solicitan 1.440 partículas en el cliente. Con las partículas desactivadas, cada cliente registró cero paquetes de esos dos tipos. En total se verificaron 768 dashes y 3.840 ticks medidos en ambos servidores.

## Cómo se midió

Se compararon dos configuraciones con el mismo JAR de CelestialDash. En la primera se desactivaron `dash-particle-enabled` y `trail-enabled`. En la segunda se usaron sus valores por defecto. Cada dash solicita 40 partículas `CLOUD` al arrancar y 20 por tick durante los 10 ticks de la estela. El sonido, la regeneración y el HUD siguieron activos en ambas configuraciones.

- **Entorno.** Paper 1.20 con Java 17 y Paper 26.3 con Java 25, ejecutados por separado en un PC Windows con un Ryzen AI 9 365. Cada JVM usó `-Xms320M -Xmx768M -XX:ActiveProcessorCount=2`. Seis clientes de protocolo se conectaron por loopback a cada servidor, con distancias de vista y simulación de dos chunks.
- **Carga.** Los seis jugadores permanecieron juntos sobre una plataforma, en un mundo plano con los chunks próximos ya cargados. El auxiliar disparó seis interacciones Bukkit de clic derecho en el mismo tick, cada 30 ticks. CelestialDash procesó los eventos con su código habitual. Cada ronda tuvo ocho tandas y exigió que cada jugador gastara ocho lágrimas. Se desactivaron el cooldown y el segundo dash solo en el ensayo para repetir la misma carga.
- **Orden.** Tras una ronda de calentamiento por configuración, se midieron ocho rondas de 240 ticks en cada servidor. El orden fue **sin, con, con, sin, con, sin, sin, con**. Se recargó la configuración antes de cada ronda, fuera del intervalo medido.
- **Medidas.** Se registró la duración de cada tick mediante `ServerTickEndEvent.getTickDuration()` y se contaron por cliente los paquetes de impacto y estela. El p95 es el valor que cubre el 95 % de los ticks observados. El p95 de ráfaga usa el tick del impulso y los diez siguientes. Como referencia, a 20 ticks por segundo el servidor tiene 50 ms para completar cada tick.

Los clientes recibieron los paquetes sin renderizar el juego. Estas medidas cubren el tiempo de servidor y el tráfico de partículas para seis jugadores próximos. Los FPS y el comportamiento con más jugadores o distancias de vista mayores requieren mediciones aparte.
