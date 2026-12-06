# Evidencias del caso API3 (BOPLA)

En esta carpeta se guardan las evidencias de cada ejecución de la ficha de prueba (apartados 3 y 6 del [README del caso](../README.md)). Cada ficha se ejecuta al menos dos veces: una durante la implementación del caso y otra durante la verificación de reproducibilidad, partiendo siempre del ejemplo reiniciado (`docker compose down` y `docker compose up --build`).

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

- `<ejecución>`: `e1` (implementación) o `e2` (verificación de reproducibilidad).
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
