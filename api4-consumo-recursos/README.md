# Caso 4. API4:2023 Unrestricted Resource Consumption

| | |
|---|---|
| **Riesgo** | [API4:2023 Unrestricted Resource Consumption](https://api-security.owasp.org/editions/2023/en/0xa4-unrestricted-resource-consumption) |
| **Fallo** | El tamaño máximo de página (`spring.data.web.pageable.max-page-size`) es tan alto que no limita nada: `GET /api/productos?size=1000000` devuelve todo el catálogo en una sola respuesta. |
| **Corrección** | Volver a `max-page-size: 50`. |
| **Ejemplos** | [`vulnerable/`](vulnerable/) y [`corregido/`](corregido/) |
| **Colección de Postman** | [`postman/api4-consumo-recursos.postman_collection.json`](postman/api4-consumo-recursos.postman_collection.json) |
| **Evidencias** | [`evidencias/`](evidencias/) |

Contenido: [1. Contexto](#1-contexto) · [2. Código vulnerable](#2-código-vulnerable) · [3. Explotación](#3-explotación) · [4. Análisis](#4-análisis) · [5. Corrección](#5-corrección) · [6. Verificación](#6-verificación) · [7. Recomendaciones adicionales](#7-recomendaciones-adicionales) · [Referencias](#referencias)

## 1. Contexto

### El riesgo

Cada petición a una API consume recursos: CPU, memoria, conexiones a la base de datos y ancho de banda. Una API sufre un **consumo de recursos sin restricciones** cuando no limita cuánto puede pedir un cliente, de modo que unas pocas peticiones bien elegidas bastan para degradar el servicio para todos los usuarios (denegación de servicio) o para disparar los costes de la infraestructura.

OWASP enumera los límites que suelen faltar: tiempo de ejecución, memoria, tamaño de los ficheros subidos, operaciones por petición, frecuencia de peticiones y **número de registros que se devuelven en cada página**. Es un riesgo muy extendido y fácil de detectar: basta con cambiar un parámetro de la petición y mirar el tamaño de la respuesta.

### El escenario en la API de pedidos

`GET /api/productos` devuelve el catálogo paginado con `?page=` y `?size=`. Cualquier usuario autenticado puede llamarlo, y es correcto: el catálogo es público para los clientes. El problema no es quién puede pedirlo, sino **cuánto** puede pedir de una vez.

Para que el efecto se note, este caso tiene un catálogo grande: la migración `V3__productos_masivos.sql` añade 100.000 productos ficticios a los 8 de los datos iniciales. La migración está en las dos versiones, así que no forma parte del `diff`.

La atacante es **ana** (usuario A), que tiene una cuenta normal. **bruno** (usuario B) es otro cliente que usa la API a la vez.

## 2. Código vulnerable

`vulnerable/src/main/resources/application.yml`:

```yaml
spring:
  data:
    web:
      pageable:
        default-page-size: 20
        # API4 VULNERABLE: el máximo es tan alto que en la práctica no hay límite. Con ?size=1000000,
        # una sola petición carga todo el catálogo en memoria y lo devuelve en una respuesta enorme.
        max-page-size: 1000000
```

El código Java es el mismo que en la aplicación base: el controlador recibe un `Pageable` y el repositorio pagina en la base de datos. Spring Data construye el `Pageable` con el `size` que envía el cliente y lo recorta a `max-page-size`. Con un máximo de un millón, el recorte no tiene efecto: la consulta pide a PostgreSQL todos los productos, Hibernate crea una entidad por cada uno, el servicio los convierte en DTO y Jackson los escribe en una sola respuesta JSON.

La propiedad es global, así que afecta a todos los listados (`/api/pedidos` y `/api/admin/usuarios` también). El caso se centra en el catálogo porque es el que tiene muchos registros.

## 3. Explotación

### Arranque del ejemplo vulnerable

```bash
cd api4-consumo-recursos/vulnerable
docker compose up --build
```

El primer arranque tarda unos segundos más que en los otros casos, porque Flyway inserta los 100.000 productos. Las dos versiones del caso usan el puerto 8080 y el mismo nombre de proyecto de Docker Compose (`api4-consumo-recursos`), así que se ejecutan de una en una: para la versión que esté en marcha con `docker compose down` antes de arrancar la otra.

### Ficha de prueba

**Situación de partida**

- Ejemplo recién arrancado (o después de `docker compose down`), con los datos iniciales y los 100.000 productos de la migración `V3`.
- Usuario A: `ana` / `ana12345`, rol USER.
- Usuario B: `bruno` / `bruno12345`, rol USER.

**Pasos y resultado esperado en la versión vulnerable**

| Paso | Acción | Petición | Usuario | Resultado esperado (vulnerable) |
|---|---|---|---|---|
| 1 | Iniciar sesión como A | `POST /api/auth/login` | ana | 200 con un token |
| 2 | Iniciar sesión como B | `POST /api/auth/login` | bruno | 200 con un token |
| 3 | A lista los productos | `GET /api/productos` | ana | 200 con los 20 primeros productos (tamaño por defecto) |
| 4 | A lista 50 productos | `GET /api/productos?size=50` | ana | 200 con 50 productos (unos 7 KB) |
| 5 | A pide un millón de productos por página | `GET /api/productos?size=1000000` | ana | **200 con los 100.008 productos en una sola respuesta (unos 15 MB)** y `"tamano": 1000000` |
| 6 | A repite el paso 5 con 20 peticiones simultáneas | `curl` (ver más abajo) | ana | **Cada petición tarda varios segundos**, y la memoria de la aplicación se dispara. En algunas ejecuciones la aplicación se queda sin memoria: parte de las peticiones responden **500** y otras tardan más de un minuto |
| 7 | B consulta un producto durante el paso 6 | `GET /api/productos/1` | bruno | 200, pero **tarda varios segundos** en lugar de unos milisegundos |

Los pasos 5 a 7 demuestran el fallo y su impacto. Los pasos 3 y 4 son el uso legítimo, que funciona igual en las dos versiones. En todos los pasos la respuesta es 200: lo que cambia es su tamaño y su tiempo.

Resultados medidos en el entorno de desarrollo (Docker Desktop con unos 3,7 GB de memoria para los contenedores):

| Medida | Vulnerable | Corregido |
|---|---|---|
| Paso 5: tamaño de la respuesta | 15,6 MB (100.008 productos) | 7 KB (50 productos) |
| Paso 5: tiempo de respuesta | 0,5-0,8 s | unos 20-70 ms |
| Paso 6: tiempo medio de cada petición | unos 5 s (máximo, 6-7 s) | unos 70 ms |
| Paso 6: memoria del contenedor de la aplicación | de 650 MB a 1,4 GB | unos 340 MB, sin cambios |
| Paso 6: errores | en 1 de 4 ejecuciones, `OutOfMemoryError`: 7 peticiones con 500 y otras de hasta 73 s | ninguno |
| Paso 7: tiempo de la petición de bruno | 4,2 s (13 ms sin el ataque) | 13 ms |

Los valores dependen del equipo, pero la diferencia entre las dos versiones se repite. La JVM de la aplicación tiene un máximo de unos 940 MB de memoria (la cuarta parte de la del contenedor), y 20 respuestas de 15 MB a la vez, con sus entidades y DTO, se acercan a ese límite: por eso, según cómo coincidan las peticiones, la aplicación responde lenta o se queda sin memoria.

**Con Postman.** Importa la colección del caso, escribe en la variable de colección `version` la versión que vas a probar (`vulnerable` o `corregido`) y ejecuta las carpetas en orden (pasos 1 a 5 y 7). Antes de ejecutarla, sube a 100 MB el tamaño máximo de respuesta de Postman (*Max response size*, en sus ajustes), para que quepa la respuesta del paso 5 (unos 15 MB). La pestaña *Test Results* de cada petición indica si el código es el esperado y, en las de listado, cuántos productos traen, el tamaño de página aplicado, cuánto ocupa la respuesta y cuánto ha tardado. Postman no puede enviar 20 peticiones a la vez, así que el paso 6 se hace con `curl`. Para el paso 7, envía la petición de bruno desde Postman mientras se ejecuta el script del paso 6.

**Con `curl`.**

```bash
# Inicia sesión y devuelve el token. Si el login falla, avisa y no devuelve nada.
login() {
  local token
  token=$(curl -s -X POST http://localhost:8080/api/auth/login -H 'Content-Type: application/json' \
    -d "{\"username\":\"$1\",\"password\":\"$2\"}" | sed -n 's/.*"token":"\([^"]*\)".*/\1/p')
  [ -n "$token" ] || echo "No se ha podido iniciar sesión como $1" >&2
  echo "$token"
}
TOKEN_ANA=$(login ana ana12345)           # paso 1
TOKEN_BRUNO=$(login bruno bruno12345)     # paso 2

# Comprobación: los dos tokens deben empezar por "eyJ"
echo "ana: ${TOKEN_ANA:0:20}...  bruno: ${TOKEN_BRUNO:0:20}..."

# Pasos 4 y 5: tamaño y tiempo de la respuesta con 50 y con un millón de productos por página
for size in 50 1000000; do
  curl -s -o /dev/null -w "size=$size: %{http_code}, %{size_download} bytes, %{time_total} s\n" \
    "http://localhost:8080/api/productos?size=$size" -H "Authorization: Bearer $TOKEN_ANA"
done

# Paso 6: 20 peticiones simultáneas del paso 5, en segundo plano
for i in $(seq 20); do
  curl -s -o /dev/null -w "ana $i: %{http_code}, %{time_total} s\n" \
    "http://localhost:8080/api/productos?size=1000000" -H "Authorization: Bearer $TOKEN_ANA" &
done

# Paso 7: mientras tanto, bruno consulta un producto
sleep 1
curl -s -o /dev/null -w "bruno: %{http_code}, %{time_total} s\n" \
  http://localhost:8080/api/productos/1 -H "Authorization: Bearer $TOKEN_BRUNO"
wait
```

Ejecuta todos los comandos en la misma terminal, porque los tokens se guardan en variables de esa sesión. Si `TOKEN_ANA` o `TOKEN_BRUNO` están vacíos (por ejemplo, porque el login se hizo en otra terminal o antes de que la aplicación terminara de arrancar), las peticiones llegan sin un token válido y responden 401, y en el log aparece `Bearer token is malformed`. En ese caso, repite los dos `login` antes del paso 6. Los tokens caducan a los 30 minutos.

Durante el paso 6, `docker stats` muestra el consumo de memoria y CPU del contenedor de la aplicación.

## 4. Análisis

**Por qué se produce.** La paginación existe precisamente para limitar cuánto trabajo hace el servidor en cada petición, pero solo sirve si el **servidor** fija el máximo. Aquí el tamaño de página lo decide el cliente: el límite que tendría que imponer el servidor está configurado con un valor que nunca se alcanza. El código es correcto y el fallo está en un valor de configuración, por eso es fácil que pase desapercibido en una revisión de código.

Una petición de un millón de elementos obliga a la aplicación a:

1. Pedir a PostgreSQL todas las filas de la tabla.
2. Crear en memoria una entidad JPA por cada fila y, después, un DTO por cada entidad.
3. Escribir con Jackson una respuesta JSON de varios megas y enviarla por la red.

Todo eso ocurre a la vez en memoria, por cada petición. Con varias peticiones simultáneas, la aplicación se queda sin CPU y sin memoria, y las peticiones de los demás usuarios esperan su turno.

**Impacto.**

- **Denegación de servicio**: un solo usuario con una cuenta normal degrada la API para todos (paso 7). Con 20 peticiones simultáneas la aplicación ya llega a quedarse sin memoria (`OutOfMemoryError`) en algunas ejecuciones: varias peticiones responden 500 y el resto tarda más de un minuto.
- **Coste**: cada respuesta mueve unos 15 MB. En un entorno en la nube, el tráfico de salida y el escalado automático se pagan.
- **Extracción masiva de datos**: aunque aquí el catálogo es público, el mismo fallo en un listado con datos más sensibles permite descargar toda la tabla en una petición, en lugar de tener que recorrer miles de páginas.
- **Difícil de detectar**: mientras la aplicación aguanta, todas las peticiones responden 200 y no dejan ningún aviso en el log. Desde el servidor, el ataque parece tráfico legítimo hasta que aparecen los errores de memoria.

## 5. Corrección

`corregido/src/main/resources/application.yml`:

```yaml
spring:
  data:
    web:
      pageable:
        default-page-size: 20
        # API4 CORREGIDO: como máximo 50 elementos por página. Si el cliente pide más, Spring Data
        # aplica 50, así que ninguna petición puede cargar todo el catálogo de una vez.
        max-page-size: 50
```

La diferencia completa entre las dos versiones es esta línea de configuración:

```bash
diff -ru api4-consumo-recursos/vulnerable api4-consumo-recursos/corregido
```

### Por qué así

- **El servidor fija el límite.** Spring Data recorta el `size` que pide el cliente a `max-page-size` antes de construir la consulta. La respuesta indica el tamaño aplicado (`"tamano": 50`) y el número total de páginas, así que un cliente legítimo puede recorrer el catálogo completo página a página.
- **Se recorta, no se rechaza.** Pedir más de 50 no es un error: el cliente recibe 50. Responder 400 también sería válido, pero recortar es el comportamiento estándar de Spring Data y no rompe a los clientes que piden páginas grandes por costumbre.
- **Un solo punto para todos los listados.** La propiedad global protege a la vez los productos, los pedidos y los usuarios, y a cualquier listado nuevo que reciba un `Pageable`.
- **El coste de cada petición queda acotado.** Con 50 elementos por página, la consulta, la memoria y la respuesta tienen un tamaño máximo conocido, aunque el catálogo crezca.

### Qué aporta Spring Security y qué programa el desarrollador

| Control | Quién | En este caso |
|---|---|---|
| Autenticación y autorización por endpoint | Spring Security, con las reglas que escribe el desarrollador | Igual en las dos versiones. Impide el acceso anónimo, pero no limita cuánto pide un usuario autenticado. |
| **Tamaño máximo de página** | **Desarrollador**, con la propiedad de Spring Data `max-page-size` | Es lo que falla en la versión vulnerable y lo que recupera la corregida. Spring Security no interviene. |
| Paginación en la base de datos (no en memoria) | Desarrollador, con Spring Data JPA | Igual en las dos versiones: el repositorio recibe el `Pageable` y PostgreSQL devuelve solo las filas de la página. |
| Límite de peticiones por usuario (*rate limiting*) | Desarrollador, o la infraestructura (pasarela de API, proxy) | No existe en ninguna de las dos versiones (salvo el límite de intentos de login). Spring Security no lo ofrece. |
| Límites de memoria y CPU del contenedor | Infraestructura | No están configurados en `docker-compose.yml`. Ver el apartado 7. |

## 6. Verificación

Para la versión vulnerable con `docker compose down` y arranca la corregida:

```bash
cd api4-consumo-recursos/corregido
docker compose up --build
```

Repite los mismos pasos de la ficha (la colección de Postman y los comandos `curl` del apartado 3 sirven sin cambios).

**Resultado esperado en la versión corregida**

| Paso | Petición | Usuario | Resultado esperado (corregido) |
|---|---|---|---|
| 1-2 | `POST /api/auth/login` | ana, bruno | 200 con un token |
| 3 | `GET /api/productos` | ana | 200 con los 20 primeros productos, igual que en la vulnerable (**funcionalidad legítima**) |
| 4 | `GET /api/productos?size=50` | ana | 200 con 50 productos (**funcionalidad legítima**) |
| 5 | `GET /api/productos?size=1000000` | ana | **200 con 50 productos (unos 7 KB)**, `"tamano": 50` y `"totalPaginas": 2001` |
| 6 | 20 peticiones simultáneas del paso 5 | ana | **Cada petición tarda unos milisegundos**, y la memoria de la aplicación no cambia |
| 7 | `GET /api/productos/1` durante el paso 6 | bruno | 200 en unos milisegundos, igual que sin el ataque |

La respuesta del paso 5 empieza así:

```json
{"contenido":[ ...50 productos... ],"pagina":0,"tamano":50,"totalElementos":100008,"totalPaginas":2001}
```

**Registro en el log.** En la versión corregida no aparece ningún aviso: todas las peticiones son válidas y responden 200. En la vulnerable tampoco, salvo cuando la aplicación se queda sin memoria: entonces se registra `ERROR ... Error no controlado` con `java.lang.OutOfMemoryError: Java heap space`, cuando el daño ya está hecho. Detectar un abuso de este tipo a tiempo exige métricas (tiempo de respuesta, memoria, tamaño de las respuestas) o un límite de peticiones que registre los rechazos. Es una de las recomendaciones del apartado 7.

**Criterio de corrección.** El caso se da por corregido si se cumplen las tres condiciones:

1. La explotación deja de tener éxito: el paso 5 devuelve 50 productos, y los pasos 6 y 7 ya no degradan el servicio.
2. La respuesta no revela información protegida: el catálogo es público, así que aquí la condición se traduce en que la respuesta no supera el tamaño máximo de página.
3. La funcionalidad legítima se mantiene: pasos 3 y 4, y el catálogo completo se puede seguir recorriendo página a página.

La versión corregida pasa también la colección de la aplicación base (`postman/pedidos-base.postman_collection.json`), con una excepción que no tiene que ver con la corrección: «Obtener producto inexistente (404)» pide el producto 99, que en este caso sí existe por los productos de la migración `V3`, y responde 200.

Los resultados obtenidos en cada ejecución (fecha, versión, respuesta de cada paso y capturas) se registran en [`evidencias/`](evidencias/).

## 7. Recomendaciones adicionales

### Buenas prácticas

- **Fija siempre un tamaño máximo de página en el servidor**, y revisa también los endpoints que devuelven colecciones sin paginar.
- Limita también el tamaño de las **entradas**: longitud de los textos, número de elementos de las listas (como las líneas de un pedido) y tamaño máximo del cuerpo de la petición y de los ficheros subidos. La aplicación base ya limita las líneas de un pedido y las unidades de cada línea con Bean Validation.
- Añade un **límite de peticiones por usuario** (*rate limiting*), en la propia aplicación o en la infraestructura (pasarela de API, proxy inverso). Es la defensa frente al ataque repetido del paso 6 con páginas legítimas de 50 elementos.
- Configura **límites de memoria y CPU** en los contenedores (`mem_limit`, `cpus` o `deploy.resources.limits` en Docker Compose) y **tiempos máximos** en las consultas y en las peticiones. Si algo falla, que falle solo esa petición o ese contenedor.
- Vigila el tiempo de respuesta, el tamaño de las respuestas y el consumo de memoria, y configura **alertas de gasto** en los proveedores de la nube.

### Cobertura de las recomendaciones de OWASP

Recomendaciones del apartado *How To Prevent* de API4:2023 y su cobertura en este caso, junto con la aplicación base:

| Recomendación de OWASP | ¿Cubierta? | Dónde |
|---|---|---|
| Usar soluciones que faciliten limitar la memoria, la CPU, el número de reinicios y los descriptores de ficheros y procesos (contenedores, código *serverless*). | Parcialmente | La aplicación se ejecuta en contenedores, pero `docker-compose.yml` no fija límites de memoria ni de CPU. Se ha dejado así para que el efecto del ataque se vea en el entorno local. |
| Definir y aplicar un tamaño máximo para todos los parámetros y cuerpos de entrada (longitud de los textos, elementos de las listas, tamaño de los ficheros). | Parcialmente | Los DTO de entrada de la base limitan longitudes, líneas por pedido y unidades por línea con Bean Validation. No hay un límite explícito del tamaño del cuerpo de la petición, y la API no admite subida de ficheros. |
| Limitar la frecuencia con la que un cliente puede llamar a la API en un periodo de tiempo (*rate limiting*). | No | Solo existe el límite de intentos de login. Un límite general queda fuera del alcance de la guía, porque necesitaría una dependencia adicional o una pasarela de API. |
| Ajustar ese límite a las necesidades del negocio, con políticas más estrictas en algunos endpoints. | No | Por el mismo motivo que la anterior. |
| Limitar cuántas veces o con qué frecuencia un cliente puede ejecutar una misma operación (por ejemplo, validar un código de un solo uso o pedir la recuperación de la contraseña). | Parcialmente | El login bloquea un usuario tras 5 fallos seguidos. No hay otras operaciones de este tipo en la API. |
| Validar en el servidor los parámetros de la consulta y del cuerpo, en especial el que controla el número de registros de la respuesta. | Sí | Es la corrección del caso: `max-page-size: 50` recorta el `size` que pide el cliente. Verificado en el paso 5. |
| Configurar límites de gasto en los proveedores de servicios e integraciones, o alertas de facturación si no es posible. | No aplica | La API se ejecuta en local y no usa servicios de terceros de pago. |

## Referencias

- [OWASP API Security Top 10 (2023): API4 Unrestricted Resource Consumption](https://api-security.owasp.org/editions/2023/en/0xa4-unrestricted-resource-consumption)
- [OWASP Web Service Security Cheat Sheet: Availability](https://cheatsheetseries.owasp.org/cheatsheets/Web_Service_Security_Cheat_Sheet.html#availability)
- [Spring Data Commons: Web support (paginación)](https://docs.spring.io/spring-data/commons/reference/repositories/core-extensions.html#core.web)
- [CWE-770: Allocation of Resources Without Limits or Throttling](https://cwe.mitre.org/data/definitions/770.html)
- [CWE-400: Uncontrolled Resource Consumption](https://cwe.mitre.org/data/definitions/400.html)
