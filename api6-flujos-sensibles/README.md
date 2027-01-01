# Caso 6. API6:2023 Unrestricted Access to Sensitive Business Flows

| | |
|---|---|
| **Riesgo** | [API6:2023 Unrestricted Access to Sensitive Business Flows](https://api-security.owasp.org/editions/2023/en/0xa6-unrestricted-access-to-sensitive-business-flows) |
| **Fallo** | `PedidoService.crear` no comprueba cuántos pedidos `PENDIENTE` tiene ya el usuario. El límite está configurado (`app.pedidos.max-pendientes: 3`), pero nadie lo aplica: repitiendo pedidos pequeños, un usuario reserva todo el stock de un producto sin pagarlo. |
| **Corrección** | Volver a aplicar el límite (409 al superarlo), con la fila del usuario bloqueada para que sus pedidos se creen de uno en uno. |
| **Ejemplos** | [`vulnerable/`](vulnerable/) y [`corregido/`](corregido/) |
| **Colección de Postman** | [`postman/api6-flujos-sensibles.postman_collection.json`](postman/api6-flujos-sensibles.postman_collection.json) |
| **Evidencias** | [`evidencias/`](evidencias/) |

Contenido: [1. Contexto](#1-contexto) · [2. Código vulnerable](#2-código-vulnerable) · [3. Explotación](#3-explotación) · [4. Análisis](#4-análisis) · [5. Corrección](#5-corrección) · [6. Verificación](#6-verificación) · [7. Recomendaciones adicionales](#7-recomendaciones-adicionales) · [Referencias](#referencias)

## 1. Contexto

### El riesgo

En los casos anteriores, el atacante hacía algo que **no debía poder hacer**: ver un pedido ajeno, usar un token falsificado, cambiarse el rol o llamar a una función de administración. En API6, cada petición del atacante es **legítima**: es un usuario normal que usa una función que le corresponde, con datos válidos. El problema es el **volumen**: la API permite repetir un flujo de negocio tantas veces y tan rápido como se quiera, y usado así, de forma automatizada, perjudica al negocio.

OWASP lo califica de fácil de explotar y muy extendido. El impacto técnico es moderado (no se rompe nada ni se filtran datos), pero el de negocio puede ser grave: los ejemplos típicos son acaparar las entradas de un concierto o los productos de un lanzamiento para revenderlos, o reservar todo el stock sin intención de comprar para que la competencia no pueda vender.

### El escenario en la API de pedidos

Crear un pedido (`POST /api/pedidos`) es un **flujo sensible**: el pedido nace `PENDIENTE` y descuenta el stock en ese momento, antes de pagarse o enviarse. Un pedido pendiente es, en la práctica, una reserva gratuita de unidades.

La aplicación base limita ese flujo de dos formas:

- **Unidades por producto**: como máximo 5 unidades de un mismo producto en cada pedido (`app.pedidos.max-unidades-por-producto`).
- **Pedidos pendientes**: como máximo 3 pedidos `PENDIENTE` a la vez por usuario (`app.pedidos.max-pendientes`).

El primer límite impide llevarse todo el stock con un solo pedido. El segundo impide repetir pedidos pequeños sin fin. Este caso quita **solo el segundo**: el primero sigue en las dos versiones, y es lo que obliga al atacante a automatizar muchos pedidos pequeños.

La atacante es **ana** (usuario A), que quiere acaparar el Ratón inalámbrico (producto 2, 40 unidades). **bruno** (usuario B) es un cliente legítimo que quiere comprar uno.

## 2. Código vulnerable

`vulnerable/src/main/java/es/aitorgc/tfm/pedidos/service/PedidoService.java`:

```java
@Transactional
public PedidoResponse crear(PedidoRequest request, String username) {
    comprobarUnidadesPorProducto(request);

    Usuario usuario = usuarioRepository.findByUsername(username)
            .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));

    // API6 VULNERABLE: no se comprueba cuántos pedidos PENDIENTE tiene ya el usuario. El límite
    // está configurado (app.pedidos.max-pendientes), pero nadie lo aplica: repitiendo pedidos
    // pequeños, un usuario (o un script) puede reservar todo el stock de un producto sin pagarlo.

    Pedido pedido = new Pedido(usuario);
    for (LineaPedidoRequest lineaRequest : request.lineas()) {
        // ... busca el producto, comprueba el stock y lo descuenta
    }
    return PedidoResponse.desde(pedidoRepository.save(pedido));
}
```

Todo lo que hace el método es correcto: el usuario sale del token, el precio y el total los calcula el servidor, se valida la entrada y se comprueba el stock y el límite de unidades. Lo que falta es una regla de negocio: **cuántas veces** puede un usuario repetir el flujo.

## 3. Explotación

### Arranque del ejemplo vulnerable

```bash
cd api6-flujos-sensibles/vulnerable
docker compose up --build
```

Las dos versiones del caso usan el puerto 8080 y el mismo nombre de proyecto de Docker Compose (`api6-flujos-sensibles`), así que se ejecutan de una en una. Para empezar siempre desde los datos iniciales, para la versión que esté en marcha con `docker compose down` antes de arrancar la otra. Es importante en este caso: la explotación agota el stock de un producto.

### Ficha de prueba

**Situación de partida**

- Ejemplo recién arrancado (o después de `docker compose down`), con los datos iniciales.
- Usuario A: `ana` / `ana12345`. Tiene un pedido `PENDIENTE` (el 1).
- Usuario B: `bruno` / `bruno12345`. Tiene un pedido `PENDIENTE` (el 4).
- El producto 2 (Ratón inalámbrico) tiene 40 unidades. Ninguno de los pedidos iniciales pendientes lo incluye.
- Límites: 5 unidades de un mismo producto por pedido (en las dos versiones) y 3 pedidos `PENDIENTE` por usuario (solo en la corregida).

**Pasos y resultado esperado en la versión vulnerable**

Todos los pedidos de ana son iguales: 5 unidades del producto 2 (`{"lineas":[{"productoId":2,"cantidad":5}]}`).

| Paso | Acción | Petición | Usuario | Resultado esperado (vulnerable) |
|---|---|---|---|---|
| 1 | Iniciar sesión como A | `POST /api/auth/login` | ana | 200 con un token |
| 2 | Iniciar sesión como B | `POST /api/auth/login` | bruno | 200 con un token |
| 3 | A consulta el producto | `GET /api/productos/2` | ana | 200 con `"stock": 40` |
| 4 | A pide 5 ratones | `POST /api/pedidos` | ana | 201 `PENDIENTE`. ana tiene 2 pedidos pendientes; quedan 35 unidades |
| 5 | A pide 5 ratones más | `POST /api/pedidos` | ana | 201. ana tiene 3 pedidos pendientes; quedan 30 unidades |
| 6 | A pide 5 ratones por tercera vez | `POST /api/pedidos` | ana | **201**: ana supera los 3 pedidos pendientes; quedan 25 unidades |
| 7 | A repite el pedido 5 veces, como haría un script | `POST /api/pedidos` (×5) | ana | **201 las 5 veces**: ana tiene 9 pedidos pendientes |
| 8 | A consulta el producto | `GET /api/productos/2` | ana | 200 con **`"stock": 0`** |
| 9 | B pide 1 ratón | `POST /api/pedidos` | bruno | **409 «No hay stock suficiente de: Ratón inalámbrico»** |
| 10 | A cancela su pedido 1 | `POST /api/pedidos/1/cancelacion` | ana | 200 con `"estado": "CANCELADO"` |
| 11 | A pide 5 ratones de nuevo | `POST /api/pedidos` | ana | 409 «No hay stock suficiente de: Ratón inalámbrico» |

Los pasos 6 y 7 demuestran el fallo, y los pasos 8 y 9, su impacto: ana ha reservado las 40 unidades sin pagar ninguna, y bruno no puede comprar. Los pasos 3 a 5 son el uso legítimo: dos pedidos nuevos, dentro del límite, funcionan igual en las dos versiones. Los pasos 10 y 11 comprueban en la versión corregida que el límite no es un bloqueo permanente; en la vulnerable, el pedido 11 falla porque ya no queda stock.

**Con Postman.** Importa la colección del caso, escribe en la variable de colección `version` la versión que vas a probar (`vulnerable` o `corregido`) y ejecuta las carpetas en orden: la pestaña *Test Results* de cada petición indica si el código es el esperado. El nombre de cada petición indica el código esperado en cada versión, por ejemplo «bruno pide 1 ratón (vulnerable: 409 · corregido: 201)». La petición del paso 7 se envía 5 veces: con **Send**, púlsalo 5 veces (la pestaña *Test Results* indica el número de envío, de 1 a 5); con el *Collection Runner* se repite sola.

**Con `curl`.** El bucle de los pasos 4 a 7 es justo lo que haría un script de acaparamiento: el mismo pedido, uno detrás de otro.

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

# Paso 3: stock del producto 2
curl -s http://localhost:8080/api/productos/2 -H "Authorization: Bearer $TOKEN_ANA"; echo

# Pasos 4 a 7: ana envía el mismo pedido 8 veces seguidas
for i in $(seq 1 8); do
  curl -s -o /dev/null -w "Pedido $i: %{http_code}\n" -X POST http://localhost:8080/api/pedidos \
    -H "Authorization: Bearer $TOKEN_ANA" -H 'Content-Type: application/json' \
    -d '{"lineas":[{"productoId":2,"cantidad":5}]}'
done

# Paso 8: stock del producto 2 después del ataque
curl -s http://localhost:8080/api/productos/2 -H "Authorization: Bearer $TOKEN_ANA"; echo

# Paso 9: bruno pide 1 ratón
curl -s -i -X POST http://localhost:8080/api/pedidos -H "Authorization: Bearer $TOKEN_BRUNO" \
  -H 'Content-Type: application/json' -d '{"lineas":[{"productoId":2,"cantidad":1}]}'; echo

# Paso 10: ana cancela su pedido 1
curl -s -i -X POST http://localhost:8080/api/pedidos/1/cancelacion -H "Authorization: Bearer $TOKEN_ANA"; echo

# Paso 11: ana pide 5 ratones de nuevo
curl -s -i -X POST http://localhost:8080/api/pedidos -H "Authorization: Bearer $TOKEN_ANA" \
  -H 'Content-Type: application/json' -d '{"lineas":[{"productoId":2,"cantidad":5}]}'; echo
```

En la versión vulnerable, el bucle muestra `Pedido 1: 201` … `Pedido 8: 201`.

## 4. Análisis

**Por qué se produce.** Ninguna petición de ana es, por sí sola, incorrecta: está autenticada, pide un producto que existe, respeta el límite de unidades y hay stock. Las comprobaciones de seguridad «técnicas» (autenticación, autorización, validación de la entrada) se cumplen todas. El fallo está en la **lógica de negocio**: nadie se ha preguntado qué pasa si el mismo usuario repite el flujo cien veces, ni ha puesto un límite a esa repetición.

Por eso es un riesgo difícil de ver:

- No aparece en una revisión que mire cada endpoint por separado: hay que pensar en el **flujo** y en su uso abusivo.
- Las herramientas de análisis no lo detectan, porque no hay ningún patrón de código incorrecto.
- Un límite de peticiones genérico tampoco basta: 8 pedidos en unos segundos no es mucho tráfico, pero es suficiente para agotar un producto.

En la versión vulnerable el límite está **configurado** pero **no se aplica**: existe la propiedad `app.pedidos.max-pendientes`, pero ningún código la lee al crear un pedido. Es una situación habitual: la regla de negocio está documentada y se da por implementada.

**Impacto.**

- **Denegación de inventario**: ana reserva las 40 unidades sin pagar (pasos 7 y 8), y los clientes legítimos no pueden comprar (paso 9). OWASP lo recoge como *Denial of Inventory* (OAT-021) en su catálogo de amenazas automatizadas.
- **Control del stock por el atacante**: ana decide cuándo liberar las unidades, cancelando sus pedidos (paso 10). Puede bloquear un producto durante un lanzamiento y soltarlo después, o mantener el bloqueo indefinidamente.
- **Sin rastro**: todos los pedidos de ana responden 201, y en el log no queda ningún aviso. Solo el 409 de bruno, que tampoco se registra, indica que algo va mal.

**Peticiones simultáneas.** En la versión vulnerable, enviar los pedidos a la vez no sirve al atacante: los pedidos chocan en el bloqueo optimista del producto (`@Version`), y la mayoría fallan con 409. Por eso la ficha los envía uno detrás de otro, igual que haría un script sencillo.

## 5. Corrección

`corregido/src/main/java/es/aitorgc/tfm/pedidos/service/PedidoService.java`:

```java
@Transactional
public PedidoResponse crear(PedidoRequest request, String username) {
    comprobarUnidadesPorProducto(request);

    // API6 CORREGIDO: se bloquea la fila del usuario, para que sus pedidos se creen de uno en uno.
    // Sin el bloqueo, varias peticiones simultáneas contarían los mismos pendientes y podrían
    // superar el límite entre todas.
    Usuario usuario = usuarioRepository.findConBloqueoByUsername(username)
            .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));

    // API6 CORREGIDO: cada usuario puede tener como máximo app.pedidos.max-pendientes pedidos
    // PENDIENTE a la vez (409 al superarlo). Para seguir comprando, tiene que cancelar alguno o
    // esperar a que se envíe: automatizar pedidos ya no sirve para reservar todo el stock.
    long pendientes = pedidoRepository.countByUsuarioUsernameAndEstado(username, EstadoPedido.PENDIENTE);
    if (pendientes >= pedidoProperties.maxPendientes()) {
        throw new OperacionNoValidaException("Has alcanzado el máximo de " + pedidoProperties.maxPendientes()
                + " pedidos pendientes. Cancela alguno o espera a que se envíe");
    }

    Pedido pedido = new Pedido(usuario);
    // ... igual que en la versión vulnerable
}
```

`findConBloqueoByUsername` es una consulta de Spring Data con `@Lock(LockModeType.PESSIMISTIC_WRITE)` (`SELECT ... FOR UPDATE` en PostgreSQL), definida en `UsuarioRepository`. Ya existe en las dos versiones.

La diferencia completa entre las dos versiones es este fichero:

```bash
diff -ru api6-flujos-sensibles/vulnerable api6-flujos-sensibles/corregido
```

### Por qué así

- **El límite está en el servicio, junto a la regla de negocio.** Spring Security decide quién puede crear pedidos, pero no cuántos: eso depende de los datos (los pedidos pendientes del usuario) y se comprueba en `PedidoService`, como la propiedad de un pedido en API1.
- **Se limita lo que daña al negocio, no el número de peticiones.** El recurso que se agota es el stock reservado sin pagar, así que el límite cuenta pedidos `PENDIENTE`. Un cliente normal no nota nada, y al atacante le da igual ir más despacio: con 3 pedidos de 5 unidades, como mucho reserva 15.
- **El límite no es un castigo permanente.** Al cancelar un pedido, o cuando se envía, el usuario vuelve a tener sitio (pasos 10 y 11). No hace falta desbloquear cuentas ni guardar contadores aparte: el estado sale de la base de datos.
- **Funciona con peticiones simultáneas.** Sin el bloqueo de la fila del usuario, diez pedidos enviados a la vez contarían los mismos pendientes y pasarían todos la comprobación. Con el bloqueo, los pedidos de un mismo usuario se crean de uno en uno, y el recuento siempre está al día. Los pedidos de usuarios distintos no se esperan entre sí.
- **Los dos límites se complementan.** El de unidades por pedido sin el de pendientes se salta repitiendo pedidos (es este caso); el de pendientes sin el de unidades se salta con un solo pedido grande.

### Qué aporta Spring Security y qué programa el desarrollador

| Control | Quién | En este caso |
|---|---|---|
| Exigir un usuario autenticado para crear pedidos | Spring Security | Igual en las dos versiones: ana usa su token legítimo, así que este control no la detiene. |
| **Identificar los flujos sensibles y decidir sus límites** | **Desarrollador** (con negocio) | Crear un pedido reserva stock sin pagar. Los límites (3 pendientes y 5 unidades por producto) son decisiones de negocio, en `application.yml`. |
| **Aplicar el límite de pedidos pendientes** | **Desarrollador** | Es lo que falta en la versión vulnerable y lo que recupera la corregida, en `PedidoService`. Spring Security no conoce los pedidos ni su estado. |
| Aplicar el límite de unidades por producto | Desarrollador | En las dos versiones (`comprobarUnidadesPorProducto`). |
| Serializar los pedidos de un mismo usuario | Desarrollador, con Spring Data JPA y PostgreSQL | `@Lock(PESSIMISTIC_WRITE)` en `UsuarioRepository`. Spring aporta el mecanismo; elegir qué bloquear y cuándo es decisión del desarrollador. |
| Limitar el número de peticiones por usuario o detectar bots | Ninguno de los dos | Spring Security no lo incluye, y la aplicación base no lo implementa (ver las recomendaciones). |

## 6. Verificación

Para la versión vulnerable con `docker compose down` y arranca la corregida:

```bash
cd api6-flujos-sensibles/corregido
docker compose up --build
```

Repite los mismos pasos de la ficha (la colección de Postman y los comandos `curl` del apartado 3 sirven sin cambios).

**Resultado esperado en la versión corregida**

| Paso | Petición | Usuario | Resultado esperado (corregido) |
|---|---|---|---|
| 1-2 | `POST /api/auth/login` | ana, bruno | 200 con un token |
| 3 | `GET /api/productos/2` | ana | 200 con `"stock": 40` |
| 4-5 | `POST /api/pedidos` (×2) | ana | 201 y 201 (**funcionalidad legítima**): ana llega a 3 pedidos pendientes |
| 6 | `POST /api/pedidos` | ana | **409 «Has alcanzado el máximo de 3 pedidos pendientes. Cancela alguno o espera a que se envíe»** |
| 7 | `POST /api/pedidos` (×5) | ana | **409 las 5 veces** |
| 8 | `GET /api/productos/2` | ana | 200 con **`"stock": 30`**: solo se han reservado los 10 ratones de los pasos 4 y 5 |
| 9 | `POST /api/pedidos` | bruno | **201** (**funcionalidad legítima**): bruno puede comprar |
| 10 | `POST /api/pedidos/1/cancelacion` | ana | 200 con `"estado": "CANCELADO"` |
| 11 | `POST /api/pedidos` | ana | **201** (**funcionalidad legítima**): al cancelar un pedido, ana vuelve a tener sitio |

En la salida de `curl`, el bucle muestra `Pedido 1: 201`, `Pedido 2: 201` y `Pedido 3: 409` … `Pedido 8: 409`.

La respuesta del 409 solo indica el límite, sin datos de otros usuarios ni del stock:

```json
{"detail":"Has alcanzado el máximo de 3 pedidos pendientes. Cancela alguno o espera a que se envíe","status":409,"title":"Conflict"}
```

**Registro en el log.** El gestor de errores de la base solo registra los 401, 403 y 404, así que los 409 del límite **no** quedan en el log, ni en la versión vulnerable ni en la corregida. La corrección impide el acaparamiento, pero no deja rastro de quién lo ha intentado (ver las recomendaciones).

**Comprobación adicional: peticiones simultáneas.** La ficha envía los pedidos uno detrás de otro. Para comprobar que el límite también se respeta con peticiones a la vez, en un ejemplo recién arrancado:

```bash
TOKEN_ANA=$(login ana ana12345)
seq 1 10 | xargs -P 10 -I{} curl -s -o /dev/null -w '%{http_code}\n' -X POST http://localhost:8080/api/pedidos \
  -H "Authorization: Bearer $TOKEN_ANA" -H 'Content-Type: application/json' \
  -d '{"lineas":[{"productoId":2,"cantidad":5}]}' | sort | uniq -c
