# Roadmap de CelestialDash

Actualizado el 30 de noviembre de 2026. La versión estable **1.4.0** incorpora el diario personal y la lectura por capítulos. [Versiones publicadas](https://github.com/Miniico/CelestialDash/releases).

## Próximas versiones

**El siguiente hito es la 1.5.0, los recorridos de dash.** La primera tarea es permitir que un administrador defina la salida, los puntos intermedios y la meta de una ruta. Las versiones siguientes son objetivos de desarrollo. El número definitivo se asigna al cerrar el alcance de cada entrega.

### 1.4.0 — Diario personal

- [x] Añadir `/cdash journal` a la ayuda. Mostrar el progreso hacia el epílogo, el primer amuleto fabricado y la primera purificación lograda. Registrar la primera fecha en UTC.
- [x] Leer los datos de la 1.3.0 con progreso 0/3, 2/3 y 3/3. Quien completó el reto antes de actualizar ve «Completado antes de iniciar el diario». El registro de crafteos y purificaciones empieza al actualizar.
- [x] Verificar que los hitos y sus fechas pertenecen al jugador, sobreviven al reinicio y respetan el desbloqueo de la Crónica. La suite incluye la recuperación de una copia con el final.
- [x] Añadir el botón «Leer epílogo» y la lectura por capítulo desde el diario. En Paper 1.20 el epílogo en español abrió un libro virtual de dos páginas; en 26.3 abrió un diálogo nativo con el texto completo. Se comprobó el inventario antes y después de leer.

El candidato superó 236 pruebas Maven y 65 comprobaciones con clientes de protocolo en servidores Paper (32 en 1.20 y 33 en 26.3). Se prepararon ingredientes, veneno y contadores heredados para comprobar el crafteo, la purificación y el tercer doble salto mediante interacciones reales del cliente.

### 1.5.0 — Recorridos de dash

- [ ] Permitir que un administrador marque salida, puntos de paso y meta en un mundo existente. Un jugador podrá elegir una ruta, iniciarla y completarla en solitario usando al menos un doble dash.
- [ ] **Prueba de salida:** completar una ruta con dos puntos intermedios y recibir la confirmación una sola vez. Saltarse un punto impide completarla. Morir, teletransportarse o cambiar de mundo cancela ese intento y permite volver a empezar.

### 1.6.0 — Contrarreloj y marcas personales

- [ ] Añadir una modalidad cronometrada a los recorridos. Mostrar el tiempo al llegar a meta, la mejor marca personal y la diferencia entre ambas.
- [ ] **Prueba de salida:** correr la misma ruta dos veces y conservar la mejor marca tras reiniciar. Abandonar a mitad de carrera conserva el récord. Si el administrador mueve un punto, empezar una clasificación para la nueva disposición.

### 1.7.0 — Altar de recarga del amuleto

- [ ] Permitir al administrador habilitar un altar en una ubicación concreta. Probar como coste inicial una lágrima por recuperar una carga de un amuleto parcialmente gastado. La última carga sigue consumiendo el objeto.
- [ ] **Prueba de salida:** con dos amuletos distintos, recargar únicamente el elegido y respetar su capacidad original. Probar un amuleto lleno, una lágrima vanilla y un altar bloqueado por WorldGuard. En los tres casos deben conservarse objetos y cargas.

### 1.8.0 — Reglas por mundo

- [ ] Permitir que un servidor ajuste la generación de lágrimas y la recarga del dash por mundo. Los mundos sin perfil heredan la configuración global. Documentar cómo se combinan los perfiles con las listas de mundos excluidos y sus permisos existentes.
- [ ] **Prueba de salida:** configurar un mundo de supervivencia y otro de recorridos con reglas distintas. Cambiar de mundo durante una recarga debe respetar el tiempo que ya quedaba. Verificar también la actualización de un servidor que solo tiene ajustes globales.

### 1.9.0 — Expedición cooperativa de tormenta

- [ ] Permitir que varios jugadores se inscriban en una expedición y activen balizas distintas con un doble dash durante la misma tormenta. Completar el recorrido conjunto desbloquea una entrada del diario a quienes contribuyeron.
- [ ] **Prueba de salida:** dos jugadores activan balizas diferentes y cada uno recibe el hito una vez. Un espectador y un participante sin contribuciones quedan fuera de la recompensa. Si termina la tormenta antes de la última baliza, el siguiente intento empieza desde cero.

### 1.10.0 — Integración con otros plugins

- [ ] Exponer eventos documentados al completar un hito del diario, un recorrido y una expedición. Añadir a PlaceholderAPI el progreso de la Crónica y la mejor marca de un recorrido para que los servidores puedan mostrarlos en sus marcadores.
- [ ] **Prueba de salida:** un plugin de ejemplo recibe un único evento por finalización y puede identificar al jugador y al objetivo. Comprobar el marcador antes y después de una carrera y repetir el arranque sin PlaceholderAPI.

Cada hito se probará en Paper 1.20 y 26.3, incluida la actualización desde la estable anterior. Los cambios de texto usarán los catálogos de idiomas existentes. Si un hito se fusiona con otro o se aplaza, se ajustará la numeración prevista antes de publicar. Los parches se reservarán para correcciones comprobadas.

## Cómo elegimos la versión

Partimos siempre de la **última versión estable publicada**. Antes de asignar número, agrupamos los cambios que llegarán juntos y elegimos el salto de mayor impacto para quienes juegan, administran servidores o integran el plugin. Usamos el esquema [mayor.menor.parche de SemVer](https://semver.org/lang/es/).

| Salto | Cuándo se aplica | Ejemplo para el siguiente envío tras 1.4.0 |
| --- | --- | --- |
| Parche | Corrige el comportamiento prometido y conserva la compatibilidad. | **1.4.1** si se corrige un cobro duplicado de lágrimas. |
| Menor | Añade una capacidad compatible. Los mundos, objetos, permisos, comandos y configuraciones existentes siguen funcionando. El parche vuelve a cero. | **1.5.0** si se añaden los recorridos de dash. |
| Mayor | Rompe una compatibilidad anunciada o exige una migración manual para seguir usando algo que ya funcionaba. El menor y el parche vuelven a cero. | **2.0.0** si se retira el soporte para Paper 1.20 o los amuletos existentes dejan de funcionar sin conversión manual. |

Una corrección de documentación, una imagen promocional o una nueva ronda de pruebas por sí solas conservan la versión del plugin. Se pueden reunir varias funciones compatibles en la misma menor. Tras publicar `1.4.0`, un parche urgente podría salir como `1.4.1` mientras continúa el desarrollo de la siguiente menor.

**Del prototipo a la publicación.** En desarrollo Maven usa `X.Y.Z-SNAPSHOT`. Si distribuimos una compilación concreta para pruebas, la identificamos como `X.Y.Z-beta.1`, `beta.2`, etc. Para publicar la estable revisamos el alcance real y su compatibilidad, cerramos los criterios de salida y usamos el mismo `X.Y.Z` en Maven, el JAR, la etiqueta `vX.Y.Z` y las fichas públicas. Cada versión publicada conserva su identificador.

**Decisión de versión.** Pasamos de 1.3.0 a **1.4.0** porque el diario añade hitos personales y permite leer los capítulos desbloqueados desde el chat. Los mundos, los objetos y la configuración existente siguen funcionando.

**Historial.** La secuencia pública pasó de [1.1.8](https://github.com/Miniico/CelestialDash/releases/tag/v1.1.8) a [1.2.1](https://github.com/Miniico/CelestialDash/releases/tag/v1.2.1). Los números 1.1.9 y 1.2.0 identificaban etapas internas de este plan. La 1.2.1 incorporó los idiomas editables y conserva su número histórico. En adelante, las etapas que todavía no tengan un alcance definido llevarán un nombre de trabajo.

## Cómo seguir este roadmap

- Revisar las tareas abiertas de la etapa activa.
- Marcar una tarea como completada únicamente cuando su implementación y validación estén terminadas.
- Registrar las decisiones de diseño y enlazar los commits, PR o resultados de pruebas que las justifican.
- Distinguir la suite automática, los clientes de protocolo en servidores reales y la recepción de jugadores humanos.
- Ajustar el alcance futuro según el feedback de jugadores.

## 1.1.8 — Fiabilidad

**Objetivo:** asegurar el comportamiento del dash, los drops y el amuleto.

- [x] Decidir si las lágrimas aparecen con lluvia o únicamente con tormenta eléctrica; alinear código, documentación y pruebas. Decisión: solo tormenta eléctrica (lluvia y truenos activos).
- [x] Definir si el dash es horizontal con elevación fija o sigue la dirección de la mirada; alinear comportamiento y documentación. Decisión: conservar elevación fija; mirar arriba/abajo reduce el impulso horizontal y no cambia la velocidad vertical.
- [x] Probar el segundo dash, sus multiplicadores y el consumo de una lágrima por impulso (pruebas automatizadas).
- [x] Probar el rechazo de un tercer clic durante el cooldown y la caducidad de la ventana del combo (pruebas automatizadas).
- [x] Probar la inmunidad de caída y su expiración (pruebas automatizadas).
- [x] Probar reconexión, muerte, teletransporte y cambio de mundo durante el combo o la inmunidad. Cobertura automática y doce escenarios reales por servidor, incluidos rotación y teletransporte cancelado; se conserva el cooldown. Véase el [registro del 2026-11-25](docs/mechanics-validation-2026-11-25.md).
- [x] Verificar en servidor real el crafteo con Shift, varios amuletos consecutivos e inventarios casi llenos. Repetido en 1.20 y 26.3 con clics del cliente y auditoría: capacidad del inventario, ingredientes inválidos y consumo exacto. En 1.20 la secuencia múltiple fue 3 normales + 5 con Shift; en 26.3 un Shift extrajo 8. Véase el [registro del 2026-11-24](docs/crafting-validation-2026-11-24.md).
- [x] Verificar que los amuletos conservan identidades y cargas independientes. Dos amuletos crafteados consecutivamente en cada servidor conservan UUID distintos; al usar uno pasa de 3 a 2 cargas y el otro mantiene 3. Comprobado en 1.20 y 26.3 con auditoría del uso real.
- [x] Comprobar interacciones con plugins de protección en servidor real. Matriz WorldGuard completada en 1.20 y 26.3 sin OP ni bypass: cofre denegado, reintentos permitidos sin cooldown gastado y objetos conservados en interacciones vanilla. Véase el [registro y sus límites](docs/protection-validation-2026-11-24.md).
- [x] Completar las comprobaciones manuales de dirección, segundo dash, cooldown, caída, clima y cambios de contexto en ambos servidores. Cinco ángulos en ambos impulsos, tercero rechazado, ventana caducada, tres caídas físicas, doce contextos y drops solo en tormenta con cooldown conservado al reconectar. El [informe real](docs/mechanics-validation-2026-11-25.md) distingue resultados, intervenciones del auxiliar y límites.
- [x] Publicar los resultados de validación, los cambios y las limitaciones conocidas. Véase el [informe de validación 1.1.8](docs/validation-1.1.8.md), que distingue resultados automáticos, comprobaciones reales y tareas pendientes; no anuncia una release ni cierra el hito.

**Criterio de salida:** pruebas automáticas aprobadas y comprobaciones en servidor real sin pérdidas ni duplicaciones de objetos en los escenarios anteriores.

**Estado de validación (2026-11-25):** la matriz de fiabilidad descrita está completada en Paper 1.20 y 26.3, junto al último resultado de 111 pruebas automáticas aprobadas. Esto permite continuar la etapa de experiencia de juego. La PR sigue en borrador y aún no se ha publicado una release 1.1.8; otras combinaciones y la distribución completa corresponden a 1.2.0.

**Decisión sobre cambios de contexto:**

- Desconexión, muerte, cambio de mundo y teletransporte efectivo a otra posición cancelan combo, inmunidad y estela; conservan el cooldown. Teletransportes cancelados o solo de rotación no los cancelan.

Los casos de crafteo múltiple se completaron en la repetición del 2026-11-24. Los apartados históricos siguientes conservan el estado que tenían al registrarse.

**Preparación del crafteo (2026-10-29):** cuatro pruebas adicionales verifican UUID distintos, cargas independientes, overflow de un inventario MockBukkit lleno y rechazo de una lágrima vanilla en cualquiera de los cuatro huecos. Suite completa: 93 pruebas aprobadas. Se corrige también `api-version` como texto para permitir cargar el JAR en Paper 1.20. El [protocolo de crafteo manual](docs/amulet-crafting-tests.md) registra los casos pendientes de clic normal, Shift y capacidad del inventario. Estas comprobaciones automáticas no demuestran el consumo real de ingredientes ni el crafteo con Shift; las casillas manuales siguen abiertas.

**Validación del combo (2026-10-28):** suite de 89 pruebas aprobadas sin fallos ni omisiones. Quince casos nuevos usan un reloj controlado, sin esperas, para comprobar límites del combo y cooldown, protección de una sola caída, expiración, duración cero y cambios de contexto. Pruebas en el cliente y servidor real pendientes.

**Validación de la dirección (2026-10-28):** se conserva la mecánica existente. Diez casos automatizados cubren mirar al frente, a ±45° y a ±90° en el primer y segundo dash, con cambio de mirada entre impulsos, multiplicadores independientes y consumo de lágrimas. Suite completa: 74 pruebas aprobadas, sin fallos ni omisiones. Validación visual en servidor real pendiente.

**Validación del clima (2026-10-28):** compilación y suite Maven verificadas con Java 17; 64 pruebas aprobadas, sin fallos ni omisiones. Las pruebas distinguen cielo despejado, lluvia normal, tormenta eléctrica y truenos sin lluvia, y conservan las comprobaciones de cooldown y reconexión. La comprobación manual del cambio en servidor real sigue pendiente.

## Experiencia de juego (hito interno 1.1.9)

**Objetivo:** comunicar mejor el estado de las mecánicas.

- [x] Añadir una barra de acción configurable para el cooldown y la disponibilidad del segundo dash. Al sostener una lágrima, la barra indica si el dash está listo, cuánto dura la ventana del segundo impulso o cuántos segundos quedan de cooldown. Las 19 pruebas nuevas cubren configuración, cambios de estado, prioridad de avisos y recarga. La suite completa pasa 130 pruebas con Java 17. En el cliente 26.3 se vieron `Ready`, `Second dash » 3.6s`, el cooldown de `5s` y la vuelta a `Ready`. Al ejecutar el segundo impulso también se vio el cooldown de `9s`. En el cliente 1.20 también se vieron `Ready`, `Second dash » 3.8s`, el cooldown de `6s` y la vuelta a `Ready`. [Configuración](README.md#configuration).
- [x] Reducir los mensajes repetidos del dash en el chat. Por defecto, con la barra activa, ambos impulsos omiten el mensaje de éxito. Desactivar la barra o activar `dash-success-chat-enabled` recupera los textos personalizados. En el cliente 1.20 se comprobó el primer impulso con el chat limpio y el aviso de cooldown al reintentar tarde. La suite de 138 pruebas incluye los dos impulsos, las combinaciones de configuración y la recarga.
- [x] Mostrar las cargas restantes del amuleto. En Minecraft 1.20 y 26.3, tres purificaciones con el primer amuleto mostraron `2/3`, `1/3` y el aviso de agotamiento `0/3` sobre la barra rápida. En ambos clientes desapareció el primer amuleto y la descripción del segundo siguió mostrando `3/3`. La prueba usó dos amuletos de prueba en un mundo separado por versión, con el cooldown a cero y veneno reaplicado entre usos. La suite de 151 pruebas incluye la recuperación del máximo de amuletos antiguos y su conservación tras una recarga. [Configuración del amuleto](README.md#celestial-amulet).
- [x] Mejorar la ayuda de comandos para jugadores y administradores. En Paper 1.20 y 26.3, un jugador pudo recuperar su Crónica y los cuatro comandos administrativos le denegaron el acceso. Con permiso de administrador se ejecutaron los ejemplos de entrega de lágrimas y crónicas, reenvío del pack y recarga con `/celestialdash` y `/cdash`. Ambos clientes mostraron la solicitud opcional del pack y registraron su rechazo. La suite de 163 pruebas incluye 12 nuevas sobre ayuda, permisos, ejemplos y autocompletado. [Guía de comandos](README.md#commands).

## Distribución y compatibilidad (hito interno 1.2.0)

**Objetivo:** facilitar la instalación, actualización y publicación.

- [x] Automatizar la generación y publicación del JAR y del resource pack. El flujo de [publicación](.github/workflows/release.yml) compila y prueba el plugin, genera el ZIP desde sus fuentes y comprueba ambos archivos antes de hacer pública la versión.
- [x] Generar el SHA-1 a partir del ZIP publicado. Maven empaqueta las fuentes e incorpora la huella de ese ZIP al JAR. Comprobado el 2026-11-28 con la descarga pública de la 1.1.8 y con una textura modificada en una compilación incremental.
- [x] Establecer una única fuente oficial del resource pack y documentar su relación con CelestialDashPack. El [README](README.md#optional-resource-pack) identifica las fuentes editables, la descarga de cada versión y la distribución histórica.
- [x] Publicar la [tabla de compatibilidad probada](README.md#tested-server-compatibility) con las versiones de Minecraft, Paper y Java, las comprobaciones realizadas y las pendientes en cada entorno.
- [x] Comprobar arranque, doble dash, crafteo con Mayús, Crónica, PlaceholderAPI y descarga del pack en 24 builds de Spigot, 21 de Paper y 19 de Purpur. La [matriz por versión y servidor](docs/server-compatibility-1.1.8.md) cubre las 24 versiones anunciadas e identifica las ocho combinaciones para las que el distribuidor carece de una versión exacta.
- [x] Publicar la [guía de instalación y actualización desde 1.1.7](docs/install-and-upgrade.md).
- [x] Verificar la instalación limpia en ambas versiones de Paper y la actualización entre los JAR publicados en 26.3. En Paper 1.20, el ensayo con datos antiguos necesitó corregir la declaración de API en una copia de la 1.1.7. [Resultados de instalación y migración](docs/install-validation-1.1.8.md).

**Criterio de salida:** instalación limpia y actualización desde 1.1.7 verificadas, con compatibilidad documentada y artefactos de publicación coherentes.

## 1.2.1 — Idiomas y personalización

**Objetivo:** adaptar el plugin a distintos servidores sin recompilar.

- [x] Extraer mensajes, nombres y descripciones de objetos y textos de la crónica a archivos de idioma. Inglés y español cubren todo el plugin. La Crónica conserva también sus traducciones al portugués, italiano, francés y ruso.
- [x] Definir el inglés como idioma predeterminado y como alternativa para las claves ausentes. Se puede cambiar el idioma del servidor y elegir si la Crónica sigue al cliente o al servidor.
- [x] Conservar los ajustes y textos personalizados de la configuración 1.1.8. Verificado con un jugador conectado en Paper 1.20 y 26.3.
- [x] Documentar cómo añadir, recargar y mantener traducciones. La [guía de idiomas y registro de pruebas](docs/languages.md) incluye el procedimiento de actualización.

**Criterio de salida:** añadir una traducción no requiere recompilar y actualizar conserva los ajustes existentes.

## Beta con jugadores — Antes de 1.3.0

- [x] Decidir el equilibrio inicial del amuleto. Se mantienen las cuatro lágrimas, el lingote de netherita, las tres cargas y los 60 segundos entre usos. Una carga puede quitar varios efectos dañinos y apagar el fuego en una sola activación. El coste sitúa el amuleto como reserva para expediciones peligrosas. Es una decisión de diseño, pendiente de contrastar con jugadores en supervivencia.
- [x] Dar por suficiente el aviso del segundo dash. Tras el primer impulso, la barra muestra «Segundo salto» y el tiempo que queda para repetirlo (4 segundos por defecto). La ejecución del combo ya se verificó en Paper 1.20 y 26.3. Se cierra por criterio de diseño, sin una prueba adicional con jugadores nuevos.
- [x] Mantener el equilibrio inicial del dash en supervivencia y PvP por criterio de diseño. Cada impulso concede Regeneración I durante 5 segundos. El segundo protege de una sola caída durante los 2 segundos siguientes. Si los duelos muestran que escapar y curarse repetidamente resulta demasiado fácil, probar la regeneración solo en el primer impulso.
- [x] Medir el impacto de las partículas con seis jugadores haciendo dash a la vez. En Paper 1.20 la media pasó de 0,533 a 0,597 ms por tick. En Paper 26.3 pasó de 0,726 a 0,711 ms. Ninguno de los 3.840 ticks medidos superó los 50 ms. Se mantienen los valores por defecto. [Método, tráfico por cliente y resultados por ronda](docs/particle-performance-2026-11-28.md).
- [x] Registrar los resultados y elegir el alcance de la 1.3.0. Se mantiene el equilibrio inicial del amuleto y del dash por decisión de diseño. La medición con seis clientes respalda conservar las partículas por defecto en los dos servidores probados.

## Progresión celestial en 1.3.0

**Objetivo:** dar objetivos a medio plazo dentro del ciclo tormenta → lágrimas → dash/amuleto.

- [x] Elegir un desafío personal de dominio del segundo dash. El combo ya tiene una señal de disponibilidad y su ejecución está probada. Una recompensa narrativa da a los jugadores un motivo para gastar lágrimas en dominarlo, mientras el amuleto sigue siendo una razón para guardarlas.
- [x] Diseñar y probar el reto de los tres dobles dashes. El prototipo `1.3.0-SNAPSHOT` superó 201 pruebas automáticas y 15 comprobaciones en cada servidor. [Pruebas en Paper 1.20 y 26.3](docs/chronicle-epilogue-prototype.md).
- [x] Mantener tres dobles dashes. Las seis lágrimas se gastan en los impulsos y el epílogo se obtiene como recompensa. El amuleto conserva su receta de cuatro lágrimas y un lingote de netherita.
- [x] Recoger las lágrimas durante una tormenta, gastar seis en tres combos y abrir la Crónica ampliada con un cliente de supervivencia sin permisos de operador. [Resultados de la partida](docs/chronicle-epilogue-prototype.md#partida-delegada-en-supervivencia).

**Resultado.** En la partida de Paper 1.20 se recogió la sexta lágrima en 10 min 04 s. El servidor confirmó la apertura del nuevo libro en español con sus nueve páginas.

### Funcionamiento del reto

Completar tres dobles dashes desbloquea el epílogo de la Crónica. Cada combo consume dos lágrimas si se completa dentro de la ventana de cuatro segundos.

- La ayuda de `/cdash` muestra la meta y el progreso personal. Cada segundo impulso ejecutado suma un punto. Un intento bloqueado o una ventana de combo agotada conserva el contador anterior.
- Al llegar a tres, el jugador recibe un aviso una sola vez. Las nuevas copias de `/cdash chronicle` incluyen el epílogo en el idioma del libro. Los ejemplares anteriores conservan sus páginas.
- La decisión de equilibrio y el coste medido durante la tormenta se detallan en el [informe de supervivencia](docs/chronicle-epilogue-prototype.md#partida-delegada-en-supervivencia).

## Seguimiento manual — 2026-10-29

Paper 26.3: observadas extracciones normales y con Shift, con 16 amuletos y 16 identidades únicas. Verificada independencia de cargas: uno pasa de 3 a 2 y los otros 15 permanecen en 3. El [registro de pruebas](docs/amulet-crafting-tests.md) mantiene pendientes inventario lleno/casi lleno, ingredientes falsos y todas las comprobaciones en 1.20. El bloque completo de crafteo sigue abierto.

## Seguimiento manual — 2026-11-24

El usuario confirmó que los casos guiados de crafteo funcionaban en 26.3, incluidos inventario lleno/casi lleno e ingredientes inválidos. Esa confirmación no se extendió a 1.20 ni a plugins de protección. Las repeticiones posteriores de crafteo y protección de ambas versiones figuran más abajo. Véase el [registro de pruebas](docs/amulet-crafting-tests.md).

## Protecciones — preparación y pruebas automáticas (2026-11-24)

WorldGuard y WorldEdit están instalados y su arranque junto a CelestialDash está verificado: Paper 1.20 con WorldGuard 7.0.9/WorldEdit 7.2.15/Java 17; Paper 26.3 con WorldGuard 7.0.21/WorldEdit 7.4.6/Java 25. Suite Maven: 111 pruebas aprobadas, incluidas 18 nuevas de contrato de interacción con protección simulada. El [protocolo de protección](docs/protection-tests.md) distingue estas comprobaciones de la matriz real completada posteriormente. La etapa 1.1.8 continúa abierta.

## Repetición del crafteo y uso — 2026-11-24

Completados en ambos servidores el crafteo normal, dos amuletos consecutivos, Shift, inventario con un hueco/lleno y las cuatro posiciones con una lágrima vanilla. El uso real elimina veneno y fuego y solo reduce la carga del amuleto usado; se conservan las identidades. Modelos del pack observados en ambos clientes. Inventarios y estado originales recuperados y servidores detenidos limpiamente. El [registro completo](docs/crafting-validation-2026-11-24.md) precisa la secuencia mixta de 1.20 y la extracción única de ocho de 26.3.

## Protecciones — matriz real completada (2026-11-24)

Completados 14 casos lógicos en cada servidor, con 30 clics reales en total por una repetición adicional en 1.20. WorldGuard deniega el cofre sin gastar lágrimas, cargas ni cooldown; el reintento fuera de la región funciona. Mesa, piedra y aire se comportan según la decisión real del evento: estas flags no prohíben todo uso de CelestialDash dentro de una región. Inventarios, posición, estado y OP recuperados; regiones temporales retiradas y servidores detenidos. El [informe de protección](docs/protection-validation-2026-11-24.md) registra resultados, repetición y límites. La matriz manual de las demás mecánicas se completó al día siguiente.

## Mecánicas — matriz real completada (2026-11-25)

Completadas dirección, combo, cooldown, caída, clima y cambios de contexto en Paper 1.20 y 26.3. La auditoría confirma consumos exactos, seis caídas físicas en total y doce escenarios de contexto por versión, sin anomalías detectadas. La tormenta produce lágrimas y la reconexión no adelanta el siguiente drop; lluvia normal y cielo despejado no producen lágrimas en las oportunidades observadas con probabilidad temporal 1. No hizo falta modificar código de producción. Se recuperaron los objetos y estado originales y se conservaron las copias de seguridad. El [registro completo](docs/mechanics-validation-2026-11-25.md) documenta los límites y la recuperación. Siguiente trabajo de producto: barra de acción configurable para cooldown y disponibilidad del segundo dash, en 1.1.9.
