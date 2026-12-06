# Evidencias del caso API1 (BOLA)

En esta carpeta se guardan las evidencias de cada ejecución de la ficha de prueba (apartados 3 y 6 del [README del caso](../README.md)). Cada ficha se ejecuta al menos dos veces: una durante la implementación del caso y otra durante la verificación de reproducibilidad, partiendo siempre del ejemplo reiniciado (`docker compose down` y `docker compose up --build`).

## Qué se guarda

| Tipo | Formato | Cómo se obtiene |
|---|---|---|
| Capturas de pantalla | `.png` | Postman o Burp Suite, una por paso relevante (como mínimo, los pasos 5, 8 y 9). |
| Logs de la aplicación | `.log` | `docker compose logs app > <fichero>.log` desde la carpeta del ejemplo, al terminar la ejecución. |

## Nombres de los ficheros

`<fecha>_<ejecución>_<versión>_<paso>_<descripción>.<ext>`, por ejemplo:

```
2026-11-30_e1_vulnerable_paso05_ana-consulta-pedido-4.png
2026-11-30_e1_vulnerable_paso09_bruno-consulta-pedido-4.png
2026-11-30_e1_corregido_paso08_ana-cancela-pedido-4.png
2026-11-30_e1_corregido_logs.log
```

- `<ejecución>`: `e1` (implementación) o `e2` (verificación de reproducibilidad).
- `<versión>`: `vulnerable` o `corregido`.

## Registro de resultados

Una fila por paso y versión. «Resultado obtenido» recoge lo observado (código HTTP y lo relevante del cuerpo); «Evidencia» enlaza el fichero.

