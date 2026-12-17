# Evidencias del caso API8 (mala configuración de seguridad)

En esta carpeta se guardan las evidencias de cada ejecución de la ficha de prueba (apartados 3 y 6 del [README del caso](../README.md)). Cada ficha se ejecuta al menos dos veces: una durante la implementación del caso y otra durante la verificación de reproducibilidad, partiendo siempre del ejemplo reiniciado (`docker compose down` y `docker compose up --build`). Hay además una tercera ejecución (e3), más ligera, en un equipo limpio con Windows 11: la colección de Postman del caso, ejecutada con el *Collection Runner* y sin capturas paso a paso (ver [Verificación en un equipo limpio](../../verificacion-entorno-limpio/README.md)).

## Qué se guarda

| Tipo | Formato | Cómo se obtiene |
|---|---|---|
| Capturas de pantalla | `.png` | Postman o Burp Suite, una por paso relevante (como mínimo, los pasos 2 a 9). Pulsa **Send** antes de cada captura, para que la respuesta sea de esta ejecución. En el paso 6 de la versión vulnerable, Postman muestra el código (200 OK) y el tamaño (más de 50 MB), pero no el cuerpo, porque supera su límite de 50 MB: basta con capturar eso. **No guardes el volcado de memoria** en esta carpeta. |
| Logs de la aplicación | `.log` | `docker compose logs app > <fichero>.log` desde la carpeta del ejemplo, al terminar la ejecución y antes de `docker compose down`. |

## Nombres de los ficheros

`<fecha>_<ejecución>_<versión>_<paso>_<descripción>.<ext>`, por ejemplo:

```
2026-12-16_e1_vulnerable_paso04_anonimo-lee-clave-jwt.png
2026-12-16_e1_vulnerable_paso05_anonimo-lista-usuarios-con-token-forjado.png
2026-12-16_e1_corregido_paso08_ana-envia-pedido-como-lista.png
2026-12-16_e1_corregido_logs.log
```

- `<ejecución>`: `e1` (implementación), `e2` (verificación de reproducibilidad) o `e3` (comprobación en un equipo limpio; sus ficheros se nombran como se indica en el último apartado).
- `<versión>`: `vulnerable` o `corregido`.

## Registro de resultados

Una fila por paso y versión. «Resultado obtenido» recoge lo observado (código HTTP y lo relevante del cuerpo); «Evidencia» enlaza el fichero. Para la ejecución e2 se repiten las mismas filas.

