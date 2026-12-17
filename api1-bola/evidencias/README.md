# Evidencias del caso API1 (BOLA)

En esta carpeta se guardan las evidencias de cada ejecución de la ficha de prueba (apartados 3 y 6 del [README del caso](../README.md)). Cada ficha se ejecuta al menos dos veces: una durante la implementación del caso y otra durante la verificación de reproducibilidad, partiendo siempre del ejemplo reiniciado (`docker compose down` y `docker compose up --build`). Hay además una tercera ejecución (e3), más ligera, en un equipo limpio con Windows 11: la colección de Postman del caso, ejecutada con el *Collection Runner* y sin capturas paso a paso (ver [Verificación en un equipo limpio](../../verificacion-entorno-limpio/README.md)).

## Qué se guarda

| Tipo | Formato | Cómo se obtiene |
|---|---|---|
| Capturas de pantalla | `.png` | Postman o Burp Suite, una por paso relevante (como mínimo, los pasos 5, 8, 9 y 10). |
| Logs de la aplicación | `.log` | `docker compose logs app > <fichero>.log` desde la carpeta del ejemplo, al terminar la ejecución. |

## Nombres de los ficheros

`<fecha>_<ejecución>_<versión>_<paso>_<descripción>.<ext>`, por ejemplo:

```
2026-12-16_e1_vulnerable_paso05_ana-consulta-pedido-4.png
2026-12-16_e1_vulnerable_paso09_bruno-consulta-pedido-4.png
2026-12-16_e1_corregido_paso10_ana-cancela-pedido-1.png
2026-12-16_e1_corregido_logs.log
```

- `<ejecución>`: `e1` (implementación), `e2` (verificación de reproducibilidad) o `e3` (comprobación en un equipo limpio; sus ficheros se nombran como se indica en el último apartado).
- `<versión>`: `vulnerable` o `corregido`.

## Registro de resultados

Una fila por paso y versión. «Resultado obtenido» recoge lo observado (código HTTP y lo relevante del cuerpo); «Evidencia» enlaza el fichero.