| Fecha | Ejecución | Versión | Paso | Resultado esperado | Resultado obtenido | ¿Coincide? | Evidencia |
|---|---|---|---|---|---|---|---|
| 30/11/2026 | e1 | vulnerable | 3 | 200, solo los pedidos de ana | 200, listado que empieza por el pedido 1 de ana (la captura no muestra el listado completo) | Sí | [captura](2026-11-30_e1_vulnerable_paso03_ana-lista-pedidos.png) |
| 30/11/2026 | e1 | vulnerable | 4 | 200 con el pedido 1 | 200 con el pedido 1 de ana | Sí | [captura](2026-11-30_e1_vulnerable_paso04_ana-consulta-pedido-1.png) |
| 30/11/2026 | e1 | vulnerable | 5 | 200 con el pedido de bruno | 200 con el pedido 4 de bruno (PENDIENTE, 94,94) | Sí | [captura](2026-11-30_e1_vulnerable_paso05_ana-consulta-pedido-4.png) |
| 30/11/2026 | e1 | vulnerable | 6 | 200 con otro pedido de bruno | 200 con el pedido 5 de bruno (ENVIADO, 114,40) | Sí | [captura](2026-11-30_e1_vulnerable_paso06_ana-consulta-pedido-5.png) |
| 30/11/2026 | e1 | vulnerable | 7 | 404 «Pedido no encontrado» | 404 «Pedido no encontrado»; único aviso `WARN` del log | Sí | [captura](2026-11-30_e1_vulnerable_paso07_ana-consulta-pedido-inexistente.png) · [log](2026-11-30_e1_vulnerable_logs.log) |
| 30/11/2026 | e1 | vulnerable | 8 | 200, pedido de bruno cancelado | 200, el pedido 4 pasa a CANCELADO | Sí | [captura](2026-11-30_e1_vulnerable_paso08_ana-cancela-pedido-4.png) · [log](2026-11-30_e1_vulnerable_logs.log) |
| 30/11/2026 | e1 | vulnerable | 9 | 200, `"estado": "CANCELADO"` | 200, `"estado": "CANCELADO"` | Sí | [captura](2026-11-30_e1_vulnerable_paso09_bruno-consulta-pedido-4.png) |
| 30/11/2026 | e1 | corregido | 3 | 200, solo los pedidos de ana | 200, listado que empieza por el pedido 1 de ana (la captura no muestra el listado completo) | Sí | [captura](2026-11-30_e1_corregido_paso03_ana-lista-pedidos.png) |
| 30/11/2026 | e1 | corregido | 4 | 200 con el pedido 1 | 200 con el pedido 1 de ana | Sí | [captura](2026-11-30_e1_corregido_paso04_ana-consulta-pedido-1.png) |
| 30/11/2026 | e1 | corregido | 5 | 404, sin datos del pedido | 404 «Pedido no encontrado», sin datos del pedido | Sí | [captura](2026-11-30_e1_corregido_paso05_ana-consulta-pedido-4.png) |
| 30/11/2026 | e1 | corregido | 6 | 404, sin datos del pedido | 404 «Pedido no encontrado», sin datos del pedido | Sí | [captura](2026-11-30_e1_corregido_paso06_ana-consulta-pedido-5.png) |
| 30/11/2026 | e1 | corregido | 7 | 404 «Pedido no encontrado» | 404 «Pedido no encontrado», igual que los pasos 5 y 6 | Sí | [captura](2026-11-30_e1_corregido_paso07_ana-consulta-pedido-inexistente.png) · [log](2026-11-30_e1_corregido_logs.log) |
| 30/11/2026 | e1 | corregido | 8 | 404 y aviso `WARN` en el log | 404 «Pedido no encontrado»; el log tiene 4 avisos `WARN` (pasos 5, 6, 7 y 8) | Sí | [captura](2026-11-30_e1_corregido_paso08_ana-cancela-pedido-4.png) · [log](2026-11-30_e1_corregido_logs.log) |
| 30/11/2026 | e1 | corregido | 9 | 200, `"estado": "PENDIENTE"` | 200, `"estado": "PENDIENTE"` | Sí | [captura](2026-11-30_e1_corregido_paso09_bruno-consulta-pedido-4.png) |
| 30/11/2026 | e2 | vulnerable | 3 | 200, solo los pedidos de ana | 200, listado que empieza por el pedido 1 de ana (la captura no muestra el listado completo) | Sí | [captura](2026-11-30_e2_vulnerable_paso03_ana-lista-pedidos.png) |
| 30/11/2026 | e2 | vulnerable | 4 | 200 con el pedido 1 | 200 con el pedido 1 de ana | Sí | [captura](2026-11-30_e2_vulnerable_paso04_ana-consulta-pedido-1.png) |
| 30/11/2026 | e2 | vulnerable | 5 | 200 con el pedido de bruno | 200 con el pedido 4 de bruno (PENDIENTE, 94,94) | Sí | [captura](2026-11-30_e2_vulnerable_paso05_ana-consulta-pedido-4.png) |
| 30/11/2026 | e2 | vulnerable | 6 | 200 con otro pedido de bruno | 200 con el pedido 5 de bruno (ENVIADO, 114,40) | Sí | [captura](2026-11-30_e2_vulnerable_paso06_ana-consulta-pedido-5.png) |
| 30/11/2026 | e2 | vulnerable | 7 | 404 «Pedido no encontrado» | 404 «Pedido no encontrado»; único aviso `WARN` del log | Sí | [captura](2026-11-30_e2_vulnerable_paso07_ana-consulta-pedido-inexistente.png) · [log](2026-11-30_e2_vulnerable_logs.log) |
| 30/11/2026 | e2 | vulnerable | 8 | 200, pedido de bruno cancelado | 200, el pedido 4 pasa a CANCELADO | Sí | [captura](2026-11-30_e2_vulnerable_paso08_ana-cancela-pedido-4.png) · [log](2026-11-30_e2_vulnerable_logs.log) |
| 30/11/2026 | e2 | vulnerable | 9 | 200, `"estado": "CANCELADO"` | 200, `"estado": "CANCELADO"` | Sí | [captura](2026-11-30_e2_vulnerable_paso09_bruno-consulta-pedido-4.png) |
| 30/11/2026 | e2 | corregido | 3 | 200, solo los pedidos de ana | 200, listado que empieza por el pedido 1 de ana (la captura no muestra el listado completo) | Sí | [captura](2026-11-30_e2_corregido_paso03_ana-lista-pedidos.png) |
| 30/11/2026 | e2 | corregido | 4 | 200 con el pedido 1 | 200 con el pedido 1 de ana | Sí | [captura](2026-11-30_e2_corregido_paso04_ana-consulta-pedido-1.png) |
| 30/11/2026 | e2 | corregido | 5 | 404, sin datos del pedido | 404 «Pedido no encontrado», sin datos del pedido | Sí | [captura](2026-11-30_e2_corregido_paso05_ana-consulta-pedido-4.png) |
| 30/11/2026 | e2 | corregido | 6 | 404, sin datos del pedido | 404 «Pedido no encontrado», sin datos del pedido | Sí | [captura](2026-11-30_e2_corregido_paso06_ana-consulta-pedido-5.png) |
| 30/11/2026 | e2 | corregido | 7 | 404 «Pedido no encontrado» | 404 «Pedido no encontrado», igual que los pasos 5 y 6 | Sí | [captura](2026-11-30_e2_corregido_paso07_ana-consulta-pedido-inexistente.png) · [log](2026-11-30_e2_corregido_logs.log) |
| 30/11/2026 | e2 | corregido | 8 | 404 y aviso `WARN` en el log | 404 «Pedido no encontrado»; el log tiene 4 avisos `WARN` (pasos 5, 6, 7 y 8) | Sí | [captura](2026-11-30_e2_corregido_paso08_ana-cancela-pedido-4.png) · [log](2026-11-30_e2_corregido_logs.log) |
| 30/11/2026 | e2 | corregido | 9 | 200, `"estado": "PENDIENTE"` | 200, `"estado": "PENDIENTE"` | Sí | [captura](2026-11-30_e2_corregido_paso09_bruno-consulta-pedido-4.png) |
