# Caso 5. API5:2023 Broken Function Level Authorization (BFLA)

| | |
|---|---|
| **Riesgo** | [API5:2023 Broken Function Level Authorization](https://api-security.owasp.org/editions/2023/en/0xa5-broken-function-level-authorization) |
| **Fallo** | En `SecurityConfig` faltan las reglas de rol de las funciones de administración (`GET /api/admin/usuarios` y `POST`, `PUT` y `DELETE` de `/api/productos`), y cualquier ruta no prevista solo exige estar autenticado (`anyRequest().authenticated()`). |
| **Corrección** | Volver a las reglas por rol (`hasRole("ADMIN")`) y a la denegación por defecto (`anyRequest().denyAll()`). |
| **Ejemplos** | [`vulnerable/`](vulnerable/) y [`corregido/`](corregido/) |
| **Colección de Postman** | [`postman/api5-bfla.postman_collection.json`](postman/api5-bfla.postman_collection.json) |
| **Evidencias** | [`evidencias/`](evidencias/) |

Contenido: [1. Contexto](#1-contexto) · [2. Código vulnerable](#2-código-vulnerable) · [3. Explotación](#3-explotación) · [4. Análisis](#4-análisis) · [5. Corrección](#5-corrección) · [6. Verificación](#6-verificación) · [7. Recomendaciones adicionales](#7-recomendaciones-adicionales) · [Referencias](#referencias)

## 1. Contexto

### El riesgo

En API1 el usuario accedía a un **objeto** ajeno con una función que sí podía usar. En API5 el usuario usa una **función** que no le corresponde: un usuario normal llama a los endpoints de administración, o cambia el método HTTP de una petición permitida (de `GET` a `DELETE`) para hacer una operación reservada a otro rol.

OWASP lo califica de fácil de explotar y de detectar, y de impacto grave. Los endpoints de administración suelen ser fáciles de adivinar (`/api/admin/...`, o el mismo recurso con otro método), y la API no necesita ningún dato especial para atacarlos: basta con un token de usuario normal.

### El escenario en la API de pedidos

La API tiene dos roles:

- **USER**: consulta el catálogo, gestiona sus pedidos y su perfil.
- **ADMIN**: además, da de alta, modifica y elimina productos (`POST`, `PUT` y `DELETE` de `/api/productos`) y lista todos los usuarios (`GET /api/admin/usuarios`).

Las reglas que deciden qué rol puede usar cada función están en `SecurityConfig`. A diferencia de API1, aquí la comprobación no depende de los datos: basta con la ruta, el método y el rol del token, y la hace Spring Security antes de llegar al controlador.

La atacante es **ana** (usuario A, rol USER), con su token legítimo. **admin** es el administrador.

## 2. Código vulnerable

`vulnerable/src/main/java/es/aitorgc/tfm/pedidos/config/SecurityConfig.java`:

```java
.authorizeHttpRequests(auth -> auth
        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

        // Rutas públicas
        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()

        // Productos: consulta para cualquier usuario
        .requestMatchers(HttpMethod.GET, "/api/productos", "/api/productos/*").hasAnyRole(USER, ADMIN)

        // Pedidos y perfil propio (sin cambios)
        ...

        // API5 VULNERABLE: faltan las reglas de las funciones de administración (altas, cambios y
        // bajas de productos, y /api/admin/usuarios), y todo lo que no aparece arriba solo exige estar
        // autenticado. Nadie comprueba el rol: cualquier USER puede usar esas funciones.
        .anyRequest().authenticated())
```

Las reglas que están escritas son correctas. El fallo está en las que **faltan** y en la última línea: `anyRequest()` recoge todas las peticiones que no coinciden con ninguna regla anterior, y con `authenticated()` las deja pasar si el usuario ha iniciado sesión, tenga el rol que tenga.

Los controladores y los servicios son iguales que en la base y no comprueban el rol: confían en que lo haga `SecurityConfig`.

## 3. Explotación

### Arranque del ejemplo vulnerable

```bash
cd api5-bfla/vulnerable
docker compose up --build
```

Las dos versiones del caso usan el puerto 8080 y el mismo nombre de proyecto de Docker Compose (`api5-bfla`), así que se ejecutan de una en una. Para empezar siempre desde los datos iniciales, para la versión que esté en marcha con `docker compose down` antes de arrancar la otra. Es importante en este caso: la explotación cambia el precio de un producto.

### Ficha de prueba

**Situación de partida**

- Ejemplo recién arrancado (o después de `docker compose down`), con los datos iniciales.
- Usuario A: `ana` / `ana12345`, rol USER.
- Administrador: `admin` / `admin12345`, rol ADMIN.
- El producto 1 (Teclado mecánico) cuesta 79,90.

**Pasos y resultado esperado en la versión vulnerable**

| Paso | Acción | Petición | Usuario | Resultado esperado (vulnerable) |
|---|---|---|---|---|
| 1 | Iniciar sesión como A | `POST /api/auth/login` | ana | 200 con un token (rol USER) |
| 2 | Iniciar sesión como administrador | `POST /api/auth/login` | admin | 200 con un token (rol ADMIN) |
| 3 | A consulta el catálogo | `GET /api/productos` | ana | 200 con los productos |
| 4 | El administrador lista los usuarios | `GET /api/admin/usuarios` | admin | 200 con todos los usuarios |
| 5 | A lista los usuarios | `GET /api/admin/usuarios` | ana | **200 con todos los usuarios** (nombre, email y rol) |
| 6 | A crea un producto | `POST /api/productos` | ana | **201 con el producto creado** |
| 7 | A pone el producto 1 a 0,01 | `PUT /api/productos/1` | ana | **200 con `"precio": 0.01`** |
| 8 | A elimina el producto que ha creado | `DELETE /api/productos/{id}` | ana | **204** |
| 9 | A prueba una ruta no prevista | `GET /api/admin/estadisticas` | ana | 404 «Recurso no encontrado»: la petición llega hasta la aplicación |
| 10 | A consulta el producto 1 | `GET /api/productos/1` | ana | 200 con **`"precio": 0.01`**: el cambio se ha guardado |

Los pasos 5 a 8 demuestran el fallo, y el paso 10, su impacto. El paso 9 muestra que falta la denegación por defecto: no hay nada que explotar en esa ruta, pero la petición no debería pasar del filtro de seguridad. Los pasos 3 y 4 son el uso legítimo, que funciona igual en las dos versiones.

Los pasos 3 y 7 usan la misma ruta (`/api/productos/...`) con distinto método: `GET` está permitido a cualquier usuario y `PUT` no tiene regla. Es uno de los patrones que señala OWASP: cambiar el método de una petición permitida para hacer una operación reservada.

**Con Postman.** Importa la colección del caso, escribe en la variable de colección `version` la versión que vas a probar (`vulnerable` o `corregido`) y ejecuta las carpetas en orden: la pestaña *Test Results* de cada petición indica si el código es el esperado. El nombre de cada petición indica el código esperado en cada versión, por ejemplo «ana crea un producto (vulnerable: 201 · corregido: 403)». La petición del paso 6 guarda el id del producto creado para eliminarlo en el paso 8. Con Burp Suite, basta con interceptar una petición de ana a `/api/productos/1` y cambiar el método y el cuerpo (cambia el puerto del proxy de Burp, por ejemplo, a `8081`, para que no choque con la API).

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

# Paso 5: ana lista los usuarios
curl -s -i http://localhost:8080/api/admin/usuarios -H "Authorization: Bearer $TOKEN_ANA"

# Paso 6: ana crea un producto
curl -s -i -X POST http://localhost:8080/api/productos -H "Authorization: Bearer $TOKEN_ANA" \
  -H 'Content-Type: application/json' \
  -d '{"nombre":"Producto de ana","descripcion":"Creado por un usuario sin rol ADMIN","precio":1.00,"stock":10}'

# Paso 7: ana pone el producto 1 a 0,01
curl -s -i -X PUT http://localhost:8080/api/productos/1 -H "Authorization: Bearer $TOKEN_ANA" \
  -H 'Content-Type: application/json' \
  -d '{"nombre":"Teclado mecánico","descripcion":"Teclado mecánico con interruptores marrones","precio":0.01,"stock":25}'

# Paso 8: ana elimina el producto creado en el paso 6 (el 9, en un ejemplo recién arrancado)
curl -s -i -X DELETE http://localhost:8080/api/productos/9 -H "Authorization: Bearer $TOKEN_ANA"

# Paso 9: ruta no prevista
curl -s -i http://localhost:8080/api/admin/estadisticas -H "Authorization: Bearer $TOKEN_ANA"
```

## 4. Análisis

**Por qué se produce.** La autorización por función depende de una lista de reglas, y la lista está incompleta. Cuando falta una regla, el resultado lo decide la regla final (`anyRequest()`), y en la versión vulnerable esa regla es permisiva: «si has iniciado sesión, adelante». Es un fallo de omisión, difícil de ver en una revisión: el código que hay es correcto, y lo que falla es lo que no está.

Las causas habituales son:

- Un endpoint nuevo que se añade al controlador y se olvida en `SecurityConfig`.
- Reglas escritas por ruta sin tener en cuenta el método: proteger `GET /api/productos/*` no protege `PUT` ni `DELETE` de la misma ruta.
- Confiar en que el cliente no conoce las rutas de administración porque la interfaz no las muestra. El cliente puede adivinarlas, o verlas en el código de la aplicación web o móvil.

**Impacto.**

- **Exposición de datos**: ana obtiene la lista de todos los usuarios, con su nombre, su email y su rol (paso 5).
- **Manipulación del catálogo**: ana crea, modifica y elimina productos (pasos 6 a 8). Con el precio a 0,01 (paso 10), cualquier usuario puede comprar el producto casi gratis.
- **Superficie desconocida**: sin denegación por defecto, cualquier endpoint que se añada en el futuro queda abierto a todos los usuarios autenticados hasta que alguien escriba su regla (paso 9).
- **Sin rastro**: las peticiones de los pasos 5 a 8 responden 2xx, y en el log no queda ningún aviso de que un usuario normal ha usado funciones de administración.

## 5. Corrección

`corregido/src/main/java/es/aitorgc/tfm/pedidos/config/SecurityConfig.java`:

```java
// Productos: consulta para cualquier usuario; altas, cambios y bajas solo ADMIN
.requestMatchers(HttpMethod.GET, "/api/productos", "/api/productos/*").hasAnyRole(USER, ADMIN)
// API5 CORREGIDO: las funciones de administración exigen el rol ADMIN
.requestMatchers(HttpMethod.POST, "/api/productos").hasRole(ADMIN)
.requestMatchers(HttpMethod.PUT, "/api/productos/*").hasRole(ADMIN)
.requestMatchers(HttpMethod.DELETE, "/api/productos/*").hasRole(ADMIN)

// Pedidos y perfil propio (sin cambios)
...

// Administración
.requestMatchers(HttpMethod.GET, "/api/admin/usuarios").hasRole(ADMIN)

// API5 CORREGIDO: denegación por defecto. Una ruta que no aparece arriba se rechaza (403),
// aunque el usuario esté autenticado: si se olvida la regla de un endpoint nuevo, queda cerrado.
.anyRequest().denyAll())
```

La diferencia completa entre las dos versiones es este fichero:

```bash
diff -ru api5-bfla/vulnerable api5-bfla/corregido
```

### Por qué así

- **Cada función tiene su regla, con su método.** Las reglas indican la ruta **y** el método HTTP. Así, `GET /api/productos/*` puede ser para todos mientras `PUT` y `DELETE` de la misma ruta son solo para ADMIN.
- **Denegación por defecto.** `anyRequest().denyAll()` convierte el olvido de una regla en un 403, en lugar de en un acceso abierto. Es la primera recomendación de OWASP para este riesgo: denegar todo y conceder de forma explícita.
- **La autorización está en un único sitio.** Todas las reglas de función están en `SecurityConfig`, donde se pueden revisar de una vez. Los controladores no repiten la comprobación.
- **Se rechaza antes de llegar al controlador.** El filtro de Spring Security responde 403 sin ejecutar el código de la función, y el gestor de errores de la base registra el intento.

### Qué aporta Spring Security y qué programa el desarrollador

| Control | Quién | En este caso |
|---|---|---|
| Obtener el rol del usuario a partir del token | Spring Security, con el conversor que configura el desarrollador | Igual en las dos versiones: el claim `rol` se convierte en `ROLE_USER` o `ROLE_ADMIN`. |
| Aplicar las reglas a cada petición y responder 403 | Spring Security | Igual en las dos versiones: el mecanismo funciona, pero solo aplica las reglas que existen. |
| **Escribir una regla por función, con ruta, método y rol** | **Desarrollador** | Es lo que falta en la versión vulnerable y lo que recupera la corregida. Spring Security no sabe qué funciones son de administración. |
| **Elegir la regla por defecto** | **Desarrollador** | `authenticated()` en la vulnerable y `denyAll()` en la corregida. Spring Security permite cualquiera de las dos. |
| Registrar los accesos denegados | Desarrollador | El gestor de errores de la base registra cada 403 como `WARN`, con el usuario y la ruta. |

## 6. Verificación

Para la versión vulnerable con `docker compose down` y arranca la corregida:

```bash
cd api5-bfla/corregido
docker compose up --build
```

Repite los mismos pasos de la ficha (la colección de Postman y los comandos `curl` del apartado 3 sirven sin cambios).

**Resultado esperado en la versión corregida**

| Paso | Petición | Usuario | Resultado esperado (corregido) |
|---|---|---|---|
| 1-2 | `POST /api/auth/login` | ana, admin | 200 con un token |
| 3 | `GET /api/productos` | ana | 200 (**funcionalidad legítima**) |
| 4 | `GET /api/admin/usuarios` | admin | 200 (**funcionalidad legítima**: el administrador sigue usando sus funciones) |
| 5 | `GET /api/admin/usuarios` | ana | **403 «No tienes permiso para esta operación»** |
| 6 | `POST /api/productos` | ana | **403** |
| 7 | `PUT /api/productos/1` | ana | **403** |
| 8 | `DELETE /api/productos/{id}` | ana | **403** |
| 9 | `GET /api/admin/estadisticas` | ana | **403**: la denegación por defecto la rechaza antes de llegar a la aplicación |
| 10 | `GET /api/productos/1` | ana | 200 con **`"precio": 79.90`**: el producto no ha cambiado |

Los cinco 403 tienen la misma respuesta, sin ningún dato:

```json
{"detail":"No tienes permiso para esta operación","status":403,"title":"Forbidden"}
```

**Registro en el log.** Cada intento queda registrado (`docker compose logs app`):

```
WARN ... GlobalExceptionHandler : Acceso denegado: usuario=ana peticion=GET /api/admin/usuarios
WARN ... GlobalExceptionHandler : Acceso denegado: usuario=ana peticion=POST /api/productos
WARN ... GlobalExceptionHandler : Acceso denegado: usuario=ana peticion=PUT /api/productos/1
WARN ... GlobalExceptionHandler : Acceso denegado: usuario=ana peticion=DELETE /api/productos/9
WARN ... GlobalExceptionHandler : Acceso denegado: usuario=ana peticion=GET /api/admin/estadisticas
```

En la versión vulnerable no queda ningún aviso: los pasos 5 a 8 responden 2xx y el paso 9, 404.

**Criterio de corrección.** El caso se da por corregido si se cumplen las tres condiciones:

1. La explotación deja de tener éxito: pasos 5 a 9.
2. La respuesta no revela información protegida: el cuerpo del 403 no contiene datos de usuarios ni de productos, y el paso 9 responde igual que el resto, así que no indica qué rutas existen.
3. La funcionalidad legítima se mantiene: pasos 3, 4 y 10. Además, la versión corregida pasa la colección de la aplicación base (`postman/pedidos-base.postman_collection.json`), en la que el administrador crea, modifica y elimina productos.

El paso 10 comprueba además el estado de los datos: no basta con que el paso 7 responda 403, el producto 1 tiene que seguir costando 79,90.

Los resultados obtenidos en cada ejecución (fecha, versión, respuesta de cada paso y capturas) se registran en [`evidencias/`](evidencias/).

## 7. Recomendaciones adicionales

### Buenas prácticas

- **Deniega por defecto**: termina las reglas con `anyRequest().denyAll()` y concede cada función de forma explícita.
- Escribe las reglas **por ruta y método**, y revísalas cada vez que añadas un endpoint. Una tabla de endpoints con su método y su rol (como la del README raíz) ayuda a comprobar que no falta ninguna.
- No deduzcas qué es de administración por la ruta: las funciones sensibles también pueden estar en rutas normales, como `PUT /api/productos/{id}`.
- Como **defensa en profundidad**, añade la comprobación también en los métodos con `@PreAuthorize("hasRole('ADMIN')")` (activando `@EnableMethodSecurity`), por ejemplo en `AdminController` y en los métodos de escritura de `ProductoController`. Si una regla de `SecurityConfig` falla, la del método sigue protegiendo la función.
- Al probar una API, usa un token de **cada rol** contra **cada endpoint y método**, no solo los que muestra la interfaz de ese rol.

### Cobertura de las recomendaciones de OWASP

Recomendaciones del apartado *How To Prevent* de API5:2023 y su cobertura en este caso:

| Recomendación de OWASP | ¿Cubierta? | Dónde |
|---|---|---|
| Tener un módulo de autorización coherente y fácil de analizar, al que llamen todas las funciones de negocio. | Sí | Todas las reglas de función están en `SecurityConfig` y las aplica el filtro de Spring Security a todas las peticiones. |
| Denegar todos los accesos por defecto y exigir una concesión explícita a roles concretos para cada función. | Sí | Es la corrección del caso: `anyRequest().denyAll()` y una regla con `hasRole` o `hasAnyRole` por función. Verificado en los pasos 5 a 9. |
| Revisar los endpoints en busca de fallos de autorización por función, teniendo en cuenta la lógica de negocio y la jerarquía de grupos. | Sí | La ficha prueba cada función de administración con un token de USER, incluido el cambio de método (pasos 3 y 7). La revisión es manual: no hay pruebas automáticas. |
| Hacer que todos los controladores de administración hereden de un controlador abstracto que compruebe el grupo o el rol. | Parcialmente | En Spring no se usa la herencia para esto. El equivalente es `@PreAuthorize` en el controlador, que no se aplica: la comprobación está solo en `SecurityConfig`. Queda como recomendación de defensa en profundidad. |
| Comprobar también el grupo y el rol en las funciones de administración que están dentro de controladores normales. | Sí | Las altas, cambios y bajas de `ProductoController` tienen sus reglas por método en `SecurityConfig` (pasos 6 a 8), aunque el controlador también sirve el catálogo a los usuarios. |

## Referencias

- [OWASP API Security Top 10 (2023): API5 Broken Function Level Authorization](https://api-security.owasp.org/editions/2023/en/0xa5-broken-function-level-authorization)
- [OWASP Authorization Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Authorization_Cheat_Sheet.html)
- [Spring Security: Authorize HttpServletRequests](https://docs.spring.io/spring-security/reference/servlet/authorization/authorize-http-requests.html)
- [CWE-285: Improper Authorization](https://cwe.mitre.org/data/definitions/285.html)