| Fecha | Ejecución | Versión | Paso | Resultado esperado | Resultado obtenido | ¿Coincide? | Evidencia |
|---|---|---|---|---|---|---|---|
| 16/12/2026 | e1 | vulnerable | 3 | 200, solo los pedidos de ana | 200, listado que empieza por el pedido 1 de ana (la captura no muestra el listado completo) | Sí | [captura](2026-12-16_e1_vulnerable_paso03_ana-lista-pedidos.png) |
| 16/12/2026 | e1 | vulnerable | 4 | 200 con el pedido 1 | 200 con el pedido 1 de ana (PENDIENTE, 103,90) | Sí | [captura](2026-12-16_e1_vulnerable_paso04_ana-consulta-pedido-1.png) |
| 16/12/2026 | e1 | vulnerable | 5 | 200 con el pedido de bruno | 200 con el pedido 4 de bruno (PENDIENTE, 94,94) | Sí | [captura](2026-12-16_e1_vulnerable_paso05_ana-consulta-pedido-4.png) |
| 16/12/2026 | e1 | vulnerable | 6 | 200 con otro pedido de bruno | 200 con el pedido 5 de bruno (ENVIADO, 114,40) | Sí | [captura](2026-12-16_e1_vulnerable_paso06_ana-consulta-pedido-5.png) |
| 16/12/2026 | e1 | vulnerable | 7 | 404 «Pedido no encontrado» | 404 «Pedido no encontrado»; único aviso `WARN` del log | Sí | [captura](2026-12-16_e1_vulnerable_paso07_ana-consulta-pedido-inexistente.png) · [log](2026-12-16_e1_vulnerable_logs.log) |
| 16/12/2026 | e1 | vulnerable | 8 | 200, pedido de bruno cancelado | 200, el pedido 4 pasa a CANCELADO | Sí | [captura](2026-12-16_e1_vulnerable_paso08_ana-cancela-pedido-4.png) |
| 16/12/2026 | e1 | vulnerable | 9 | 200, `"estado": "CANCELADO"` | 200, `"estado": "CANCELADO"` | Sí | [captura](2026-12-16_e1_vulnerable_paso09_bruno-consulta-pedido-4.png) |
| 16/12/2026 | e1 | vulnerable | 10 | 200, `"estado": "CANCELADO"` | 200, el pedido 1 de ana pasa a CANCELADO | Sí | [captura](2026-12-16_e1_vulnerable_paso10_ana-cancela-pedido-1.png) |
| 16/12/2026 | e1 | corregido | 3 | 200, solo los pedidos de ana | 200, listado que empieza por el pedido 1 de ana (la captura no muestra el listado completo) | Sí | [captura](2026-12-16_e1_corregido_paso03_ana-lista-pedidos.png) |
| 16/12/2026 | e1 | corregido | 4 | 200 con el pedido 1 | 200 con el pedido 1 de ana (PENDIENTE, 103,90) | Sí | [captura](2026-12-16_e1_corregido_paso04_ana-consulta-pedido-1.png) |
| 16/12/2026 | e1 | corregido | 5 | 404, sin datos del pedido | 404 «Pedido no encontrado», sin datos del pedido; aviso `WARN` | Sí | [captura](2026-12-16_e1_corregido_paso05_ana-consulta-pedido-4.png) · [log](2026-12-16_e1_corregido_logs.log) |
| 16/12/2026 | e1 | corregido | 6 | 404, sin datos del pedido | 404 «Pedido no encontrado», sin datos del pedido; aviso `WARN` | Sí | [captura](2026-12-16_e1_corregido_paso06_ana-consulta-pedido-5.png) · [log](2026-12-16_e1_corregido_logs.log) |
| 16/12/2026 | e1 | corregido | 7 | 404 «Pedido no encontrado» | 404 «Pedido no encontrado», igual que los pasos 5 y 6; aviso `WARN` | Sí | [captura](2026-12-16_e1_corregido_paso07_ana-consulta-pedido-inexistente.png) · [log](2026-12-16_e1_corregido_logs.log) |
| 16/12/2026 | e1 | corregido | 8 | 404 y aviso `WARN` en el log | 404 «Pedido no encontrado»; el log tiene 4 avisos `WARN` (pasos 5 a 8) | Sí | [captura](2026-12-16_e1_corregido_paso08_ana-cancela-pedido-4.png) · [log](2026-12-16_e1_corregido_logs.log) |
| 16/12/2026 | e1 | corregido | 9 | 200, `"estado": "PENDIENTE"` | 200, `"estado": "PENDIENTE"`: el pedido de bruno no ha cambiado | Sí | [captura](2026-12-16_e1_corregido_paso09_bruno-consulta-pedido-4.png) |
| 16/12/2026 | e1 | corregido | 10 | 200, `"estado": "CANCELADO"` | 200, el pedido 1 de ana pasa a CANCELADO: el propietario puede cancelar sus pedidos | Sí | [captura](2026-12-16_e1_corregido_paso10_ana-cancela-pedido-1.png) |
| 16/12/2026 | e2 | vulnerable | 3 | 200, solo los pedidos de ana | 200, listado que empieza por el pedido 1 de ana (la captura no muestra el listado completo) | Sí | [captura](2026-12-16_e2_vulnerable_paso03_ana-lista-pedidos.png) |
| 16/12/2026 | e2 | vulnerable | 4 | 200 con el pedido 1 | 200 con el pedido 1 de ana (PENDIENTE, 103,90) | Sí | [captura](2026-12-16_e2_vulnerable_paso04_ana-consulta-pedido-1.png) |
| 16/12/2026 | e2 | vulnerable | 5 | 200 con el pedido de bruno | 200 con el pedido 4 de bruno (PENDIENTE, 94,94) | Sí | [captura](2026-12-16_e2_vulnerable_paso05_ana-consulta-pedido-4.png) |
| 16/12/2026 | e2 | vulnerable | 6 | 200 con otro pedido de bruno | 200 con el pedido 5 de bruno (ENVIADO, 114,40) | Sí | [captura](2026-12-16_e2_vulnerable_paso06_ana-consulta-pedido-5.png) |
| 16/12/2026 | e2 | vulnerable | 7 | 404 «Pedido no encontrado» | 404 «Pedido no encontrado»; único aviso `WARN` del log | Sí | [captura](2026-12-16_e2_vulnerable_paso07_ana-consulta-pedido-inexistente.png) · [log](2026-12-16_e2_vulnerable_logs.log) |
| 16/12/2026 | e2 | vulnerable | 8 | 200, pedido de bruno cancelado | 200, el pedido 4 pasa a CANCELADO | Sí | [captura](2026-12-16_e2_vulnerable_paso08_ana-cancela-pedido-4.png) |
| 16/12/2026 | e2 | vulnerable | 9 | 200, `"estado": "CANCELADO"` | 200, `"estado": "CANCELADO"` | Sí | [captura](2026-12-16_e2_vulnerable_paso09_bruno-consulta-pedido-4.png) |
| 16/12/2026 | e2 | vulnerable | 10 | 200, `"estado": "CANCELADO"` | 200, el pedido 1 de ana pasa a CANCELADO | Sí | [captura](2026-12-16_e2_vulnerable_paso10_ana-cancela-pedido-1.png) |
| 16/12/2026 | e2 | corregido | 3 | 200, solo los pedidos de ana | 200, listado que empieza por el pedido 1 de ana (la captura no muestra el listado completo) | Sí | [captura](2026-12-16_e2_corregido_paso03_ana-lista-pedidos.png) |
| 16/12/2026 | e2 | corregido | 4 | 200 con el pedido 1 | 200 con el pedido 1 de ana (PENDIENTE, 103,90) | Sí | [captura](2026-12-16_e2_corregido_paso04_ana-consulta-pedido-1.png) |
| 16/12/2026 | e2 | corregido | 5 | 404, sin datos del pedido | 404 «Pedido no encontrado», sin datos del pedido; aviso `WARN` | Sí | [captura](2026-12-16_e2_corregido_paso05_ana-consulta-pedido-4.png) · [log](2026-12-16_e2_corregido_logs.log) |
| 16/12/2026 | e2 | corregido | 6 | 404, sin datos del pedido | 404 «Pedido no encontrado», sin datos del pedido; aviso `WARN` | Sí | [captura](2026-12-16_e2_corregido_paso06_ana-consulta-pedido-5.png) · [log](2026-12-16_e2_corregido_logs.log) |
| 16/12/2026 | e2 | corregido | 7 | 404 «Pedido no encontrado» | 404 «Pedido no encontrado», igual que los pasos 5 y 6; aviso `WARN` | Sí | [captura](2026-12-16_e2_corregido_paso07_ana-consulta-pedido-inexistente.png) · [log](2026-12-16_e2_corregido_logs.log) |
| 16/12/2026 | e2 | corregido | 8 | 404 y aviso `WARN` en el log | 404 «Pedido no encontrado»; el log tiene 4 avisos `WARN` (pasos 5 a 8) | Sí | [captura](2026-12-16_e2_corregido_paso08_ana-cancela-pedido-4.png) · [log](2026-12-16_e2_corregido_logs.log) |
| 16/12/2026 | e2 | corregido | 9 | 200, `"estado": "PENDIENTE"` | 200, `"estado": "PENDIENTE"`: el pedido de bruno no ha cambiado | Sí | [captura](2026-12-16_e2_corregido_paso09_bruno-consulta-pedido-4.png) |
| 16/12/2026 | e2 | corregido | 10 | 200, `"estado": "CANCELADO"` | 200, el pedido 1 de ana pasa a CANCELADO: el propietario puede cancelar sus pedidos | Sí | [captura](2026-12-16_e2_corregido_paso10_ana-cancela-pedido-1.png) |

