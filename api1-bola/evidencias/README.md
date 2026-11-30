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
| | e1 | vulnerable | 5 | 200 con el pedido de bruno | | | |
| | e1 | vulnerable | 8 | 200, pedido de bruno cancelado | | | |
| | e1 | vulnerable | 9 | 200, `"estado": "CANCELADO"` | | | |
| | e1 | corregido | 3-4 | 200, uso legítimo | | | |
| | e1 | corregido | 5 | 404, sin datos del pedido | | | |
| | e1 | corregido | 8 | 404 y aviso `WARN` en el log | | | |
| | e1 | corregido | 9 | 200, `"estado": "PENDIENTE"` | | | |
