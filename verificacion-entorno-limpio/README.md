# Verificación en un equipo limpio (e3)

Las ejecuciones e1 y e2 de las fichas se hicieron en el equipo de desarrollo, con Fedora 44. Para comprobar que la guía se puede reproducir siguiendo los README, se hizo una tercera ejecución (e3) en otro equipo, con Windows 11 Pro, en el que solo se instalaron las herramientas que piden los [requisitos previos](../README.md#requisitos-previos).

Es una comprobación ligera. No repite las capturas paso a paso de e1 y e2: ejecuta la colección de Postman de cada caso con el *Collection Runner*, y el script de la colección compara el código HTTP de cada respuesta con el esperado.

## Entorno

| Elemento | Versión |
|---|---|
| Sistema operativo | Windows 11 Pro, compilación 10.0.26300 |
| Docker (Docker Desktop) | Docker 29.5.2, Docker Compose v5.1.3 |
| Git | 2.45.1.windows.1 |
| Postman (aplicación) | 12.41.2 |
| PowerShell | 7.6.11 |

Captura de las [versiones de las aplicaciones](2026-12-16_e3_versiones_aplicaciones.png). En la captura de versiones, el `1.73.0` es el de Postman CLI, no el de la aplicación.

## Procedimiento

1. Clonar el repositorio con `git clone -c core.autocrlf=false`.
2. Importar en Postman la colección de la base y las de los casos, sin seleccionar ningún entorno, y subir a 100 MB el tamaño máximo de respuesta, para que quepa la respuesta de un millón de productos de API4 (unos 15 MB).
3. Para cada caso y versión:
   1. arrancar la versión desde su carpeta con `docker compose up --build`, con los datos iniciales;
   2. dar a la variable de colección `version` el valor `vulnerable` o `corregido`;
   3. ejecutar la colección del caso con el *Collection Runner*;
   4. guardar la captura de los resultados, la exportación de la ejecución y los logs (`docker compose logs --no-color app | Out-File -Encoding utf8 <fichero>.log`);
   5. parar con `docker compose down`.
4. Arrancar de nuevo cada versión corregida, ejecutar la colección de la base y guardar lo mismo.

## Resultados

| Caso | Vulnerable, colección del caso | Corregido, colección del caso | Corregido, colección de la base |
|---|---|---|---|
| [API1](../api1-bola/evidencias/README.md#ejecución-e3-equipo-limpio) | 10 de 10 | 10 de 10 | 42 de 42 |
| [API2](../api2-autenticacion-rota/evidencias/README.md#ejecución-e3-equipo-limpio) | 11 de 11 | 11 de 11 | 42 de 42 |
| [API3](../api3-bopla/evidencias/README.md#ejecución-e3-equipo-limpio) | 8 de 8 | 8 de 8 | 42 de 42 |
| [API4](../api4-consumo-recursos/evidencias/README.md#ejecución-e3-equipo-limpio) | 15 de 15 | 15 de 15 | 41 de 42 (fallo esperado) |
| [API5](../api5-bfla/evidencias/README.md#ejecución-e3-equipo-limpio) | 10 de 10 | 10 de 10 | 42 de 42 |
| [API6](../api6-flujos-sensibles/evidencias/README.md#ejecución-e3-equipo-limpio) | 20 de 20 | 20 de 20 | 42 de 42 |
| [API8](../api8-mala-configuracion/evidencias/README.md#ejecución-e3-equipo-limpio) | 9 de 9 | 9 de 9 | 42 de 42 |

Las ejecuciones son del 16/12/2026, salvo las de la colección de la base y las tres que se repitieron desde cero (API1 vulnerable, API2 vulnerable y API2 corregido), que son del 17/12/2026.

El fallo de API4 con la colección de la base es el que documenta el README del caso: «Obtener producto inexistente (404)» pide el producto 99, que en este caso existe por los productos de la migración `V3`, y responde 200.

En los logs de las colecciones de los casos, el número de avisos `WARN` coincide con el de e2 en las 14 ejecuciones. El detalle de cada ejecución, con sus evidencias, está en el apartado «Ejecución e3» del `evidencias/README.md` de cada caso.

## Incidencias

- **Variable `tokenCaducado` vacía (API2).** Postman importó vacía esta variable de colección, que tenía como valor inicial el token caducado del paso 9. La petición iba sin token y respondía 401 también en la versión vulnerable. En e3 se rellenó a mano. La ejecución de la versión corregida del 16/12 se descartó por este motivo y se repitió el 17/12. Después de e3 se corrigió la colección: el script del login de `ana` guarda ese token.
- **Variables de token marcadas como *Secure* (API3).** Con la opción *Secure*, Postman guarda el valor de la variable en su *Vault*, y `pm.collectionVariables.set` no lo actualiza. La versión corregida recibió el token con rol ADMIN de la ejecución anterior de la vulnerable (las dos versiones firman con la misma clave), y los pasos 3 y 7 respondieron 200. Al desmarcar *Secure*, la ejecución dio el resultado esperado. Después de e3 se añadió al [README raíz](../README.md) un aviso sobre esta opción.
- **Codificación de los logs.** La consola de Windows convirtió los caracteres acentuados de algunos logs (por ejemplo, `Petici├│n` en lugar de `Petición`). Se ha corregido la codificación de esas líneas; el resto del contenido no se ha modificado. Los logs conservan los finales de línea de Windows (CRLF).
- **Identificador de la cuenta de Postman.** El campo `collection_id` de las exportaciones empieza por el identificador numérico de la cuenta de Postman usada. Se ha sustituido por `oculto`; el resto del fichero no se ha modificado.

## Organización de las evidencias

- Este directorio: el entorno, el procedimiento, el resumen y las incidencias, con la captura de las versiones.
- `evidencias/` de cada caso: tres ficheros por ejecución, con el formato `<fecha>_e3_<versión>_runner.png` (captura de los resultados del Runner), `…_runner.json` (exportación de la ejecución) y `…_logs.log` (logs de la aplicación). Las ejecuciones con la colección de la base llevan `corregido_base` como versión.
