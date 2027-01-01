# Evidencias del caso API6 (flujos de negocio sensibles)

En esta carpeta se guardan las evidencias de cada ejecución de la ficha de prueba (apartados 3 y 6 del [README del caso](../README.md)). Cada ficha se ejecuta al menos dos veces: una durante la implementación del caso y otra durante la verificación de reproducibilidad, partiendo siempre del ejemplo reiniciado (`docker compose down` y `docker compose up --build`). Hay además una tercera ejecución (e3), más ligera, en un equipo limpio con Windows 11: la colección de Postman del caso, ejecutada con el *Collection Runner* y sin capturas paso a paso (ver [Verificación en un equipo limpio](../../verificacion-entorno-limpio/README.md)).

## Qué se guarda

| Tipo | Formato | Cómo se obtiene |
|---|---|---|
| Capturas de pantalla | `.png` | Postman, una por paso relevante (como mínimo, los pasos 3 a 11). Pulsa **Send** antes de cada captura, para que la respuesta sea de esta ejecución. En el paso 7, captura la respuesta del quinto envío con la pestaña *Test Results* abierta («Envío 5 de 5»). |
| Logs de la aplicación | `.log` | `docker compose logs app > <fichero>.log` desde la carpeta del ejemplo, al terminar la ejecución y antes de `docker compose down`. En este caso no se espera ningún aviso `WARN`: el log sirve para comprobar que el ejemplo se arrancó con los datos iniciales. |

## Nombres de los ficheros

`<fecha>_<ejecución>_<versión>_<paso>_<descripción>.<ext>`, por ejemplo:

```
2026-12-16_e1_vulnerable_paso07_ana-repite-el-pedido.png
2026-12-16_e1_vulnerable_paso09_bruno-pide-1-raton.png
2026-12-16_e1_corregido_paso06_ana-pide-por-tercera-vez.png
2026-12-16_e1_corregido_logs.log
```

- `<ejecución>`: `e1` (implementación), `e2` (verificación de reproducibilidad) o `e3` (comprobación en un equipo limpio; sus ficheros se nombran como se indica en el último apartado).
- `<versión>`: `vulnerable` o `corregido`.

## Registro de resultados

Una fila por paso y versión. «Resultado obtenido» recoge lo observado (código HTTP y lo relevante del cuerpo); «Evidencia» enlaza el fichero. Para la ejecución e2 se repiten las mismas filas.

