# Evidencias del caso API4 (consumo de recursos)

En esta carpeta se guardan las evidencias de cada ejecución de la ficha de prueba (apartados 3 y 6 del [README del caso](../README.md)). Cada ficha se ejecuta al menos dos veces: una durante la implementación del caso y otra durante la verificación de reproducibilidad, partiendo siempre del ejemplo reiniciado (`docker compose down` y `docker compose up --build`). Hay además una tercera ejecución (e3), más ligera, en un equipo limpio con Windows 11: la colección de Postman del caso, ejecutada con el *Collection Runner* y sin capturas paso a paso (ver [Verificación en un equipo limpio](../../verificacion-entorno-limpio/README.md)).

## Qué se guarda

| Tipo | Formato | Cómo se obtiene |
|---|---|---|
| Capturas de pantalla | `.png` | Postman, una por paso relevante (como mínimo, los pasos 4, 5 y 7). Conviene que se vea la pestaña *Test Results*, con el número de productos, el tamaño de la respuesta y el tiempo. |
| Salida del ataque repetido | `.txt` | La salida de los comandos `curl` de los pasos 6 y 7 del README del caso (tiempos de las 20 peticiones de ana y de la de bruno), copiada de la terminal. |
| Consumo de recursos | `.txt` o `.png` | `docker stats --no-stream` durante el paso 6, para registrar la memoria y la CPU del contenedor de la aplicación. |
| Logs de la aplicación | `.log` | `docker compose logs app > <fichero>.log` desde la carpeta del ejemplo, al terminar la ejecución. En la versión corregida no deben aparecer avisos. En la vulnerable solo aparecen si la aplicación se queda sin memoria (`OutOfMemoryError`). |

## Nombres de los ficheros

`<fecha>_<ejecución>_<versión>_<paso>_<descripción>.<ext>`, por ejemplo:

```
2026-12-07_e1_vulnerable_paso05_ana-pide-un-millon-de-productos.png
2026-12-07_e1_vulnerable_paso06_ataque-repetido.txt
2026-12-07_e1_vulnerable_paso06_docker-stats.txt
2026-12-07_e1_corregido_logs.log
```

- `<ejecución>`: `e1` (implementación), `e2` (verificación de reproducibilidad) o `e3` (comprobación en un equipo limpio; sus ficheros se nombran como se indica en el último apartado).
- `<versión>`: `vulnerable` o `corregido`.

## Registro de resultados

Una fila por paso y versión. «Resultado obtenido» recoge lo observado (código HTTP, número de productos, tamaño y tiempo de la respuesta); «Evidencia» enlaza el fichero. Para la ejecución e2 se repiten las mismas filas.

