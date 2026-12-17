# Evidencias del caso API5 (BFLA)

En esta carpeta se guardan las evidencias de cada ejecución de la ficha de prueba (apartados 3 y 6 del [README del caso](../README.md)). Cada ficha se ejecuta al menos dos veces: una durante la implementación del caso y otra durante la verificación de reproducibilidad, partiendo siempre del ejemplo reiniciado (`docker compose down` y `docker compose up --build`). Hay además una tercera ejecución (e3), más ligera, en un equipo limpio con Windows 11: la colección de Postman del caso, ejecutada con el *Collection Runner* y sin capturas paso a paso (ver [Verificación en un equipo limpio](../../verificacion-entorno-limpio/README.md)).

## Qué se guarda

| Tipo | Formato | Cómo se obtiene |
|---|---|---|
| Capturas de pantalla | `.png` | Postman o Burp Suite, una por paso relevante (como mínimo, los pasos 4, 5, 6, 7, 9 y 10). Pulsa **Send** antes de cada captura, para que la respuesta sea de esta ejecución. |
| Logs de la aplicación | `.log` | `docker compose logs app > <fichero>.log` desde la carpeta del ejemplo, al terminar la ejecución y antes de `docker compose down`. |

## Nombres de los ficheros

`<fecha>_<ejecución>_<versión>_<paso>_<descripción>.<ext>`, por ejemplo:

```
2026-12-07_e1_vulnerable_paso05_ana-lista-usuarios.png
2026-12-07_e1_vulnerable_paso07_ana-pone-producto-1-a-0-01.png
2026-12-07_e1_corregido_paso09_ana-ruta-no-prevista.png
2026-12-07_e1_corregido_logs.log
```

- `<ejecución>`: `e1` (implementación), `e2` (verificación de reproducibilidad) o `e3` (comprobación en un equipo limpio; sus ficheros se nombran como se indica en el último apartado).
- `<versión>`: `vulnerable` o `corregido`.

## Registro de resultados

Una fila por paso y versión. «Resultado obtenido» recoge lo observado (código HTTP y lo relevante del cuerpo); «Evidencia» enlaza el fichero. Para la ejecución e2 se repiten las mismas filas.