## Ejecución e3 (equipo limpio)

Comprobación en un equipo limpio con Windows 11 (procedimiento y versiones en [Verificación en un equipo limpio](../../verificacion-entorno-limpio/README.md)). Cada versión se arranca de cero y se ejecuta la colección completa con el *Collection Runner* de Postman. El script de la colección compara el código HTTP de cada respuesta con el esperado. La versión corregida se arranca otra vez de cero para ejecutar la colección de la base (`postman/pedidos-base.postman_collection.json`).

En lugar de una captura por paso, cada ejecución deja tres ficheros:

```
<fecha>_e3_<versión>_runner.png        # resultados del Runner
<fecha>_e3_<versión>_runner.json       # exportación de la ejecución desde Postman
<fecha>_e3_<versión>_logs.log          # docker compose logs de la aplicación
<fecha>_e3_corregido_base_runner.png   # lo mismo con la colección de la base
```

| Fecha | Versión | Colección | Resultado esperado | Resultado obtenido | ¿Coincide? | Evidencia |
|---|---|---|---|---|---|---|
| 17/12/2026 | vulnerable | Del caso | Códigos de la columna «vulnerable»: `ana` consulta y cancela pedidos de `bruno` (200) | 10 de 10 tests superados: pedidos 4 y 5 de `bruno` y cancelación del 4 con 200; un aviso `WARN` (pedido 999 inexistente) | Sí | [captura](2026-12-17_e3_vulnerable_runner.png) · [JSON](2026-12-17_e3_vulnerable_runner.json) · [log](2026-12-17_e3_vulnerable_logs.log) |
| 16/12/2026 | corregido | Del caso | Códigos de la columna «corregido»: 404 en los pedidos de `bruno`, con aviso `WARN` | 10 de 10 tests superados: 404 en los pedidos 4 y 5 y en la cancelación del 4; 4 avisos `WARN` (pedidos 4, 5 y 999, y cancelación del 4) | Sí | [captura](2026-12-16_e3_corregido_runner.png) · [JSON](2026-12-16_e3_corregido_runner.json) · [log](2026-12-16_e3_corregido_logs.log) |
| 17/12/2026 | corregido | De la base | Todos los códigos esperados: la corrección mantiene la funcionalidad de la base | 42 de 42 tests superados; 10 avisos `WARN`, los de los accesos rechazados de la colección | Sí | [captura](2026-12-17_e3_corregido_base_runner.png) · [JSON](2026-12-17_e3_corregido_base_runner.json) · [log](2026-12-17_e3_corregido_base_logs.log) |
