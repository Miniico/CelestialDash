# Prueba del epílogo de la Crónica

El 29 de noviembre de 2026 se probó el mismo JAR de CelestialDash `1.3.0-SNAPSHOT` en Paper 1.20 (build 17, Java 17) y Paper 26.3 (build 194, Java 25). Se usaron mundos locales desechables y clientes de protocolo. Los clientes usaron lágrimas del plugin y ejecutaron los comandos de jugador. Un complemento de prueba observó el inventario, el progreso persistente y las páginas de los libros. Los avisos se contaron en los mensajes que recibió el cliente.

| Caso | Resultado en ambos servidores |
| --- | --- |
| Permiso de uso denegado o interacción bloqueada por otro complemento | El clic se rechazó y se conservaron las lágrimas y el contador. |
| Primer impulso seguido de ventana agotada o clic durante la recarga | El primer impulso gastó una lágrima. El intento bloqueado no sumó progreso. |
| Dos combos válidos, salida y reinicio del proceso del servidor | La ayuda de `/cdash` mostró `2/3` antes de salir y al volver a entrar. |
| Segundo jugador | Empezó desde cero y llegó a `1/3`. El primero conservó su `2/3`. |
| Tercer y cuarto combo del primer jugador | El tercero llevó el contador a `3/3` y emitió un aviso. El cuarto mantuvo `3/3` sin repetirlo. |
| Recuperación con `/cdash chronicle` | La copia nueva en español tuvo nueve páginas. Las seis primeras coincidieron exactamente con la historia original. La copia anterior conservó sus seis páginas. |

Maven `verify` pasó 201 pruebas sin fallos ni omisiones, incluidas la paginación del epílogo en los seis idiomas y la lectura de catálogos existentes. El arnés registró 15 comprobaciones correctas por versión. En Paper 26.3 los dos jugadores se conectaron por turnos tras corregir la gestión de movimiento del cliente de prueba. Todos los servidores de la prueba se cerraron.

SHA-256 del JAR probado: `adca126c86a40a5ef1769098ac5d89417bfe882916b0c77480fb50756f097b50`. El prototipo reutiliza el pack publicado en 1.2.1. La decisión de equilibrio queda pendiente de una partida de supervivencia con jugadores.