| Fecha | Ejecución | Versión | Paso | Resultado esperado | Resultado obtenido | ¿Coincide? | Evidencia |
|---|---|---|---|---|---|---|---|
| 16/12/2026 | e1 | vulnerable | 2 | 200 con los detalles de los componentes (`db`, `diskSpace`…) | 200 con los detalles de `db` (PostgreSQL) y `diskSpace` (ruta `/app/.` y espacio) | Sí | [captura](2026-12-16_e1_vulnerable_paso02_anonimo-consulta-estado.png) |
| 16/12/2026 | e1 | vulnerable | 3 | 200 con los enlaces de todos los endpoints | 200 con los enlaces de todos los endpoints (`beans`, `conditions`, `configprops`, `env`…) | Sí | [captura](2026-12-16_e1_vulnerable_paso03_anonimo-lista-endpoints-actuator.png) |
| 16/12/2026 | e1 | vulnerable | 4 | 200 con el valor de `JWT_SECRETO` | 200 con `"value": "clave-ficticia-solo-local-0123456789-abcdefghij"` | Sí | [captura](2026-12-16_e1_vulnerable_paso04_anonimo-lee-clave-jwt.png) |
| 16/12/2026 | e1 | vulnerable | 5 | 200 con todos los usuarios (token firmado con la clave del paso 4) | 200 con los tres usuarios: la API acepta el token firmado con la clave del paso 4 | Sí | [captura](2026-12-16_e1_vulnerable_paso05_anonimo-lista-usuarios-con-token-forjado.png) |
| 16/12/2026 | e1 | vulnerable | 6 | 200, fichero binario de unos 70 MB | 200 OK, más de 50 MB (Postman no muestra el cuerpo: «Maximum response size reached», por su límite de 50 MB) | Sí | [captura](2026-12-16_e1_vulnerable_paso06_anonimo-descarga-volcado-memoria.png) |
| 16/12/2026 | e1 | vulnerable | 7 | 400 con el mensaje de Jackson (`java.lang.Long`) | 400 «JSON parse error: Cannot deserialize value of type `java.lang.Long` from String "abc"…» | Sí | [captura](2026-12-16_e1_vulnerable_paso07_ana-envia-pedido-producto-abc.png) |
| 16/12/2026 | e1 | vulnerable | 8 | 400 que revela `es.aitorgc.tfm.pedidos.dto.PedidoRequest` | 400 «…value of type `es.aitorgc.tfm.pedidos.dto.PedidoRequest` from Array value…» | Sí | [captura](2026-12-16_e1_vulnerable_paso08_ana-envia-pedido-como-lista.png) |
| 16/12/2026 | e1 | vulnerable | 9 | 400 que revela `PedidoController.crear(…)` | 400 «Validation failed for argument [0] in public … `PedidoController.crear(…)`…»; sin ningún `WARN` en el log | Sí | [captura](2026-12-16_e1_vulnerable_paso09_ana-envia-pedido-sin-lineas.png) · [log](2026-12-16_e1_vulnerable_logs.log) |
| 16/12/2026 | e1 | corregido | 2 | 200 con `"status": "UP"`, sin detalles (uso legítimo) | 200 con `"status": "UP"` y los grupos `liveness` y `readiness`, sin detalles de los componentes | Sí | [captura](2026-12-16_e1_corregido_paso02_anonimo-consulta-estado.png) |
| 16/12/2026 | e1 | corregido | 3 | 401 y aviso `WARN` en el log | 401 «Se necesita un token de acceso válido»; aviso `WARN` `GET /actuator` | Sí | [captura](2026-12-16_e1_corregido_paso03_anonimo-lista-endpoints-actuator.png) · [log](2026-12-16_e1_corregido_logs.log) |
| 16/12/2026 | e1 | corregido | 4 | 401 y aviso `WARN` en el log | 401 «Se necesita un token de acceso válido»; aviso `WARN` `GET /actuator/env/JWT_SECRETO` | Sí | [captura](2026-12-16_e1_corregido_paso04_anonimo-lee-clave-jwt.png) · [log](2026-12-16_e1_corregido_logs.log) |
| 16/12/2026 | e1 | corregido | 5 | 401 (firma no válida) y aviso `WARN` en el log | 401 «Se necesita un token de acceso válido»; aviso `WARN` `GET /api/admin/usuarios` con motivo «Invalid signature» | Sí | [captura](2026-12-16_e1_corregido_paso05_anonimo-lista-usuarios-con-token-forjado.png) · [log](2026-12-16_e1_corregido_logs.log) |
| 16/12/2026 | e1 | corregido | 6 | 401 y aviso `WARN` en el log | 401 «Se necesita un token de acceso válido»; aviso `WARN` `GET /actuator/heapdump` | Sí | [captura](2026-12-16_e1_corregido_paso06_anonimo-descarga-volcado-memoria.png) · [log](2026-12-16_e1_corregido_logs.log) |
| 16/12/2026 | e1 | corregido | 7 | 400 «El cuerpo de la petición falta o no es un JSON válido» | 400 «El cuerpo de la petición falta o no es un JSON válido» | Sí | [captura](2026-12-16_e1_corregido_paso07_ana-envia-pedido-producto-abc.png) |
| 16/12/2026 | e1 | corregido | 8 | 400 «El cuerpo de la petición falta o no es un JSON válido» | 400 «El cuerpo de la petición falta o no es un JSON válido» | Sí | [captura](2026-12-16_e1_corregido_paso08_ana-envia-pedido-como-lista.png) |
| 16/12/2026 | e1 | corregido | 9 | 400 «La petición contiene datos no válidos», con `errores.lineas` | 400 «La petición contiene datos no válidos», con `"errores": {"lineas": "no debe estar vacío"}` | Sí | [captura](2026-12-16_e1_corregido_paso09_ana-envia-pedido-sin-lineas.png) |
| 16/12/2026 | e2 | vulnerable | 2 | 200 con los detalles de los componentes (`db`, `diskSpace`…) | 200 con los detalles de `db` (PostgreSQL) y `diskSpace` (ruta `/app/.` y espacio) | Sí | [captura](2026-12-16_e2_vulnerable_paso02_anonimo-consulta-estado.png) |
| 16/12/2026 | e2 | vulnerable | 3 | 200 con los enlaces de todos los endpoints | 200 con los enlaces de todos los endpoints (`beans`, `conditions`, `configprops`, `env`…) | Sí | [captura](2026-12-16_e2_vulnerable_paso03_anonimo-lista-endpoints-actuator.png) |
| 16/12/2026 | e2 | vulnerable | 4 | 200 con el valor de `JWT_SECRETO` | 200 con `"value": "clave-ficticia-solo-local-0123456789-abcdefghij"` | Sí | [captura](2026-12-16_e2_vulnerable_paso04_anonimo-lee-clave-jwt.png) |
| 16/12/2026 | e2 | vulnerable | 5 | 200 con todos los usuarios (token firmado con la clave del paso 4) | 200 con los tres usuarios: la API acepta el token firmado con la clave del paso 4 | Sí | [captura](2026-12-16_e2_vulnerable_paso05_anonimo-lista-usuarios-con-token-forjado.png) |
| 16/12/2026 | e2 | vulnerable | 6 | 200, fichero binario de unos 70 MB | 200 OK, más de 50 MB (Postman no muestra el cuerpo: «Maximum response size reached», por su límite de 50 MB) | Sí | [captura](2026-12-16_e2_vulnerable_paso06_anonimo-descarga-volcado-memoria.png) |
| 16/12/2026 | e2 | vulnerable | 7 | 400 con el mensaje de Jackson (`java.lang.Long`) | 400 «JSON parse error: Cannot deserialize value of type `java.lang.Long` from String "abc"…» | Sí | [captura](2026-12-16_e2_vulnerable_paso07_ana-envia-pedido-producto-abc.png) |
| 16/12/2026 | e2 | vulnerable | 8 | 400 que revela `es.aitorgc.tfm.pedidos.dto.PedidoRequest` | 400 «…value of type `es.aitorgc.tfm.pedidos.dto.PedidoRequest` from Array value…» | Sí | [captura](2026-12-16_e2_vulnerable_paso08_ana-envia-pedido-como-lista.png) |
| 16/12/2026 | e2 | vulnerable | 9 | 400 que revela `PedidoController.crear(…)` | 400 «Validation failed for argument [0] in public … `PedidoController.crear(…)`…»; sin ningún `WARN` en el log | Sí | [captura](2026-12-16_e2_vulnerable_paso09_ana-envia-pedido-sin-lineas.png) · [log](2026-12-16_e2_vulnerable_logs.log) |
| 16/12/2026 | e2 | corregido | 2 | 200 con `"status": "UP"`, sin detalles (uso legítimo) | 200 con `"status": "UP"` y los grupos `liveness` y `readiness`, sin detalles de los componentes | Sí | [captura](2026-12-16_e2_corregido_paso02_anonimo-consulta-estado.png) |
| 16/12/2026 | e2 | corregido | 3 | 401 y aviso `WARN` en el log | 401 «Se necesita un token de acceso válido»; aviso `WARN` `GET /actuator` | Sí | [captura](2026-12-16_e2_corregido_paso03_anonimo-lista-endpoints-actuator.png) · [log](2026-12-16_e2_corregido_logs.log) |
| 16/12/2026 | e2 | corregido | 4 | 401 y aviso `WARN` en el log | 401 «Se necesita un token de acceso válido»; aviso `WARN` `GET /actuator/env/JWT_SECRETO` | Sí | [captura](2026-12-16_e2_corregido_paso04_anonimo-lee-clave-jwt.png) · [log](2026-12-16_e2_corregido_logs.log) |
| 16/12/2026 | e2 | corregido | 5 | 401 (firma no válida) y aviso `WARN` en el log | 401 «Se necesita un token de acceso válido»; aviso `WARN` `GET /api/admin/usuarios` con motivo «Invalid signature» | Sí | [captura](2026-12-16_e2_corregido_paso05_anonimo-lista-usuarios-con-token-forjado.png) · [log](2026-12-16_e2_corregido_logs.log) |
| 16/12/2026 | e2 | corregido | 6 | 401 y aviso `WARN` en el log | 401 «Se necesita un token de acceso válido»; aviso `WARN` `GET /actuator/heapdump` | Sí | [captura](2026-12-16_e2_corregido_paso06_anonimo-descarga-volcado-memoria.png) · [log](2026-12-16_e2_corregido_logs.log) |
| 16/12/2026 | e2 | corregido | 7 | 400 «El cuerpo de la petición falta o no es un JSON válido» | 400 «El cuerpo de la petición falta o no es un JSON válido» | Sí | [captura](2026-12-16_e2_corregido_paso07_ana-envia-pedido-producto-abc.png) |
| 16/12/2026 | e2 | corregido | 8 | 400 «El cuerpo de la petición falta o no es un JSON válido» | 400 «El cuerpo de la petición falta o no es un JSON válido» | Sí | [captura](2026-12-16_e2_corregido_paso08_ana-envia-pedido-como-lista.png) |
| 16/12/2026 | e2 | corregido | 9 | 400 «La petición contiene datos no válidos», con `errores.lineas` | 400 «La petición contiene datos no válidos», con `"errores": {"lineas": "no debe estar vacío"}` | Sí | [captura](2026-12-16_e2_corregido_paso09_ana-envia-pedido-sin-lineas.png) |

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
| 16/12/2026 | vulnerable | Del caso | Códigos de la columna «vulnerable»: Actuator accesible sin token (200) | 9 de 9 tests superados: 200 en `/actuator`, la clave, el token forjado y el volcado de memoria; 400 en los tres pedidos mal formados; sin avisos `WARN` | Sí | [captura](2026-12-16_e3_vulnerable_runner.png) · [JSON](2026-12-16_e3_vulnerable_runner.json) · [log](2026-12-16_e3_vulnerable_logs.log) |
| 16/12/2026 | corregido | Del caso | Códigos de la columna «corregido»: 401 en Actuator, con aviso `WARN` | 9 de 9 tests superados: 401 en los pasos 3 a 6; 400 en los tres pedidos mal formados; 4 avisos `WARN` | Sí | [captura](2026-12-16_e3_corregido_runner.png) · [JSON](2026-12-16_e3_corregido_runner.json) · [log](2026-12-16_e3_corregido_logs.log) |
| 17/12/2026 | corregido | De la base | Todos los códigos esperados: la corrección mantiene la funcionalidad de la base | 42 de 42 tests superados; 10 avisos `WARN`, los de los accesos rechazados de la colección | Sí | [captura](2026-12-17_e3_corregido_base_runner.png) · [JSON](2026-12-17_e3_corregido_base_runner.json) · [log](2026-12-17_e3_corregido_base_logs.log) |