| Fecha | Ejecución | Versión | Paso | Resultado esperado | Resultado obtenido | ¿Coincide? | Evidencia |
|---|---|---|---|---|---|---|---|
| 15/12/2026 | e1 | vulnerable | 3 | 200 con `"stock": 40` | 200 con `"stock": 40` | Sí | [captura](2026-12-15_e1_vulnerable_paso03_ana-consulta-producto-2.png) |
| 15/12/2026 | e1 | vulnerable | 4 | 201 `PENDIENTE` | 201 `PENDIENTE`, pedido 6 | Sí | [captura](2026-12-15_e1_vulnerable_paso04_ana-pide-5-ratones.png) |
| 15/12/2026 | e1 | vulnerable | 5 | 201 `PENDIENTE` | 201 `PENDIENTE`, pedido 7 | Sí | [captura](2026-12-15_e1_vulnerable_paso05_ana-pide-5-ratones-mas.png) |
| 15/12/2026 | e1 | vulnerable | 6 | 201 `PENDIENTE` | 201 `PENDIENTE`, pedido 8: ana supera los 3 pedidos pendientes | Sí | [captura](2026-12-15_e1_vulnerable_paso06_ana-pide-por-tercera-vez.png) |
| 15/12/2026 | e1 | vulnerable | 7 | 201 las 5 veces | 201 las 5 veces: el último es el pedido 13 (8 + 5); *Test Results*: «Envío 5 de 5: 201» | Sí | [captura](2026-12-15_e1_vulnerable_paso07_ana-repite-el-pedido.png) · [Test Results](2026-12-15_e1_vulnerable_paso07_ana-repite-el-pedido-test-results.png) |
| 15/12/2026 | e1 | vulnerable | 8 | 200 con `"stock": 0` | 200 con `"stock": 0` | Sí | [captura](2026-12-15_e1_vulnerable_paso08_ana-consulta-producto-2.png) |
| 15/12/2026 | e1 | vulnerable | 9 | 409 «No hay stock suficiente de: Ratón inalámbrico» | 409 «No hay stock suficiente de: Ratón inalámbrico» | Sí | [captura](2026-12-15_e1_vulnerable_paso09_bruno-pide-1-raton.png) |
| 15/12/2026 | e1 | vulnerable | 10 | 200 con `"estado": "CANCELADO"` | 200 con `"estado": "CANCELADO"` | Sí | [captura](2026-12-15_e1_vulnerable_paso10_ana-cancela-pedido-1.png) |
| 15/12/2026 | e1 | vulnerable | 11 | 409 «No hay stock suficiente de: Ratón inalámbrico» | 409 «No hay stock suficiente de: Ratón inalámbrico»; sin ningún `WARN` en el log | Sí | [captura](2026-12-15_e1_vulnerable_paso11_ana-pide-5-ratones-de-nuevo.png) · [log](2026-12-15_e1_vulnerable_logs.log) |
| 15/12/2026 | e1 | corregido | 3 | 200 con `"stock": 40` | 200 con `"stock": 40` | Sí | [captura](2026-12-15_e1_corregido_paso03_ana-consulta-producto-2.png) |
| 15/12/2026 | e1 | corregido | 4 | 201 `PENDIENTE` (uso legítimo) | 201 `PENDIENTE`, pedido 6 (5 ratones, 122.50) | Sí | [captura](2026-12-15_e1_corregido_paso04_ana-pide-5-ratones.png) |
| 15/12/2026 | e1 | corregido | 5 | 201 `PENDIENTE` (uso legítimo) | 201 `PENDIENTE`, pedido 7 | Sí | [captura](2026-12-15_e1_corregido_paso05_ana-pide-5-ratones-mas.png) |
| 15/12/2026 | e1 | corregido | 6 | 409 «Has alcanzado el máximo de 3 pedidos pendientes…» | 409 «Has alcanzado el máximo de 3 pedidos pendientes. Cancela alguno o espera a que se envíe» | Sí | [captura](2026-12-15_e1_corregido_paso06_ana-pide-por-tercera-vez.png) |
| 15/12/2026 | e1 | corregido | 7 | 409 las 5 veces | 409 «Has alcanzado el máximo de 3 pedidos pendientes…»; *Test Results*: «Envío 5 de 5: 409». Ningún envío creó un pedido (el siguiente id es el 8, de bruno) | Sí | [captura](2026-12-15_e1_corregido_paso07_ana-repite-el-pedido.png) · [Test Results](2026-12-15_e1_corregido_paso07_ana-repite-el-pedido-test-results.png) |
| 15/12/2026 | e1 | corregido | 8 | 200 con `"stock": 30` | 200 con `"stock": 30` | Sí | [captura](2026-12-15_e1_corregido_paso08_ana-consulta-producto-2.png) |
| 15/12/2026 | e1 | corregido | 9 | 201 `PENDIENTE` (uso legítimo) | 201 `PENDIENTE`, pedido 8 de bruno (1 ratón) | Sí | [captura](2026-12-15_e1_corregido_paso09_bruno-pide-1-raton.png) |
| 15/12/2026 | e1 | corregido | 10 | 200 con `"estado": "CANCELADO"` | 200 con `"estado": "CANCELADO"` | Sí | [captura](2026-12-15_e1_corregido_paso10_ana-cancela-pedido-1.png) |
| 15/12/2026 | e1 | corregido | 11 | 201 `PENDIENTE` (uso legítimo) | 201 `PENDIENTE`, pedido 9 | Sí | [captura](2026-12-15_e1_corregido_paso11_ana-pide-5-ratones-de-nuevo.png) · [log](2026-12-15_e1_corregido_logs.log) |
| 15/12/2026 | e2 | vulnerable | 3 | 200 con `"stock": 40` | 200 con `"stock": 40` | Sí | [captura](2026-12-15_e2_vulnerable_paso03_ana-consulta-producto-2.png) |
| 15/12/2026 | e2 | vulnerable | 4 | 201 `PENDIENTE` | 201 `PENDIENTE`, pedido 6 | Sí | [captura](2026-12-15_e2_vulnerable_paso04_ana-pide-5-ratones.png) |
| 15/12/2026 | e2 | vulnerable | 5 | 201 `PENDIENTE` | 201 `PENDIENTE`, pedido 7 | Sí | [captura](2026-12-15_e2_vulnerable_paso05_ana-pide-5-ratones-mas.png) |
| 15/12/2026 | e2 | vulnerable | 6 | 201 `PENDIENTE` | 201 `PENDIENTE`, pedido 8: ana supera los 3 pedidos pendientes | Sí | [captura](2026-12-15_e2_vulnerable_paso06_ana-pide-por-tercera-vez.png) |
| 15/12/2026 | e2 | vulnerable | 7 | 201 las 5 veces | 201 las 5 veces: el último es el pedido 13 (8 + 5); *Test Results*: «Envío 5 de 5: 201» | Sí | [captura](2026-12-15_e2_vulnerable_paso07_ana-repite-el-pedido.png) · [Test Results](2026-12-15_e2_vulnerable_paso07_ana-repite-el-pedido-test-results.png) |
| 15/12/2026 | e2 | vulnerable | 8 | 200 con `"stock": 0` | 200 con `"stock": 0` | Sí | [captura](2026-12-15_e2_vulnerable_paso08_ana-consulta-producto-2.png) |
| 15/12/2026 | e2 | vulnerable | 9 | 409 «No hay stock suficiente de: Ratón inalámbrico» | 409 «No hay stock suficiente de: Ratón inalámbrico» | Sí | [captura](2026-12-15_e2_vulnerable_paso09_bruno-pide-1-raton.png) |
| 15/12/2026 | e2 | vulnerable | 10 | 200 con `"estado": "CANCELADO"` | 200 con `"estado": "CANCELADO"` | Sí | [captura](2026-12-15_e2_vulnerable_paso10_ana-cancela-pedido-1.png) |
| 15/12/2026 | e2 | vulnerable | 11 | 409 «No hay stock suficiente de: Ratón inalámbrico» | 409 «No hay stock suficiente de: Ratón inalámbrico»; sin ningún `WARN` en el log | Sí | [captura](2026-12-15_e2_vulnerable_paso11_ana-pide-5-ratones-de-nuevo.png) · [log](2026-12-15_e2_vulnerable_logs.log) |
| 15/12/2026 | e2 | corregido | 3 | 200 con `"stock": 40` | 200 con `"stock": 40` | Sí | [captura](2026-12-15_e2_corregido_paso03_ana-consulta-producto-2.png) |
| 15/12/2026 | e2 | corregido | 4 | 201 `PENDIENTE` (uso legítimo) | 201 `PENDIENTE`, pedido 6 (5 ratones, 122.50) | Sí | [captura](2026-12-15_e2_corregido_paso04_ana-pide-5-ratones.png) |
| 15/12/2026 | e2 | corregido | 5 | 201 `PENDIENTE` (uso legítimo) | 201 `PENDIENTE`, pedido 7 | Sí | [captura](2026-12-15_e2_corregido_paso05_ana-pide-5-ratones-mas.png) |
| 15/12/2026 | e2 | corregido | 6 | 409 «Has alcanzado el máximo de 3 pedidos pendientes…» | 409 «Has alcanzado el máximo de 3 pedidos pendientes. Cancela alguno o espera a que se envíe» | Sí | [captura](2026-12-15_e2_corregido_paso06_ana-pide-por-tercera-vez.png) |
| 15/12/2026 | e2 | corregido | 7 | 409 las 5 veces | 409 «Has alcanzado el máximo de 3 pedidos pendientes…»; *Test Results*: «Envío 5 de 5: 409» (la captura del cuerpo es de un envío anterior: 10 ms frente a 12 ms; todos dan el mismo 409). Ningún envío creó un pedido (el siguiente id es el 8, de bruno) | Sí | [captura](2026-12-15_e2_corregido_paso07_ana-repite-el-pedido.png) · [Test Results](2026-12-15_e2_corregido_paso07_ana-repite-el-pedido-test-results.png) |
| 15/12/2026 | e2 | corregido | 8 | 200 con `"stock": 30` | 200 con `"stock": 30` | Sí | [captura](2026-12-15_e2_corregido_paso08_ana-consulta-producto-2.png) |
| 15/12/2026 | e2 | corregido | 9 | 201 `PENDIENTE` (uso legítimo) | 201 `PENDIENTE`, pedido 8 de bruno (1 ratón) | Sí | [captura](2026-12-15_e2_corregido_paso09_bruno-pide-1-raton.png) |
| 15/12/2026 | e2 | corregido | 10 | 200 con `"estado": "CANCELADO"` | 200 con `"estado": "CANCELADO"` | Sí | [captura](2026-12-15_e2_corregido_paso10_ana-cancela-pedido-1.png) |
| 15/12/2026 | e2 | corregido | 11 | 201 `PENDIENTE` (uso legítimo) | 201 `PENDIENTE`, pedido 9 | Sí | [captura](2026-12-15_e2_corregido_paso11_ana-pide-5-ratones-de-nuevo.png) · [log](2026-12-15_e2_corregido_logs.log) |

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
| 16/12/2026 | vulnerable | Del caso | Códigos de la columna «vulnerable»: `ana` agota el stock y `bruno` recibe 409 | 20 de 20 tests superados: 201 en todos los pedidos de `ana`; 409 para `bruno` y para el pedido final de `ana`; sin avisos `WARN` | Sí | [captura](2026-12-16_e3_vulnerable_runner.png) · [JSON](2026-12-16_e3_vulnerable_runner.json) · [log](2026-12-16_e3_vulnerable_logs.log) |
| 16/12/2026 | corregido | Del caso | Códigos de la columna «corregido»: 409 a partir del tercer pedido pendiente y `bruno` puede comprar | 20 de 20 tests superados: 409 en el tercer pedido y en las repeticiones; 201 para `bruno` y para el pedido final de `ana`; sin avisos `WARN` | Sí | [captura](2026-12-16_e3_corregido_runner.png) · [JSON](2026-12-16_e3_corregido_runner.json) · [log](2026-12-16_e3_corregido_logs.log) |
| 17/12/2026 | corregido | De la base | Todos los códigos esperados: la corrección mantiene la funcionalidad de la base | 42 de 42 tests superados; 10 avisos `WARN`, los de los accesos rechazados de la colección | Sí | [captura](2026-12-17_e3_corregido_base_runner.png) · [JSON](2026-12-17_e3_corregido_base_runner.json) · [log](2026-12-17_e3_corregido_base_logs.log) |

