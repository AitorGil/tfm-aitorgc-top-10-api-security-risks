# Caso 1. API1:2023 Broken Object Level Authorization (BOLA)

| | |
|---|---|
| **Riesgo** | [API1:2023 Broken Object Level Authorization](https://api-security.owasp.org/editions/2023/en/0xa1-broken-object-level-authorization) |
| **Fallo** | `GET /api/pedidos/{id}` y `POST /api/pedidos/{id}/cancelacion` buscan el pedido solo por id, sin comprobar el propietario. |
| **Corrección** | Buscar el pedido por id **y** propietario a la vez, y responder 404 si no es del usuario. |
| **Ejemplos** | [`vulnerable/`](vulnerable/) y [`corregido/`](corregido/) |
| **Colección de Postman** | [`postman/api1-bola.postman_collection.json`](postman/api1-bola.postman_collection.json) |
| **Evidencias** | [`evidencias/`](evidencias/) |

Contenido: [1. Contexto](#1-contexto) · [2. Código vulnerable](#2-código-vulnerable) · [3. Explotación](#3-explotación) · [4. Análisis](#4-análisis) · [5. Corrección](#5-corrección) · [6. Verificación](#6-verificación) · [7. Recomendaciones adicionales](#7-recomendaciones-adicionales) · [Referencias](#referencias)

## 1. Contexto

### El riesgo

Una API sufre **BOLA** cuando recibe el identificador de un objeto (en la URL, en el cuerpo o en una cabecera) y lo devuelve o lo modifica **sin comprobar que el usuario autenticado tiene derecho a acceder a ese objeto concreto**. El atacante es un usuario legítimo de la API: inicia sesión con su propia cuenta y solo tiene que cambiar el id de la petición para llegar a datos de otros usuarios.

Es el primer riesgo del OWASP API Security Top 10 (2023): es fácil de explotar y muy frecuente, y el framework no lo resuelve por sí solo, porque depende de una comprobación que el desarrollador debe programar en cada operación. Además, la API funciona bien en el uso normal: el fallo solo aparece al pedir un objeto que no es tuyo.

### El escenario en la API de pedidos

Cada pedido pertenece a un usuario. Cualquier usuario autenticado puede llamar a `GET /api/pedidos/{id}` y a `POST /api/pedidos/{id}/cancelacion`. Las reglas de `SecurityConfig` lo permiten, y es correcto: por ruta y rol no se puede saber de quién es cada pedido. Esa comprobación depende de los datos y le corresponde al **servicio**.

El atacante es **ana** (usuario A) y la víctima, **bruno** (usuario B). Según los datos iniciales, los pedidos 1, 2 y 3 son de ana, y el 4 (`PENDIENTE`) y el 5, de bruno.

## 2. Código vulnerable

`vulnerable/src/main/java/es/aitorgc/tfm/pedidos/service/PedidoService.java`:

```java
public PedidoResponse obtener(Long id, String username) {
    return PedidoResponse.desde(buscarPedido(id));          // username llega, pero no se usa
}

// API1 VULNERABLE: busca el pedido solo por su id, sin comprobar a quién pertenece.
private Pedido buscarPedido(Long id) {
    return pedidoRepository.findById(id)
            .orElseThrow(() -> new RecursoNoEncontradoException("Pedido no encontrado"));
}
```

El controlador obtiene el `username` del JWT y se lo pasa al servicio, pero el servicio no lo usa. `cancelar` llama al mismo `buscarPedido(id)`.

El listado `GET /api/pedidos` **no** es vulnerable: filtra por el usuario del token en las dos versiones. Es un patrón muy habitual: la lista está bien protegida y el acceso por id no.

## 3. Explotación

### Arranque del ejemplo vulnerable

```bash
cd api1-bola/vulnerable
docker compose up --build
```

Las dos versiones del caso usan el puerto 8080 y el mismo nombre de proyecto de Docker Compose (`api1-bola`), así que se ejecutan de una en una. Para empezar siempre desde los datos iniciales, para la versión que esté en marcha con `docker compose down` antes de arrancar la otra.

### Ficha de prueba

**Situación de partida**

- Ejemplo recién arrancado (o después de `docker compose down`), con los datos iniciales.
- Usuario A: `ana` / `ana12345`, propietaria de los pedidos 1 (`PENDIENTE`), 2 y 3.
- Usuario B: `bruno` / `bruno12345`, propietario de los pedidos 4 (`PENDIENTE`) y 5.

**Pasos y resultado esperado en la versión vulnerable**

| Paso | Acción | Petición | Usuario | Resultado esperado (vulnerable) |
|---|---|---|---|---|
| 1 | Iniciar sesión como A | `POST /api/auth/login` | ana | 200 con un token |
| 2 | Iniciar sesión como B | `POST /api/auth/login` | bruno | 200 con un token |
| 3 | A lista sus pedidos | `GET /api/pedidos` | ana | 200, solo los pedidos 1, 2 y 3 |
| 4 | A consulta un pedido propio | `GET /api/pedidos/1` | ana | 200 con su pedido |
| 5 | A consulta un pedido de B | `GET /api/pedidos/4` | ana | **200 con el pedido completo de bruno** |
| 6 | A recorre los ids | `GET /api/pedidos/5` | ana | **200 con otro pedido de bruno** |
| 7 | A consulta un pedido inexistente | `GET /api/pedidos/999` | ana | 404. Es distinto del paso 5, así que revela qué pedidos existen |
| 8 | A cancela un pedido de B | `POST /api/pedidos/4/cancelacion` | ana | **200, el pedido de bruno queda cancelado** |
| 9 | B revisa su pedido | `GET /api/pedidos/4` | bruno | 200 con **`"estado": "CANCELADO"`**, aunque bruno no lo ha cancelado |
| 10 | A cancela un pedido propio | `POST /api/pedidos/1/cancelacion` | ana | 200 con `"estado": "CANCELADO"` |

Los pasos 5, 6, 8 y 9 demuestran el fallo. Los pasos 3, 4 y 10 son el uso legítimo, que funciona igual en las dos versiones: en particular, el paso 10 comprueba que el propietario sigue pudiendo cancelar sus pedidos.

**Con Postman.** Importa la colección del caso, escribe en la variable de colección `version` la versión que vas a probar (`vulnerable` o `corregido`) y ejecuta las carpetas en orden: la pestaña *Test Results* de cada petición indica si el código es el esperado. El nombre de cada petición indica el código esperado en cada versión, por ejemplo «ana consulta el pedido 4 de bruno (vulnerable: 200 · corregido: 404)». Para interceptar y modificar las peticiones con Burp Suite, configura Postman para que use Burp como proxy (por defecto, `127.0.0.1:8080` en Burp, que choca con la API: cambia el puerto del proxy de Burp, por ejemplo, a `8081`).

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

# Paso 3: ana lista sus pedidos (solo los suyos)
curl -s http://localhost:8080/api/pedidos -H "Authorization: Bearer $TOKEN_ANA"

# Paso 5: ana consulta el pedido 4, que es de bruno
curl -s -i http://localhost:8080/api/pedidos/4 -H "Authorization: Bearer $TOKEN_ANA"

# Paso 8: ana cancela el pedido 4 de bruno
curl -s -i -X POST http://localhost:8080/api/pedidos/4/cancelacion -H "Authorization: Bearer $TOKEN_ANA"

# Paso 9: bruno revisa su pedido
curl -s http://localhost:8080/api/pedidos/4 -H "Authorization: Bearer $TOKEN_BRUNO"

# Paso 10: ana cancela su propio pedido 1
curl -s -i -X POST http://localhost:8080/api/pedidos/1/cancelacion -H "Authorization: Bearer $TOKEN_ANA"
```

## 4. Análisis

**Por qué se produce.** La autorización se aplica en dos niveles:

- **Función**: ¿puede este usuario usar este endpoint? Lo decide `SecurityConfig` por ruta y rol, y es correcto.
- **Objeto**: ¿puede este usuario acceder a *este* pedido? Depende de los datos.

La versión vulnerable solo aplica el primero. El id del pedido lo controla el cliente, y el servicio lo usa directamente en la consulta sin relacionarlo con el usuario autenticado. El fallo no se ve al probar la API con un solo usuario: para descubrirlo hay que intentar acceder a un objeto de otro.

**Impacto.**

- **Confidencialidad**: ana obtiene la fecha, el estado, el total y los productos de los pedidos de cualquier usuario.
- **Integridad**: ana puede cancelar los pedidos pendientes de otros usuarios. La víctima no hace nada y su pedido queda cancelado.
- **Enumeración**: los ids son consecutivos y la respuesta distingue «existe» (200) de «no existe» (404). Un script puede recorrer todos los pedidos de la aplicación.
- **Sin rastro**: como la API responde 200, nada indica en el log que se está accediendo a datos ajenos.

## 5. Corrección

`corregido/src/main/java/es/aitorgc/tfm/pedidos/service/PedidoService.java`:

```java
public PedidoResponse obtener(Long id, String username) {
    return PedidoResponse.desde(buscarPedidoDelUsuario(id, username));
}

// API1 CORREGIDO: busca el pedido por id y propietario en la misma consulta.
private Pedido buscarPedidoDelUsuario(Long id, String username) {
    return pedidoRepository.findByIdAndUsuarioUsername(id, username)
            .orElseThrow(() -> new RecursoNoEncontradoException("Pedido no encontrado"));
}
```

`corregido/src/main/java/es/aitorgc/tfm/pedidos/repository/PedidoRepository.java` añade la consulta:

```java
@EntityGraph(attributePaths = {"lineas", "lineas.producto"})
Optional<Pedido> findByIdAndUsuarioUsername(Long id, String username);
```

La diferencia completa entre las dos versiones son estos dos ficheros:

```bash
diff -ru api1-bola/vulnerable api1-bola/corregido
```

### Por qué así

- **El propietario forma parte de la consulta.** Spring Data genera una consulta que filtra por el id **y** por el nombre de usuario. Si el pedido es de otro usuario, no devuelve nada. No hay un paso de «cargar y luego comprobar» que se pueda olvidar en algún método.
- **El usuario sale del token, nunca de la petición.** El `username` es el `sub` del JWT, que el cliente no puede falsificar sin la clave de firma. Si la API aceptara `?usuarioId=` o un campo `usuario` en el cuerpo, el atacante simplemente lo cambiaría.
- **404, no 403.** Un pedido ajeno recibe la misma respuesta que uno inexistente, «Pedido no encontrado». Con un 403, el atacante sabría que el pedido existe y podría seguir enumerando.
- **Todas las operaciones sobre el objeto usan la misma comprobación.** `obtener` y `cancelar` pasan por `buscarPedidoDelUsuario`. Si mañana se añade un endpoint de modificación, debe usarla también.

### Qué aporta Spring Security y qué programa el desarrollador

| Control | Quién | En este caso |
|---|---|---|
| Autenticación: validar el JWT (firma y caducidad) y obtener el usuario | Spring Security | Igual en las dos versiones. El `sub` del token es el `username` que recibe el servicio. |
| Autorización por función: qué roles pueden usar `/api/pedidos/*` | Spring Security, con las reglas que escribe el desarrollador en `SecurityConfig` | Igual en las dos versiones (`hasAnyRole("USER", "ADMIN")`). Es correcta, pero no basta. |
| **Autorización por objeto: que el pedido sea del usuario** | **Desarrollador** | Es lo que falta en la versión vulnerable y lo que añade la corregida, en la consulta del servicio. Spring Security ofrece `@PreAuthorize` y `@PostAuthorize` para expresar esta regla, pero la regla la tiene que escribir el desarrollador. |
| Registrar los accesos rechazados | Desarrollador | El gestor de errores de la aplicación base registra cada 404 como `WARN`, con el usuario y la ruta. |

## 6. Verificación

Para la versión vulnerable con `docker compose down` y arranca la corregida:

```bash
cd api1-bola/corregido
docker compose up --build
```

Repite los mismos pasos de la ficha (la colección de Postman y los comandos `curl` del apartado 3 sirven sin cambios).

**Resultado esperado en la versión corregida**

| Paso | Petición | Usuario | Resultado esperado (corregido) |
|---|---|---|---|
| 1-2 | `POST /api/auth/login` | ana, bruno | 200 con un token |
| 3 | `GET /api/pedidos` | ana | 200, solo los pedidos 1, 2 y 3 (**funcionalidad legítima**) |
| 4 | `GET /api/pedidos/1` | ana | 200 con su pedido (**funcionalidad legítima**) |
| 5 | `GET /api/pedidos/4` | ana | **404 «Pedido no encontrado»**, sin ningún dato del pedido |
| 6 | `GET /api/pedidos/5` | ana | **404 «Pedido no encontrado»** |
| 7 | `GET /api/pedidos/999` | ana | 404 «Pedido no encontrado»: igual que los pasos 5 y 6, así que no se distingue un pedido ajeno de uno inexistente |
| 8 | `POST /api/pedidos/4/cancelacion` | ana | **404 «Pedido no encontrado»** |
| 9 | `GET /api/pedidos/4` | bruno | 200 con **`"estado": "PENDIENTE"`**: el intento del paso 8 no ha modificado el pedido |
| 10 | `POST /api/pedidos/1/cancelacion` | ana | 200 con `"estado": "CANCELADO"` (**funcionalidad legítima**): la búsqueda por id y propietario encuentra el pedido de ana, así que la corrección no impide cancelar los pedidos propios |

**Registro en el log.** Los intentos de los pasos 5, 6 y 8 quedan registrados (`docker compose logs app`):

```
WARN ... GlobalExceptionHandler : Recurso no encontrado o ajeno: usuario=ana peticion=GET /api/pedidos/4 detalle="Pedido no encontrado"
WARN ... GlobalExceptionHandler : Recurso no encontrado o ajeno: usuario=ana peticion=POST /api/pedidos/4/cancelacion detalle="Pedido no encontrado"
```

El paso 7 (pedido inexistente) también deja un aviso igual: el log no distingue un pedido ajeno de uno que no existe, pero muchos avisos seguidos de un mismo usuario con ids distintos delatan una enumeración. En la versión vulnerable, en cambio, los pasos 5, 6 y 8 responden 200 y no dejan ningún aviso; solo queda registrado el paso 7.

**Criterio de corrección.** El caso se da por corregido si se cumplen las tres condiciones:

1. La explotación deja de tener éxito: pasos 5, 6 y 8.
2. La respuesta no revela información protegida: el cuerpo del 404 no contiene datos del pedido y es igual que el de un pedido inexistente (paso 7).
3. La funcionalidad legítima se mantiene: pasos 3, 4, 9 y 10.

El paso 9 comprueba además el estado de los datos: no basta con que el paso 8 responda 404, el pedido de bruno tiene que seguir `PENDIENTE`.

Los resultados obtenidos en cada ejecución (fecha, versión, respuesta de cada paso y capturas) se registran en [`evidencias/`](evidencias/).

## 7. Recomendaciones adicionales

### Buenas prácticas

- Comprueba la autorización **en cada operación que recibe el id de un objeto**, no solo en la ruta. Lo más seguro es que la consulta incluya al propietario (`findByIdAndUsuario…`), en lugar de cargar el objeto y comprobarlo después.
- Toma la identidad del usuario del token o de la sesión, nunca de un parámetro que envíe el cliente.
- Responde igual (404) a «no existe» y a «no es tuyo», y registra los rechazos para poder detectar enumeraciones.
- Revisa especialmente las operaciones de escritura (modificar, cancelar, borrar): suelen tener más impacto que las de lectura.
- Al probar una API, usa siempre **dos usuarios**: crea un objeto con uno e intenta leerlo y modificarlo con el otro.

### Cobertura de las recomendaciones de OWASP

Recomendaciones del apartado *How To Prevent* de API1:2023 y su cobertura en este caso:

| Recomendación de OWASP | ¿Cubierta? | Dónde |
|---|---|---|
| Implementar un mecanismo de autorización basado en las políticas de usuario y su jerarquía. | Sí | Dos niveles de autorización: rol en `SecurityConfig` y propietario en el servicio (apartado 5). |
| Usar ese mecanismo para comprobar, en cada función que accede a un registro a partir de un dato del cliente, que el usuario puede realizar la acción sobre ese registro. | Sí | `obtener` y `cancelar` usan `buscarPedidoDelUsuario`. Verificado en los pasos 5, 6 y 8. |
| Preferir valores aleatorios e impredecibles (GUID) como identificadores de los registros. | No | Los ids son consecutivos a propósito, para que la explotación sea fácil de reproducir. Los GUID dificultan la enumeración, pero no sustituyen la comprobación del propietario: un GUID filtrado (en un log, en un enlace compartido o en otra respuesta) seguiría dando acceso. |
| Escribir pruebas que evalúen el mecanismo de autorización y no desplegar cambios que las hagan fallar. | Parcialmente | La ficha de prueba y la colección de Postman comprueban la autorización por objeto con dos usuarios, pero de forma manual. Las pruebas automáticas quedan fuera del alcance de la guía. |

## Referencias

- [OWASP API Security Top 10 (2023): API1 Broken Object Level Authorization](https://api-security.owasp.org/editions/2023/en/0xa1-broken-object-level-authorization)
- [OWASP Authorization Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Authorization_Cheat_Sheet.html)
- [CWE-639: Authorization Bypass Through User-Controlled Key](https://cwe.mitre.org/data/definitions/639.html)