| Fecha | Ejecución | Versión | Paso | Resultado esperado | Resultado obtenido | ¿Coincide? | Evidencia |
|---|---|---|---|---|---|---|---|
| 06/12/2026 | e1 | vulnerable | 3 | 200 con 20 productos | 200, `"tamano": 20`, 2,98 KB, 31 ms | Sí | [captura](2026-12-06_e1_vulnerable_paso03_ana-lista-productos.png) |
| 06/12/2026 | e1 | vulnerable | 4 | 200 con 50 productos (unos 7 KB) | 200, `"tamano": 50`, 7,29 KB, 32 ms | Sí | [captura](2026-12-06_e1_vulnerable_paso04_ana-lista-50-productos.png) |
| 06/12/2026 | e1 | vulnerable | 5 | 200 con los 100.008 productos (unos 15 MB) | 200, los 100.008 productos, `"tamano": 1000000`, 14,89 MB, 757 ms | Sí | [captura](2026-12-06_e1_vulnerable_paso05_ana-pide-un-millon-de-productos.png) |
| 06/12/2026 | e1 | vulnerable | 6 | Varios segundos por petición; la memoria sube (o errores 500 por `OutOfMemoryError`) | 20 peticiones con 200, de 2,96 a 8,77 s (media 6,93 s). `docker stats`: 1,37 GiB y 960 % de CPU (captura de una ronda posterior del ataque). Sin `OutOfMemoryError` | Sí | [salida de curl](2026-12-06_e1_vulnerable_paso06_ataque-repetido.txt) · [docker stats](2026-12-06_e1_vulnerable_paso06_docker-stats.png) · [log](2026-12-06_e1_vulnerable_logs.log) |
| 06/12/2026 | e1 | vulnerable | 7 | 200, pero tarda varios segundos | 200 en 6,23 s (Postman); 5,49 s en la salida de `curl` | Sí | [captura](2026-12-06_e1_vulnerable_paso07_bruno-consulta-producto-1.png) · [salida de curl](2026-12-06_e1_vulnerable_paso06_ataque-repetido.txt) |
| 06/12/2026 | e1 | corregido | 3 | 200 con 20 productos | 200, `"tamano": 20`, 2,98 KB, 57 ms | Sí | [captura](2026-12-06_e1_corregido_paso03_ana-lista-productos.png) |
| 06/12/2026 | e1 | corregido | 4 | 200 con 50 productos (unos 7 KB) | 200, `"tamano": 50`, 7,29 KB, 44 ms | Sí | [captura](2026-12-06_e1_corregido_paso04_ana-lista-50-productos.png) |
| 06/12/2026 | e1 | corregido | 5 | 200 con 50 productos (unos 7 KB), `"tamano": 50` | 200, `"tamano": 50`, `"totalPaginas": 2001`, 7,29 KB, 38 ms | Sí | [captura](2026-12-06_e1_corregido_paso05_ana-pide-un-millon-de-productos.png) |
| 06/12/2026 | e1 | corregido | 6 | Unos milisegundos por petición; la memoria no cambia | 20 peticiones con 200, de 0,05 a 0,10 s (media 0,07 s). `docker stats` (después del ataque): 358 MB, 0,11 % de CPU y 819 kB enviados | Sí | [salida de curl](2026-12-06_e1_corregido_paso06_ataque-repetido.txt) · [docker stats](2026-12-06_e1_corregido_paso06_docker-stats.png) · [log](2026-12-06_e1_corregido_logs.log) |
| 06/12/2026 | e1 | corregido | 7 | 200 en unos milisegundos | 200 en 13 ms (Postman); 0,009 s en la salida de `curl` | Sí | [captura](2026-12-06_e1_corregido_paso07_bruno-consulta-producto-1.png) · [salida de curl](2026-12-06_e1_corregido_paso06_ataque-repetido.txt) |
| 06/12/2026 | e2 | vulnerable | 3 | 200 con 20 productos | 200, `"tamano": 20`, 2,98 KB, 117 ms | Sí | [captura](2026-12-06_e2_vulnerable_paso03_ana-lista-productos.png) |
| 06/12/2026 | e2 | vulnerable | 4 | 200 con 50 productos (unos 7 KB) | 200, `"tamano": 50`, 7,29 KB, 48 ms | Sí | [captura](2026-12-06_e2_vulnerable_paso04_ana-lista-50-productos.png) |
| 06/12/2026 | e2 | vulnerable | 5 | 200 con los 100.008 productos (unos 15 MB) | 200, los 100.008 productos, `"tamano": 1000000`, 14,89 MB, 1,51 s | Sí | [captura](2026-12-06_e2_vulnerable_paso05_ana-pide-un-millon-de-productos.png) |
| 06/12/2026 | e2 | vulnerable | 6 | Varios segundos por petición; la memoria sube (o errores 500 por `OutOfMemoryError`) | 20 peticiones con 200, de 3,01 a 6,44 s (media 5,00 s). `docker stats`: 1,43 GiB y 980 % de CPU. Sin `OutOfMemoryError` | Sí | [salida de curl](2026-12-06_e2_vulnerable_paso06_ataque-repetido.txt) · [docker stats](2026-12-06_e2_vulnerable_paso06_docker-stats.png) · [log](2026-12-06_e2_vulnerable_logs.log) |
| 06/12/2026 | e2 | vulnerable | 7 | 200, pero tarda varios segundos | 200 en 4,60 s (Postman); 3,81 s en la salida de `curl` | Sí | [captura](2026-12-06_e2_vulnerable_paso07_bruno-consulta-producto-1.png) · [salida de curl](2026-12-06_e2_vulnerable_paso06_ataque-repetido.txt) |
| 06/12/2026 | e2 | corregido | 3 | 200 con 20 productos | 200, `"tamano": 20`, 2,98 KB, 121 ms | Sí | [captura](2026-12-06_e2_corregido_paso03_ana-lista-productos.png) |
| 06/12/2026 | e2 | corregido | 4 | 200 con 50 productos (unos 7 KB) | 200, `"tamano": 50`, 7,29 KB, 42 ms | Sí | [captura](2026-12-06_e2_corregido_paso04_ana-lista-50-productos.png) |
| 06/12/2026 | e2 | corregido | 5 | 200 con 50 productos (unos 7 KB), `"tamano": 50` | 200, `"tamano": 50`, `"totalPaginas": 2001`, 7,29 KB, 38 ms | Sí | [captura](2026-12-06_e2_corregido_paso05_ana-pide-un-millon-de-productos.png) |
| 06/12/2026 | e2 | corregido | 6 | Unos milisegundos por petición; la memoria no cambia | 20 peticiones con 200, de 0,07 a 0,15 s (media 0,11 s). `docker stats` (después del ataque): 351 MB, 0,23 % de CPU y 251 kB enviados | Sí | [salida de curl](2026-12-06_e2_corregido_paso06_ataque-repetido.txt) · [docker stats](2026-12-06_e2_corregido_paso06_docker-stats.png) · [log](2026-12-06_e2_corregido_logs.log) |
| 06/12/2026 | e2 | corregido | 7 | 200 en unos milisegundos | 200 en 13 ms (Postman); 0,024 s en la salida de `curl` | Sí | [captura](2026-12-06_e2_corregido_paso07_bruno-consulta-producto-1.png) · [salida de curl](2026-12-06_e2_corregido_paso06_ataque-repetido.txt) |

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
| 16/12/2026 | vulnerable | Del caso | Todos los productos en una sola página | 15 de 15 tests superados: 100.008 productos de 100.008, tamaño de página 1.000.000, 15.247 KB en 831 ms; sin avisos `WARN` | Sí | [captura](2026-12-16_e3_vulnerable_runner.png) · [JSON](2026-12-16_e3_vulnerable_runner.json) · [log](2026-12-16_e3_vulnerable_logs.log) |
| 16/12/2026 | corregido | Del caso | 50 productos por página | 15 de 15 tests superados: 50 productos de 100.008, tamaño de página 50, 7 KB en 29 ms; sin avisos `WARN` | Sí | [captura](2026-12-16_e3_corregido_runner.png) · [JSON](2026-12-16_e3_corregido_runner.json) · [log](2026-12-16_e3_corregido_logs.log) |
| 17/12/2026 | corregido | De la base | Todos los códigos esperados, salvo «Obtener producto inexistente (404)», que da 200 porque el producto 99 existe en este caso (migración `V3`) | 41 de 42 tests superados: solo falla «Obtener producto inexistente (404)», con 200; 9 avisos `WARN`, los de la colección | Sí | [captura](2026-12-17_e3_corregido_base_runner.png) · [JSON](2026-12-17_e3_corregido_base_runner.json) · [log](2026-12-17_e3_corregido_base_logs.log) |
