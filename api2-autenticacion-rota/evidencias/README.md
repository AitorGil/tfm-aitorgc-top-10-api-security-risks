# Evidencias del caso API2 (autenticación rota)

En esta carpeta se guardan las evidencias de cada ejecución de la ficha de prueba (apartados 3 y 6 del [README del caso](../README.md)). Cada ficha se ejecuta al menos dos veces: una durante la implementación del caso y otra durante la verificación de reproducibilidad, partiendo siempre del ejemplo reiniciado (`docker compose down` y `docker compose up --build`). Hay además una tercera ejecución (e3), más ligera, en un equipo limpio con Windows 11: la colección de Postman del caso, ejecutada con el *Collection Runner* y sin capturas paso a paso (ver [Verificación en un equipo limpio](../../verificacion-entorno-limpio/README.md)).

## Qué se guarda

| Tipo | Formato | Cómo se obtiene |
|---|---|---|
| Capturas de pantalla | `.png` | Postman o Burp Suite, una por paso relevante (como mínimo, los pasos 5, 6, 8, 9, 10 y 11). En los pasos con un token manipulado, conviene que se vea el token enviado (pestaña *Authorization* o la petición en Burp). |
| Logs de la aplicación | `.log` | `docker compose logs app > <fichero>.log` desde la carpeta del ejemplo, al terminar la ejecución. |

## Nombres de los ficheros

`<fecha>_<ejecución>_<versión>_<paso>_<descripción>.<ext>`, por ejemplo:

```
2026-12-03_e1_vulnerable_paso05_ana-rol-admin-lista-usuarios.png
2026-12-03_e1_vulnerable_paso08_ana-como-bruno-cancela-pedido-4.png
2026-12-03_e1_corregido_paso09_ana-token-caducado.png
2026-12-03_e1_corregido_logs.log
```

- `<ejecución>`: `e1` (implementación), `e2` (verificación de reproducibilidad) o `e3` (comprobación en un equipo limpio; sus ficheros se nombran como se indica en el último apartado).
- `<versión>`: `vulnerable` o `corregido`.

## Registro de resultados

Una fila por paso y versión. «Resultado obtenido» recoge lo observado (código HTTP y lo relevante del cuerpo); «Evidencia» enlaza el fichero.

