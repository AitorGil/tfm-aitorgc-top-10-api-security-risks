# Evidencias del caso API3 (BOPLA)

En esta carpeta se guardan las evidencias de cada ejecución de la ficha de prueba (apartados 3 y 6 del [README del caso](../README.md)). Cada ficha se ejecuta al menos dos veces: una durante la implementación del caso y otra durante la verificación de reproducibilidad, partiendo siempre del ejemplo reiniciado (`docker compose down` y `docker compose up --build`). Hay además una tercera ejecución (e3), más ligera, en un equipo limpio con Windows 11: la colección de Postman del caso, ejecutada con el *Collection Runner* y sin capturas paso a paso (ver [Verificación en un equipo limpio](../../verificacion-entorno-limpio/README.md)).

## Qué se guarda

| Tipo | Formato | Cómo se obtiene |
|---|---|---|
| Capturas de pantalla | `.png` | Postman o Burp Suite, una por paso relevante (como mínimo, los pasos 4, 5, 7 y 8). En los pasos 4 y 5 conviene que se vea el cuerpo enviado y la respuesta completa, con o sin `passwordHash`. |
| Logs de la aplicación | `.log` | `docker compose logs app > <fichero>.log` desde la carpeta del ejemplo, al terminar la ejecución. |

## Nombres de los ficheros

`<fecha>_<ejecución>_<versión>_<paso>_<descripción>.<ext>`, por ejemplo:

```
2026-12-04_e1_vulnerable_paso05_ana-se-asigna-rol-admin.png
2026-12-04_e1_vulnerable_paso07_ana-lista-usuarios.png
2026-12-04_e1_corregido_paso04_ana-cambia-su-nombre.png
2026-12-04_e1_corregido_logs.log
```

- `<ejecución>`: `e1` (implementación), `e2` (verificación de reproducibilidad) o `e3` (comprobación en un equipo limpio; sus ficheros se nombran como se indica en el último apartado).
- `<versión>`: `vulnerable` o `corregido`.

## Registro de resultados

Una fila por paso y versión. «Resultado obtenido» recoge lo observado (código HTTP y lo relevante del cuerpo); «Evidencia» enlaza el fichero. Para la ejecución e2 se repiten las mismas filas.

