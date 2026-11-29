# Prueba del epílogo de la Crónica

## Verificación técnica del prototipo

El 29 de noviembre de 2026 se probó el mismo JAR de CelestialDash `1.3.0-SNAPSHOT` en Paper 1.20 (build 17, Java 17) y Paper 26.3 (build 194, Java 25). Se usaron mundos locales desechables y clientes de protocolo. Los clientes usaron lágrimas del plugin y ejecutaron los comandos de jugador. Un complemento de prueba observó el inventario, el progreso persistente y las páginas de los libros. Los avisos se contaron en los mensajes que recibió el cliente. Estas comprobaciones fueron automatizadas; no recogen la experiencia ni la opinión de jugadores humanos.

| Caso | Resultado en ambos servidores |
| --- | --- |
| Permiso de uso denegado o interacción bloqueada por otro complemento | El clic se rechazó y se conservaron las lágrimas y el contador. |
| Primer impulso seguido de ventana agotada o clic durante la recarga | El primer impulso gastó una lágrima. El intento bloqueado no sumó progreso. |
| Dos combos válidos, salida y reinicio del proceso del servidor | La ayuda de `/cdash` mostró `2/3` antes de salir y al volver a entrar. |
| Segundo jugador | Empezó desde cero y llegó a `1/3`. El primero conservó su `2/3`. |
| Tercer y cuarto combo del primer jugador | El tercero llevó el contador a `3/3` y emitió un aviso. El cuarto mantuvo `3/3` sin repetirlo. |
| Recuperación con `/cdash chronicle` | La copia nueva en español tuvo nueve páginas. Las seis primeras coincidieron exactamente con la historia original. La copia anterior conservó sus seis páginas. |

Maven `verify` pasó 201 pruebas sin fallos ni omisiones, incluidas la paginación del epílogo en los seis idiomas y la lectura de catálogos existentes. El arnés registró 15 comprobaciones correctas por versión. En Paper 26.3 los dos jugadores se conectaron por turnos tras corregir la gestión de movimiento del cliente de prueba. Todos los servidores de la prueba se cerraron.

El SHA-256 del prototipo probado es `adca126c86a40a5ef1769098ac5d89417bfe882916b0c77480fb50756f097b50`. Las 40 clases y los catálogos de idioma de la compilación estable 1.3.0 coinciden byte por byte. La estable enlaza su propio ZIP del pack, idéntico al anterior.

## Coste de la decisión en supervivencia

Con la configuración predeterminada hay un intento por segundo durante una tormenta eléctrica, con un 3 % de probabilidad de generar una lágrima. Tras cada acierto, el siguiente intento llega 60 segundos después. A 20 ticks por segundo, empezando sin espera previa, el tiempo medio hasta que aparezcan `n` lágrimas es `n / 0,03 + 59 × (n − 1)` segundos. La estimación supone una tormenta continua y que el jugador recoge todas las lágrimas. Conseguir netherita o esperar otra tormenta añade tiempo.

| Elección | Materiales | Tiempo medio de tormenta para generar las lágrimas |
| --- | --- | --- |
| Fabricar el amuleto | 4 lágrimas y 1 lingote de netherita | 5 min 10 s |
| Desbloquear el epílogo | 6 lágrimas si se completan los tres combos al primer intento | 8 min 15 s |
| Conseguir ambos | 10 lágrimas y 1 lingote de netherita | 14 min 24 s |

## Partida delegada en supervivencia

El 29 de noviembre de 2026 un cliente de protocolo jugó en español en Paper 1.20, en supervivencia y sin permisos de operador. Se fijó una tormenta en un mundo llano en dificultad fácil con los monstruos desactivados. El cliente caminó hasta las lágrimas del suelo. Se conservaron la probabilidad del 3 %, la espera de 60 segundos entre drops y la ventana de cuatro segundos del combo.

| Tiempo desde la entrada | Resultado observado |
| --- | --- |
| 4 min 58 s | Cuarta lágrima en el inventario. Sin lingote de netherita, elegimos seguir reuniendo lágrimas para la Crónica. |
| 10 min 04 s | Sexta lágrima recogida. Un clic en el suelo protegido del spawn conservó el saldo y el progreso. |
| 12 min 24 s | Tras reconectar al mismo mundo y apuntar al aire, completamos los tres combos. Gastamos seis lágrimas. Durante los combos cayó una séptima y quedó una en el inventario. Con `/cdash chronicle` conseguimos la copia nueva, la usamos y recibimos la confirmación de apertura del servidor. |

El libro en español añadió tres páginas a las seis originales. El ejemplar antiguo conservó las seis. Mantenemos el coste inicial porque los seis impulsos ya sirven para desplazarse y permiten desbloquear el relato durante la misma tormenta. Conseguir netherita sigue dando un motivo para reservar cuatro lágrimas para el amuleto. La sesión mide el tiempo bajo tormenta continua y el gasto del reto. La espera hasta que empiece una tormenta y la obtención de netherita quedan fuera de la medición.

Después de abrir el libro, el cliente continuó recogiendo lágrimas en la misma partida de Paper 1.20. Alcanzó diez recogidas en 16 min 15 s desde la entrada, incluidas las reconexiones. Terminó con cuatro lágrimas, los dos libros y el contador en 3/3.

### Repetición en Paper 26.3

En un primer mundo, el cliente recogió una lágrima antes de morir por el ataque de un zombi. La segunda partida comenzó desde cero en otro mundo llano, con tormenta preparada y aparición de criaturas desactivada. El servidor desconectó al cliente de protocolo durante su recorrido. Tras reconectar recuperó sus tres lágrimas y siguió recogiendo las demás. Los intervalos de generación fueron de al menos 60 segundos, incluida la pausa.

Desde la entrada en ese segundo mundo pasaron **8 min 44 s** hasta reunir las seis lágrimas. Los tres combos dejaron saldos de cuatro, dos y cero, y el contador llegó a 3/3. El cliente recibió la confirmación de apertura del libro en español con nueve páginas y conservó su copia original de seis.

## Recepción de jugadores humanos

Permanece pendiente conocer si las personas quieren perseguir el epílogo o reservar lágrimas para el amuleto, y si repetirían su decisión al mismo coste. La partida delegada puede comprobar el ciclo de obtención y gasto y apoyar una decisión inicial de diseño; no mide diversión, interés narrativo ni preferencias humanas. Estas preguntas se recogerán por separado tras publicar la versión.