## Comprobación adicional: peticiones simultáneas

La ficha envía los pedidos uno detrás de otro (en el paso 7, «Envío 5 de 5» cuenta envíos sucesivos, no simultáneos). Esta comprobación, descrita en el apartado 6 del [README del caso](../README.md), envía con `curl` y `xargs -P 10` diez pedidos de `ana` a la vez (5 ratones cada uno), en un ejemplo recién arrancado. Se hizo en el equipo de desarrollo (Fedora 44), con cada versión arrancada de cero.

Cada ejecución deja dos ficheros:

```
<fecha>_simultaneas_<versión>_salida.txt   # comandos, códigos HTTP, cuerpo de cada respuesta y estado antes y después
<fecha>_simultaneas_<versión>_logs.log     # docker compose logs de la aplicación
```

| Fecha | Versión | Resultado esperado | Resultado obtenido | ¿Coincide? | Evidencia |
|---|---|---|---|---|---|
| 01/01/2027 | corregido | Exactamente 2 pedidos aceptados (`2 201` y `8 409`): `ana` ya tenía uno pendiente | `2 201` y `8 409` «Has alcanzado el máximo de 3 pedidos pendientes…»; `ana` pasa de 1 a 3 pedidos pendientes y el stock del producto 2, de 40 a 30 | Sí | [salida](2027-01-01_simultaneas_corregido_salida.txt) · [log](2027-01-01_simultaneas_corregido_logs.log) |
| 01/01/2027 | vulnerable | La mayoría fallan por el bloqueo optimista del producto (`@Version`) | `1 201` y `9 409` «Otra petición ha modificado los mismos datos a la vez. Vuelve a intentarlo»; el stock pasa de 40 a 35, coherente con el único pedido creado | Sí | [salida](2027-01-01_simultaneas_vulnerable_salida.txt) · [log](2027-01-01_simultaneas_vulnerable_logs.log) |

En ninguna de las dos versiones hay avisos `WARN` en el log: los 409 no se registran. El código de creación de pedidos de la versión corregida coincide con el de la aplicación base salvo en los comentarios, por lo que la prueba también sirve para la base.