| Fecha | Ejecución | Versión | Paso | Resultado esperado | Resultado obtenido | ¿Coincide? | Evidencia |
|---|---|---|---|---|---|---|---|
| 04/12/2026 | e1 | vulnerable | 3 | 200 con el perfil de ana | 200 con el perfil de ana | Sí | [captura](2026-12-04_e1_vulnerable_paso03_ana-consulta-su-perfil.png) |
| 04/12/2026 | e1 | vulnerable | 4 | 403 | 403 «No tienes permiso para esta operación»; único aviso `WARN` del log | Sí | [captura](2026-12-04_e1_vulnerable_paso04_ana-intenta-listar-usuarios.png) · [log](2026-12-04_e1_vulnerable_logs.log) |
| 04/12/2026 | e1 | vulnerable | 5 | 200 con la lista de todos los usuarios | 200 con la lista de los tres usuarios | Sí | [captura](2026-12-04_e1_vulnerable_paso05_ana-rol-admin-lista-usuarios.png) |
| 04/12/2026 | e1 | vulnerable | 6 | 200 con el perfil de bruno | 200 con el perfil de bruno (nombre y email) | Sí | [captura](2026-12-04_e1_vulnerable_paso06_ana-se-hace-pasar-por-bruno-ver-perfil.png) |
| 04/12/2026 | e1 | vulnerable | 7 | 200 con el pedido 4 de bruno | 200 con el pedido 4 de bruno (PENDIENTE) | Sí | [captura](2026-12-04_e1_vulnerable_paso07_ana-se-hace-pasar-por-bruno-pedido-4.png) |
| 04/12/2026 | e1 | vulnerable | 8 | 200, pedido 4 de bruno cancelado | 200, el pedido 4 pasa a CANCELADO | Sí | [captura](2026-12-04_e1_vulnerable_paso08_ana-se-hace-pasar-por-bruno-cancela-pedido-4.png) |
| 04/12/2026 | e1 | vulnerable | 9 | 200 con los pedidos de ana | 200 con los pedidos de ana | Sí | [captura](2026-12-04_e1_vulnerable_paso09_ana-usa-token-caducado.png) |
| 04/12/2026 | e1 | vulnerable | 10 | 200 con la lista de todos los usuarios | 200 con la lista de los tres usuarios | Sí | [captura](2026-12-04_e1_vulnerable_paso10_ana-usa-token-sin-firma.png) |
| 04/12/2026 | e1 | vulnerable | 11 | 200, `"estado": "CANCELADO"` | 200, `"estado": "CANCELADO"` | Sí | [captura](2026-12-04_e1_vulnerable_paso11_bruno-consulta-pedido-4.png) |
| 04/12/2026 | e1 | corregido | 3 | 200 con el perfil de ana | 200 con el perfil de ana | Sí | [captura](2026-12-04_e1_corregido_paso03_ana-consulta-su-perfil.png) |
| 04/12/2026 | e1 | corregido | 4 | 403 | 403 «No tienes permiso para esta operación» | Sí | [captura](2026-12-04_e1_corregido_paso04_ana-intenta-listar-usuarios.png) · [log](2026-12-04_e1_corregido_logs.log) |
| 04/12/2026 | e1 | corregido | 5 | 401 y aviso `WARN` de firma no válida | 401 «Se necesita un token de acceso válido»; log: `Invalid signature` | Sí | [captura](2026-12-04_e1_corregido_paso05_ana-rol-admin-lista-usuarios.png) · [log](2026-12-04_e1_corregido_logs.log) |
| 04/12/2026 | e1 | corregido | 6 | 401 y aviso `WARN` de firma no válida | 401; log: `Invalid signature` | Sí | [captura](2026-12-04_e1_corregido_paso06_ana-se-hace-pasar-por-bruno-ver-perfil.png) · [log](2026-12-04_e1_corregido_logs.log) |
| 04/12/2026 | e1 | corregido | 7 | 401 y aviso `WARN` de firma no válida | 401; log: `Invalid signature` | Sí | [captura](2026-12-04_e1_corregido_paso07_ana-se-hace-pasar-por-bruno-pedido-4.png) · [log](2026-12-04_e1_corregido_logs.log) |
| 04/12/2026 | e1 | corregido | 8 | 401 y aviso `WARN` de firma no válida | 401; log: `Invalid signature` | Sí | [captura](2026-12-04_e1_corregido_paso08_ana-se-hace-pasar-por-bruno-cancela-pedido-4.png) · [log](2026-12-04_e1_corregido_logs.log) |
| 04/12/2026 | e1 | corregido | 9 | 401 y aviso `WARN` de token caducado | 401; log: `Jwt expired at 2025-11-30T23:30:00Z` | Sí | [captura](2026-12-04_e1_corregido_paso09_ana-usa-token-caducado.png) · [log](2026-12-04_e1_corregido_logs.log) |
| 04/12/2026 | e1 | corregido | 10 | 401 y aviso `WARN` de algoritmo no admitido | 401; log: `Unsupported algorithm of none` | Sí | [captura](2026-12-04_e1_corregido_paso10_ana-usa-token-sin-firma.png) · [log](2026-12-04_e1_corregido_logs.log) |
| 04/12/2026 | e1 | corregido | 11 | 200, `"estado": "PENDIENTE"` | 200, `"estado": "PENDIENTE"` | Sí | [captura](2026-12-04_e1_corregido_paso11_bruno-consulta-pedido-4.png) |
| 04/12/2026 | e2 | vulnerable | 3 | 200 con el perfil de ana | 200 con el perfil de ana | Sí | [captura](2026-12-04_e2_vulnerable_paso03_ana-consulta-su-perfil.png) |
| 04/12/2026 | e2 | vulnerable | 4 | 403 | 403 «No tienes permiso para esta operación»; único aviso `WARN` del log | Sí | [captura](2026-12-04_e2_vulnerable_paso04_ana-intenta-listar-usuarios.png) · [log](2026-12-04_e2_vulnerable_logs.log) |
| 04/12/2026 | e2 | vulnerable | 5 | 200 con la lista de todos los usuarios | 200 con la lista de los tres usuarios | Sí | [captura](2026-12-04_e2_vulnerable_paso05_ana-rol-admin-lista-usuarios.png) |
| 04/12/2026 | e2 | vulnerable | 6 | 200 con el perfil de bruno | 200 con el perfil de bruno (nombre y email) | Sí | [captura](2026-12-04_e2_vulnerable_paso06_ana-se-hace-pasar-por-bruno-ver-perfil.png) |
| 04/12/2026 | e2 | vulnerable | 7 | 200 con el pedido 4 de bruno | 200 con el pedido 4 de bruno (PENDIENTE) | Sí | [captura](2026-12-04_e2_vulnerable_paso07_ana-se-hace-pasar-por-bruno-pedido-4.png) |
| 04/12/2026 | e2 | vulnerable | 8 | 200, pedido 4 de bruno cancelado | 200, el pedido 4 pasa a CANCELADO | Sí | [captura](2026-12-04_e2_vulnerable_paso08_ana-se-hace-pasar-por-bruno-cancela-pedido-4.png) |
| 04/12/2026 | e2 | vulnerable | 9 | 200 con los pedidos de ana | 200 con los pedidos de ana | Sí | [captura](2026-12-04_e2_vulnerable_paso09_ana-usa-token-caducado.png) |
| 04/12/2026 | e2 | vulnerable | 10 | 200 con la lista de todos los usuarios | 200 con la lista de los tres usuarios | Sí | [captura](2026-12-04_e2_vulnerable_paso10_ana-usa-token-sin-firma.png) |
| 04/12/2026 | e2 | vulnerable | 11 | 200, `"estado": "CANCELADO"` | 200, `"estado": "CANCELADO"` | Sí | [captura](2026-12-04_e2_vulnerable_paso11_bruno-consulta-pedido-4.png) |
| 04/12/2026 | e2 | corregido | 3 | 200 con el perfil de ana | 200 con el perfil de ana | Sí | [captura](2026-12-04_e2_corregido_paso03_ana-consulta-su-perfil.png) |
| 04/12/2026 | e2 | corregido | 4 | 403 | 403 «No tienes permiso para esta operación» | Sí | [captura](2026-12-04_e2_corregido_paso04_ana-intenta-listar-usuarios.png) · [log](2026-12-04_e2_corregido_logs.log) |
| 04/12/2026 | e2 | corregido | 5 | 401 y aviso `WARN` de firma no válida | 401 «Se necesita un token de acceso válido»; log: `Invalid signature` | Sí | [captura](2026-12-04_e2_corregido_paso05_ana-rol-admin-lista-usuarios.png) · [log](2026-12-04_e2_corregido_logs.log) |
| 04/12/2026 | e2 | corregido | 6 | 401 y aviso `WARN` de firma no válida | 401; log: `Invalid signature` | Sí | [captura](2026-12-04_e2_corregido_paso06_ana-se-hace-pasar-por-bruno-ver-perfil.png) · [log](2026-12-04_e2_corregido_logs.log) |
| 04/12/2026 | e2 | corregido | 7 | 401 y aviso `WARN` de firma no válida | 401; log: `Invalid signature` | Sí | [captura](2026-12-04_e2_corregido_paso07_ana-se-hace-pasar-por-bruno-pedido-4.png) · [log](2026-12-04_e2_corregido_logs.log) |
| 04/12/2026 | e2 | corregido | 8 | 401 y aviso `WARN` de firma no válida | 401; log: `Invalid signature` | Sí | [captura](2026-12-04_e2_corregido_paso08_ana-se-hace-pasar-por-bruno-cancela-pedido-4.png) · [log](2026-12-04_e2_corregido_logs.log) |
| 04/12/2026 | e2 | corregido | 9 | 401 y aviso `WARN` de token caducado | 401 «Se necesita un token de acceso válido»; log: `Jwt expired at 2025-11-30T23:30:00Z` | Sí | [captura](2026-12-04_e2_corregido_paso09_ana-usa-token-caducado.png) · [log](2026-12-04_e2_corregido_logs.log) |
| 04/12/2026 | e2 | corregido | 10 | 401 y aviso `WARN` de algoritmo no admitido | 401; log: `Unsupported algorithm of none` | Sí | [captura](2026-12-04_e2_corregido_paso10_ana-usa-token-sin-firma.png) · [log](2026-12-04_e2_corregido_logs.log) |
| 04/12/2026 | e2 | corregido | 11 | 200, `"estado": "PENDIENTE"` | 200, `"estado": "PENDIENTE"` | Sí | [captura](2026-12-04_e2_corregido_paso11_bruno-consulta-pedido-4.png) |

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
| 17/12/2026 | vulnerable | Del caso | Códigos de la columna «vulnerable»: los tokens manipulados, caducado y sin firma se aceptan (200) | 11 de 11 tests superados: 200 en los pasos 5 a 10; un aviso `WARN` (403 del paso 4). La variable `tokenCaducado` se rellenó a mano: Postman la importó vacía | Sí | [captura](2026-12-17_e3_vulnerable_runner.png) · [JSON](2026-12-17_e3_vulnerable_runner.json) · [log](2026-12-17_e3_vulnerable_logs.log) |
| 17/12/2026 | corregido | Del caso | Códigos de la columna «corregido»: 401 con todos los tokens no válidos, con aviso `WARN` | 11 de 11 tests superados: 401 en los pasos 5 a 10; 7 avisos `WARN`, con los motivos `Invalid signature`, `Jwt expired at 2025-11-30T23:30:00Z` y `Unsupported algorithm of none`. Repetida el 17/12: la del 16/12 no envió el token caducado (variable vacía) y se descartó | Sí | [captura](2026-12-17_e3_corregido_runner.png) · [JSON](2026-12-17_e3_corregido_runner.json) · [log](2026-12-17_e3_corregido_logs.log) |
| 17/12/2026 | corregido | De la base | Todos los códigos esperados: la corrección mantiene la funcionalidad de la base | 42 de 42 tests superados; 10 avisos `WARN`, los de los accesos rechazados de la colección | Sí | [captura](2026-12-17_e3_corregido_base_runner.png) · [JSON](2026-12-17_e3_corregido_base_runner.json) · [log](2026-12-17_e3_corregido_base_logs.log) |