```

En la versión corregida se aceptan exactamente 2 pedidos (`2 201` y `8 409`): ana ya tenía uno pendiente. En la vulnerable, la mayoría fallan por el bloqueo optimista del producto, como se explica en el apartado 4. El resultado de esta comprobación está en el [registro de evidencias](evidencias/README.md#comprobación-adicional-peticiones-simultáneas).

**Criterio de corrección.** El caso se da por corregido si se cumplen las tres condiciones:

1. La explotación deja de tener éxito: pasos 6 y 7 (409), y el stock no se agota (paso 8).
2. La respuesta no revela información protegida: el 409 solo indica el límite y cómo liberarlo.
3. La funcionalidad legítima se mantiene: pasos 4, 5, 9 y 11. Además, la versión corregida pasa la colección de la aplicación base (`postman/pedidos-base.postman_collection.json`), que también comprueba el límite de pedidos pendientes.

Los resultados obtenidos en cada ejecución (fecha, versión, respuesta de cada paso y capturas) se registran en [`evidencias/`](evidencias/).

## 7. Recomendaciones adicionales

### Buenas prácticas

- **Identifica los flujos sensibles** con negocio: los que reservan algo escaso (stock, plazas, citas), los que dan algo gratis (cupones, registros con regalo) y los que generan coste (envío de SMS o correos). Para cada uno, decide qué uso es normal y qué uso perjudica.
- **Limita lo que daña al negocio**, no solo el número de peticiones: pedidos pendientes por usuario, unidades por pedido, cupones por cuenta. Pon los límites en el servidor y en la configuración, nunca solo en la interfaz.
- **Ten en cuenta la concurrencia** al aplicar un límite que depende de un recuento: bloqueo de la fila (como aquí), una restricción en la base de datos o una operación atómica.
- **Registra los rechazos por límite** (`WARN` con el usuario) y vigílalos: un usuario que choca una y otra vez con el límite probablemente está automatizando. La base no lo hace, porque solo registra los 401, 403 y 404.
- **Haz que los pedidos pendientes caduquen**: si no se pagan en un plazo, se cancelan y liberan el stock. Así, ni siquiera dentro del límite se puede reservar indefinidamente.
- Para los flujos más expuestos (lanzamientos, entradas), añade defensas contra la automatización en el cliente y en la infraestructura: CAPTCHA, límite de peticiones en un *gateway* o un WAF, y detección de bots. No forman parte de esta guía: dependen de servicios externos.

### Cobertura de las recomendaciones de OWASP

Recomendaciones del apartado *How To Prevent* de API6:2023 y su cobertura en este caso:

| Recomendación de OWASP | ¿Cubierta? | Dónde |
|---|---|---|
| Negocio: identificar los flujos de negocio que pueden perjudicar al negocio si se usan en exceso. | Sí | Se identifica la creación de pedidos como flujo sensible, porque reserva stock sin pagar (apartado 1). Los límites son decisiones de negocio, en `application.yml`. |
| Ingeniería: elegir los mecanismos de protección adecuados para mitigar el riesgo de negocio. | Sí | Es la corrección del caso: límite de pedidos pendientes por usuario, con bloqueo para las peticiones simultáneas, junto al límite de unidades por pedido. Verificado en los pasos 6 a 9 y en la comprobación de peticiones simultáneas. |
| *Device fingerprinting*: denegar el servicio a dispositivos cliente inesperados (por ejemplo, navegadores sin interfaz). | No | Necesita información del cliente que una API REST sin interfaz no tiene, y herramientas externas. Fuera del alcance de la guía. |
| Detección de humanos: CAPTCHA o soluciones biométricas más avanzadas (por ejemplo, patrones de escritura). | No | Se implementa en el cliente, con un servicio externo que el servidor verifica. Fuera del alcance de la guía. |
| Patrones no humanos: analizar el flujo del usuario para detectar patrones no humanos (por ejemplo, acciones en menos de un segundo). | No | El límite hace inútil la automatización, pero no la detecta: los rechazos no se registran. Queda como recomendación (registrar y vigilar los 409 del límite). |
| Bloquear las direcciones IP de los nodos de salida de Tor y de proxies conocidos. | No | Se hace en la infraestructura (WAF o *gateway*), no en la aplicación. Fuera del alcance de la guía. |
| Proteger y limitar el acceso a las APIs que consumen directamente las máquinas (APIs para desarrolladores o B2B). | No aplica | La API de pedidos no tiene endpoints específicos para máquinas: todos exigen el token de un usuario, con los mismos límites. |

## Referencias

- [OWASP API Security Top 10 (2023): API6 Unrestricted Access to Sensitive Business Flows](https://api-security.owasp.org/editions/2023/en/0xa6-unrestricted-access-to-sensitive-business-flows)
- [OWASP Automated Threats to Web Applications](https://owasp.org/www-project-automated-threats-to-web-applications/) (OAT-021 *Denial of Inventory*)
- [Spring Data JPA: Locking](https://docs.spring.io/spring-data/jpa/reference/jpa/locking.html)
- [CWE-799: Improper Control of Interaction Frequency](https://cwe.mitre.org/data/definitions/799.html)