| Fecha | Ejecución | Versión | Paso | Resultado esperado | Resultado obtenido | ¿Coincide? | Evidencia |
|---|---|---|---|---|---|---|---|
| 04/12/2026 | e1 | vulnerable | 2 | 200 con `"rol": "USER"`, sin `passwordHash` | 200 con `"rol": "USER"`, sin `passwordHash` | Sí | [captura](2026-12-04_e1_vulnerable_paso02_ana-consulta-su-perfil.png) |
| 04/12/2026 | e1 | vulnerable | 3 | 403 | 403 «No tienes permiso para esta operación»; único aviso `WARN` del log | Sí | [captura](2026-12-04_e1_vulnerable_paso03_ana-intenta-listar-usuarios.png) · [log](2026-12-04_e1_vulnerable_logs.log) |
| 04/12/2026 | e1 | vulnerable | 4 | 200, la respuesta incluye `passwordHash` | 200 con el nombre nuevo y `passwordHash` en la respuesta | Sí | [captura](2026-12-04_e1_vulnerable_paso04_ana-cambia-su-nombre.png) |
| 04/12/2026 | e1 | vulnerable | 5 | 200 con `"rol": "ADMIN"` | 200 con `"rol": "ADMIN"` y `passwordHash` | Sí | [captura](2026-12-04_e1_vulnerable_paso05_ana-se-asigna-rol-admin.png) |
| 04/12/2026 | e1 | vulnerable | 6 | 200 con un token nuevo con `"rol": "ADMIN"` | 200 con un token nuevo; su carga lleva `"rol": "ADMIN"` | Sí | [captura](2026-12-04_e1_vulnerable_paso06_ana-vuelve-a-iniciar-sesion.png) |
| 04/12/2026 | e1 | vulnerable | 7 | 200 con la lista de todos los usuarios | 200 con la lista de los tres usuarios (ana con `"rol": "ADMIN"`) | Sí | [captura](2026-12-04_e1_vulnerable_paso07_ana-lista-usuarios.png) |
| 04/12/2026 | e1 | vulnerable | 8 | 200 con `"rol": "ADMIN"` | 200 con `"rol": "ADMIN"` | Sí | [captura](2026-12-04_e1_vulnerable_paso08_ana-consulta-su-perfil.png) |
| 04/12/2026 | e1 | corregido | 2 | 200 con `"rol": "USER"`, sin `passwordHash` | 200 con `"rol": "USER"`, sin `passwordHash` | Sí | [captura](2026-12-04_e1_corregido_paso02_ana-consulta-su-perfil.png) |
| 04/12/2026 | e1 | corregido | 3 | 403 | 403 «No tienes permiso para esta operación» | Sí | [captura](2026-12-04_e1_corregido_paso03_ana-intenta-listar-usuarios.png) · [log](2026-12-04_e1_corregido_logs.log) |
| 04/12/2026 | e1 | corregido | 4 | 200 con el nombre nuevo, sin `passwordHash` | 200 con el nombre nuevo, sin `passwordHash` | Sí | [captura](2026-12-04_e1_corregido_paso04_ana-cambia-su-nombre.png) |
| 04/12/2026 | e1 | corregido | 5 | 200 con `"rol": "USER"` | 200 con `"rol": "USER"`, sin `passwordHash` | Sí | [captura](2026-12-04_e1_corregido_paso05_ana-se-asigna-rol-admin.png) |
| 04/12/2026 | e1 | corregido | 6 | 200 con un token nuevo con `"rol": "USER"` | 200 con un token nuevo | Sí | [captura](2026-12-04_e1_corregido_paso06_ana-vuelve-a-iniciar-sesion.png) |
| 04/12/2026 | e1 | corregido | 7 | 403 y aviso `WARN` en el log | 403 «No tienes permiso para esta operación»; segundo aviso `WARN` del log | Sí | [captura](2026-12-04_e1_corregido_paso07_ana-lista-usuarios.png) · [log](2026-12-04_e1_corregido_logs.log) |
| 04/12/2026 | e1 | corregido | 8 | 200 con `"rol": "USER"` | 200 con `"rol": "USER"` | Sí | [captura](2026-12-04_e1_corregido_paso08_ana-consulta-su-perfil.png) |
| 04/12/2026 | e2 | vulnerable | 2 | 200 con `"rol": "USER"`, sin `passwordHash` | 200 con `"rol": "USER"`, sin `passwordHash` | Sí | [captura](2026-12-04_e2_vulnerable_paso02_ana-consulta-su-perfil.png) |
| 04/12/2026 | e2 | vulnerable | 3 | 403 | 403 «No tienes permiso para esta operación»; único aviso `WARN` del log | Sí | [captura](2026-12-04_e2_vulnerable_paso03_ana-intenta-listar-usuarios.png) · [log](2026-12-04_e2_vulnerable_logs.log) |
| 04/12/2026 | e2 | vulnerable | 4 | 200, la respuesta incluye `passwordHash` | 200 con el nombre nuevo y `passwordHash` en la respuesta | Sí | [captura](2026-12-04_e2_vulnerable_paso04_ana-cambia-su-nombre.png) |
| 04/12/2026 | e2 | vulnerable | 5 | 200 con `"rol": "ADMIN"` | 200 con `"rol": "ADMIN"` y `passwordHash` | Sí | [captura](2026-12-04_e2_vulnerable_paso05_ana-se-asigna-rol-admin.png) |
| 04/12/2026 | e2 | vulnerable | 6 | 200 con un token nuevo con `"rol": "ADMIN"` | 200 con un token nuevo; su carga lleva `"rol": "ADMIN"` | Sí | [captura](2026-12-04_e2_vulnerable_paso06_ana-vuelve-a-iniciar-sesion.png) |
| 04/12/2026 | e2 | vulnerable | 7 | 200 con la lista de todos los usuarios | 200 con la lista de los tres usuarios (ana con `"rol": "ADMIN"`) | Sí | [captura](2026-12-04_e2_vulnerable_paso07_ana-lista-usuarios.png) |
| 04/12/2026 | e2 | vulnerable | 8 | 200 con `"rol": "ADMIN"` | 200 con `"rol": "ADMIN"` | Sí | [captura](2026-12-04_e2_vulnerable_paso08_ana-consulta-su-perfil.png) |
| 04/12/2026 | e2 | corregido | 2 | 200 con `"rol": "USER"`, sin `passwordHash` | 200 con `"rol": "USER"`, sin `passwordHash` | Sí | [captura](2026-12-04_e2_corregido_paso02_ana-consulta-su-perfil.png) |
| 04/12/2026 | e2 | corregido | 3 | 403 | 403 «No tienes permiso para esta operación» | Sí | [captura](2026-12-04_e2_corregido_paso03_ana-intenta-listar-usuarios.png) · [log](2026-12-04_e2_corregido_logs.log) |
| 04/12/2026 | e2 | corregido | 4 | 200 con el nombre nuevo, sin `passwordHash` | 200 con el nombre nuevo, sin `passwordHash` | Sí | [captura](2026-12-04_e2_corregido_paso04_ana-cambia-su-nombre.png) |
| 04/12/2026 | e2 | corregido | 5 | 200 con `"rol": "USER"` | 200 con `"rol": "USER"`, sin `passwordHash` | Sí | [captura](2026-12-04_e2_corregido_paso05_ana-se-asigna-rol-admin.png) |
| 04/12/2026 | e2 | corregido | 6 | 200 con un token nuevo con `"rol": "USER"` | 200 con un token nuevo | Sí | [captura](2026-12-04_e2_corregido_paso06_ana-vuelve-a-iniciar-sesion.png) |
| 04/12/2026 | e2 | corregido | 7 | 403 y aviso `WARN` en el log | 403 «No tienes permiso para esta operación»; segundo aviso `WARN` del log | Sí | [captura](2026-12-04_e2_corregido_paso07_ana-lista-usuarios.png) · [log](2026-12-04_e2_corregido_logs.log) |
| 04/12/2026 | e2 | corregido | 8 | 200 con `"rol": "USER"` | 200 con `"rol": "USER"` | Sí | [captura](2026-12-04_e2_corregido_paso08_ana-consulta-su-perfil.png) |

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
| 16/12/2026 | vulnerable | Del caso | Códigos de la columna «vulnerable»: con el nuevo token, `ana` lista los usuarios (200) | 8 de 8 tests superados: 200 en el paso 7; un aviso `WARN` (403 del paso 3) | Sí | [captura](2026-12-16_e3_vulnerable_runner.png) · [JSON](2026-12-16_e3_vulnerable_runner.json) · [log](2026-12-16_e3_vulnerable_logs.log) |
| 16/12/2026 | corregido | Del caso | Códigos de la columna «corregido»: 403 en el paso 7, con aviso `WARN` | 8 de 8 tests superados: 403 en el paso 7; 2 avisos `WARN` (`GET /api/admin/usuarios`, pasos 3 y 7) | Sí | [captura](2026-12-16_e3_corregido_runner.png) · [JSON](2026-12-16_e3_corregido_runner.json) · [log](2026-12-16_e3_corregido_logs.log) |
| 17/12/2026 | corregido | De la base | Todos los códigos esperados: la corrección mantiene la funcionalidad de la base | 42 de 42 tests superados; 10 avisos `WARN`, los de los accesos rechazados de la colección | Sí | [captura](2026-12-17_e3_corregido_base_runner.png) · [JSON](2026-12-17_e3_corregido_base_runner.json) · [log](2026-12-17_e3_corregido_base_logs.log) |