| Fecha | Ejecución | Versión | Paso | Resultado esperado | Resultado obtenido | ¿Coincide? | Evidencia |
|---|---|---|---|---|---|---|---|
| 15/12/2026 | e1 | vulnerable | 3 | 200 con los productos (uso legítimo) | 200 con el catálogo; producto 1 a 79.90 | Sí | [captura](2026-12-15_e1_vulnerable_paso03_ana-lista-productos.png) |
| 15/12/2026 | e1 | vulnerable | 4 | 200 con todos los usuarios (uso legítimo) | 200 con los tres usuarios (`totalElementos: 3`) | Sí | [captura](2026-12-15_e1_vulnerable_paso04_admin-lista-usuarios.png) |
| 15/12/2026 | e1 | vulnerable | 5 | 200 con todos los usuarios | 200 con los tres usuarios (nombre, email y rol); sin aviso en el log | Sí | [captura](2026-12-15_e1_vulnerable_paso05_ana-lista-usuarios.png) · [log](2026-12-15_e1_vulnerable_logs.log) |
| 15/12/2026 | e1 | vulnerable | 6 | 201 con el producto creado | 201 con el producto 9 («Producto de ana», 1.00) | Sí | [captura](2026-12-15_e1_vulnerable_paso06_ana-crea-producto.png) |
| 15/12/2026 | e1 | vulnerable | 7 | 200 con `"precio": 0.01` | 200 con `"precio": 0.01` | Sí | [captura](2026-12-15_e1_vulnerable_paso07_ana-pone-producto-1-a-0-01.png) |
| 15/12/2026 | e1 | vulnerable | 8 | 204 | 204 sin cuerpo (producto 9 eliminado) | Sí | [captura](2026-12-15_e1_vulnerable_paso08_ana-elimina-producto-creado.png) |
| 15/12/2026 | e1 | vulnerable | 9 | 404 | 404 «Recurso no encontrado»: la petición llega hasta la aplicación | Sí | [captura](2026-12-15_e1_vulnerable_paso09_ana-ruta-no-prevista.png) |
| 15/12/2026 | e1 | vulnerable | 10 | 200 con `"precio": 0.01` | 200 con `"precio": 0.01`: el cambio se ha guardado. En el log no hay ningún aviso `WARN` de toda la ejecución | Sí | [captura](2026-12-15_e1_vulnerable_paso10_ana-consulta-producto-1.png) · [log](2026-12-15_e1_vulnerable_logs.log) |
| 15/12/2026 | e1 | corregido | 3 | 200 con los productos (uso legítimo) | 200 con el catálogo; producto 1 a 79.90 | Sí | [captura](2026-12-15_e1_corregido_paso03_ana-lista-productos.png) |
| 15/12/2026 | e1 | corregido | 4 | 200 con todos los usuarios (uso legítimo) | 200 con los tres usuarios (`totalElementos: 3`) | Sí | [captura](2026-12-15_e1_corregido_paso04_admin-lista-usuarios.png) |
| 15/12/2026 | e1 | corregido | 5 | 403 y aviso `WARN` en el log | 403 «No tienes permiso para esta operación»; aviso `WARN` `GET /api/admin/usuarios` | Sí | [captura](2026-12-15_e1_corregido_paso05_ana-lista-usuarios.png) · [log](2026-12-15_e1_corregido_logs.log) |
| 15/12/2026 | e1 | corregido | 6 | 403 y aviso `WARN` en el log | 403 «No tienes permiso para esta operación»; aviso `WARN` `POST /api/productos` | Sí | [captura](2026-12-15_e1_corregido_paso06_ana-crea-producto.png) · [log](2026-12-15_e1_corregido_logs.log) |
| 15/12/2026 | e1 | corregido | 7 | 403 y aviso `WARN` en el log | 403 «No tienes permiso para esta operación»; aviso `WARN` `PUT /api/productos/1` | Sí | [captura](2026-12-15_e1_corregido_paso07_ana-pone-producto-1-a-0-01.png) · [log](2026-12-15_e1_corregido_logs.log) |
| 15/12/2026 | e1 | corregido | 8 | 403 y aviso `WARN` en el log | 403 «No tienes permiso para esta operación» (sobre el producto 9, porque el paso 6 no creó ninguno); aviso `WARN` `DELETE /api/productos/9` | Sí | [captura](2026-12-15_e1_corregido_paso08_ana-elimina-producto-creado.png) · [log](2026-12-15_e1_corregido_logs.log) |
| 15/12/2026 | e1 | corregido | 9 | 403 y aviso `WARN` en el log | 403 «No tienes permiso para esta operación»; aviso `WARN` `GET /api/admin/estadisticas` | Sí | [captura](2026-12-15_e1_corregido_paso09_ana-ruta-no-prevista.png) · [log](2026-12-15_e1_corregido_logs.log) |
| 15/12/2026 | e1 | corregido | 10 | 200 con `"precio": 79.90` | 200 con `"precio": 79.90`: el producto no ha cambiado | Sí | [captura](2026-12-15_e1_corregido_paso10_ana-consulta-producto-1.png) |
| 15/12/2026 | e2 | vulnerable | 3 | 200 con los productos (uso legítimo) | 200 con el catálogo; producto 1 a 79.90 | Sí | [captura](2026-12-15_e2_vulnerable_paso03_ana-lista-productos.png) |
| 15/12/2026 | e2 | vulnerable | 4 | 200 con todos los usuarios (uso legítimo) | 200 con los tres usuarios (`totalElementos: 3`) | Sí | [captura](2026-12-15_e2_vulnerable_paso04_admin-lista-usuarios.png) |
| 15/12/2026 | e2 | vulnerable | 5 | 200 con todos los usuarios | 200 con los tres usuarios (nombre, email y rol); sin aviso en el log | Sí | [captura](2026-12-15_e2_vulnerable_paso05_ana-lista-usuarios.png) · [log](2026-12-15_e2_vulnerable_logs.log) |
| 15/12/2026 | e2 | vulnerable | 6 | 201 con el producto creado | 201 con el producto 9 («Producto de ana», 1.00) | Sí | [captura](2026-12-15_e2_vulnerable_paso06_ana-crea-producto.png) |
| 15/12/2026 | e2 | vulnerable | 7 | 200 con `"precio": 0.01` | 200 con `"precio": 0.01` | Sí | [captura](2026-12-15_e2_vulnerable_paso07_ana-pone-producto-1-a-0-01.png) |
| 15/12/2026 | e2 | vulnerable | 8 | 204 | 204 sin cuerpo (producto 9 eliminado) | Sí | [captura](2026-12-15_e2_vulnerable_paso08_ana-elimina-producto-creado.png) |
| 15/12/2026 | e2 | vulnerable | 9 | 404 | 404 «Recurso no encontrado»: la petición llega hasta la aplicación | Sí | [captura](2026-12-15_e2_vulnerable_paso09_ana-ruta-no-prevista.png) |
| 15/12/2026 | e2 | vulnerable | 10 | 200 con `"precio": 0.01` | 200 con `"precio": 0.01`: el cambio se ha guardado. En el log no hay ningún aviso `WARN` de toda la ejecución | Sí | [captura](2026-12-15_e2_vulnerable_paso10_ana-consulta-producto-1.png) · [log](2026-12-15_e2_vulnerable_logs.log) |
| 15/12/2026 | e2 | corregido | 3 | 200 con los productos (uso legítimo) | 200 con el catálogo; producto 1 a 79.90 | Sí | [captura](2026-12-15_e2_corregido_paso03_ana-lista-productos.png) |
| 15/12/2026 | e2 | corregido | 4 | 200 con todos los usuarios (uso legítimo) | 200 con los tres usuarios (`totalElementos: 3`) | Sí | [captura](2026-12-15_e2_corregido_paso04_admin-lista-usuarios.png) |
| 15/12/2026 | e2 | corregido | 5 | 403 y aviso `WARN` en el log | 403 «No tienes permiso para esta operación»; aviso `WARN` `GET /api/admin/usuarios` | Sí | [captura](2026-12-15_e2_corregido_paso05_ana-lista-usuarios.png) · [log](2026-12-15_e2_corregido_logs.log) |
| 15/12/2026 | e2 | corregido | 6 | 403 y aviso `WARN` en el log | 403 «No tienes permiso para esta operación»; aviso `WARN` `POST /api/productos` | Sí | [captura](2026-12-15_e2_corregido_paso06_ana-crea-producto.png) · [log](2026-12-15_e2_corregido_logs.log) |
| 15/12/2026 | e2 | corregido | 7 | 403 y aviso `WARN` en el log | 403 «No tienes permiso para esta operación»; aviso `WARN` `PUT /api/productos/1` | Sí | [captura](2026-12-15_e2_corregido_paso07_ana-pone-producto-1-a-0-01.png) · [log](2026-12-15_e2_corregido_logs.log) |
| 15/12/2026 | e2 | corregido | 8 | 403 y aviso `WARN` en el log | 403 «No tienes permiso para esta operación» (sobre el producto 9, porque el paso 6 no creó ninguno); aviso `WARN` `DELETE /api/productos/9` | Sí | [captura](2026-12-15_e2_corregido_paso08_ana-elimina-producto-creado.png) · [log](2026-12-15_e2_corregido_logs.log) |
| 15/12/2026 | e2 | corregido | 9 | 403 y aviso `WARN` en el log | 403 «No tienes permiso para esta operación»; aviso `WARN` `GET /api/admin/estadisticas` | Sí | [captura](2026-12-15_e2_corregido_paso09_ana-ruta-no-prevista.png) · [log](2026-12-15_e2_corregido_logs.log) |
| 15/12/2026 | e2 | corregido | 10 | 200 con `"precio": 79.90` | 200 con `"precio": 79.90`: el producto no ha cambiado | Sí | [captura](2026-12-15_e2_corregido_paso10_ana-consulta-producto-1.png) |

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
| 16/12/2026 | vulnerable | Del caso | Códigos de la columna «vulnerable»: `ana` usa las funciones de administración (200, 201, 204) | 10 de 10 tests superados: 200, 201, 200, 204 y 404 en los pasos 5 a 9; sin avisos `WARN` | Sí | [captura](2026-12-16_e3_vulnerable_runner.png) · [JSON](2026-12-16_e3_vulnerable_runner.json) · [log](2026-12-16_e3_vulnerable_logs.log) |
| 16/12/2026 | corregido | Del caso | Códigos de la columna «corregido»: 403 en los pasos 5 a 9, con aviso `WARN` | 10 de 10 tests superados: 403 en los pasos 5 a 9; 5 avisos `WARN` | Sí | [captura](2026-12-16_e3_corregido_runner.png) · [JSON](2026-12-16_e3_corregido_runner.json) · [log](2026-12-16_e3_corregido_logs.log) |
| 17/12/2026 | corregido | De la base | Todos los códigos esperados: la corrección mantiene la funcionalidad de la base | 42 de 42 tests superados; 10 avisos `WARN`, los de los accesos rechazados de la colección | Sí | [captura](2026-12-17_e3_corregido_base_runner.png) · [JSON](2026-12-17_e3_corregido_base_runner.json) · [log](2026-12-17_e3_corregido_base_logs.log) |
