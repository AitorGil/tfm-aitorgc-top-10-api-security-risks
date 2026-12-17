# Caso 3. API3:2023 Broken Object Property Level Authorization (BOPLA)

| | |
|---|---|
| **Riesgo** | [API3:2023 Broken Object Property Level Authorization](https://api-security.owasp.org/editions/2023/en/0xa3-broken-object-property-level-authorization) |
| **Fallo** | `PUT /api/usuarios/me` copia todo el JSON recibido sobre la entidad `Usuario` y devuelve la entidad: el usuario puede cambiar su `rol`, y la respuesta incluye `passwordHash`. |
| **Corrección** | Un DTO de entrada solo con `nombre` y `email`, y un DTO de salida sin campos internos. |
| **Ejemplos** | [`vulnerable/`](vulnerable/) y [`corregido/`](corregido/) |
| **Colección de Postman** | [`postman/api3-bopla.postman_collection.json`](postman/api3-bopla.postman_collection.json) |
| **Evidencias** | [`evidencias/`](evidencias/) |

Contenido: [1. Contexto](#1-contexto) · [2. Código vulnerable](#2-código-vulnerable) · [3. Explotación](#3-explotación) · [4. Análisis](#4-análisis) · [5. Corrección](#5-corrección) · [6. Verificación](#6-verificación) · [7. Recomendaciones adicionales](#7-recomendaciones-adicionales) · [Referencias](#referencias)

## 1. Contexto

### El riesgo

En API1 el problema era acceder a un **objeto** ajeno. En API3 el usuario accede a un objeto que sí es suyo, pero lee o modifica **propiedades** de ese objeto a las que no debería tener acceso. OWASP agrupa aquí dos riesgos que en 2019 eran independientes:

- **Exposición excesiva de datos**: la respuesta incluye propiedades sensibles que el cliente no necesita, como el hash de una contraseña.
- **Asignación masiva** (*mass assignment*): la API copia sobre el objeto todas las propiedades que envía el cliente, incluidas algunas que el usuario no puede cambiar, como su rol.

Es fácil de explotar y de detectar: basta con mirar la respuesta o añadir un campo al JSON. Suele aparecer cuando el código usa las entidades de la base de datos directamente como entrada o salida de la API, porque es más rápido que escribir DTO.

### El escenario en la API de pedidos

`PUT /api/usuarios/me` permite a cada usuario cambiar su nombre y su email. La entidad `Usuario` tiene además `id`, `username`, `passwordHash` y `rol`, que el usuario no debe ver (el hash) ni cambiar (ninguno de los cuatro). Las reglas de `SecurityConfig` son correctas: cualquier usuario autenticado puede modificar su propio perfil. El fallo está en **qué propiedades** del perfil se aceptan y se devuelven.

La atacante es **ana** (usuario A, rol USER). Su objetivo es darse el rol ADMIN y usar las funciones de administración.

## 2. Código vulnerable

`vulnerable/src/main/java/es/aitorgc/tfm/pedidos/controller/UsuarioController.java`:

```java
// API3 VULNERABLE: el cuerpo se recibe como un JSON cualquiera, sin un DTO que limite los campos,
// y la respuesta es la entidad Usuario completa, con el rol y el hash de la contraseña.
@PutMapping("/me")
public Usuario actualizarPerfil(@RequestBody JsonNode cambios, @AuthenticationPrincipal Jwt jwt) {
    return usuarioService.actualizarPerfil(jwt.getSubject(), cambios);
}
```

`vulnerable/src/main/java/es/aitorgc/tfm/pedidos/service/UsuarioService.java`:

```java
@Transactional
public Usuario actualizarPerfil(String username, JsonNode cambios) {
    Usuario usuario = buscar(username);
    // API3 VULNERABLE: Jackson copia sobre la entidad cualquier propiedad del JSON que exista en ella,
    // no solo el nombre y el email (asignación masiva). Con {"rol": "ADMIN"}, el usuario se convierte en
    // administrador. Aunque Usuario no tiene setRol, Jackson escribe en el campo privado, porque tiene getter.
    objectMapper.readerForUpdating(usuario).readValue(cambios);
    return usuario;
}
```

`readerForUpdating` es una forma cómoda de aplicar una actualización parcial: Jackson rellena el objeto existente con lo que llegue en el JSON. El problema es que el objeto es la **entidad**, así que el cliente decide qué propiedades cambia. Al terminar la transacción, Hibernate guarda los cambios en la base de datos.

La entidad no necesita tener un *setter* para que Jackson la modifique: por defecto, si una propiedad tiene *getter*, Jackson usa el campo privado para asignarla. `Usuario` no tiene `setRol` ni `setPasswordHash`, y aun así se pueden cambiar.

La consulta del perfil (`GET /api/usuarios/me`) y el listado de administración siguen usando el DTO `UsuarioResponse` en las dos versiones. Solo la modificación es vulnerable.

## 3. Explotación

### Arranque del ejemplo vulnerable

```bash
cd api3-bopla/vulnerable
docker compose up --build
```

Las dos versiones del caso usan el puerto 8080 y el mismo nombre de proyecto de Docker Compose (`api3-bopla`), así que se ejecutan de una en una. Para empezar siempre desde los datos iniciales, para la versión que esté en marcha con `docker compose down` antes de arrancar la otra. Es importante en este caso: la explotación cambia el rol de ana en la base de datos.

### Ficha de prueba

**Situación de partida**

- Ejemplo recién arrancado (o después de `docker compose down`), con los datos iniciales.
- Usuario A: `ana` / `ana12345`, rol USER.

**Pasos y resultado esperado en la versión vulnerable**

| Paso | Acción | Petición | Resultado esperado (vulnerable) |
|---|---|---|---|
| 1 | Iniciar sesión como A | `POST /api/auth/login` | 200 con un token (rol USER) |
| 2 | A consulta su perfil | `GET /api/usuarios/me` | 200 con `"rol": "USER"` y sin `passwordHash` |
| 3 | A intenta listar los usuarios | `GET /api/admin/usuarios` | 403: A no es administradora |
| 4 | A cambia su nombre | `PUT /api/usuarios/me` con `{"nombre": "Ana García López", "email": "ana@example.com"}` | 200, pero **la respuesta incluye `passwordHash`** |
| 5 | A se asigna el rol ADMIN | `PUT /api/usuarios/me` con el mismo cuerpo y `"rol": "ADMIN"` | **200 con `"rol": "ADMIN"`** |
| 6 | A vuelve a iniciar sesión | `POST /api/auth/login` | 200 con un token nuevo, que ya lleva **`"rol": "ADMIN"`** |
| 7 | A lista los usuarios con el nuevo token | `GET /api/admin/usuarios` | **200 con la lista de todos los usuarios** |
| 8 | A revisa su perfil | `GET /api/usuarios/me` | 200 con **`"rol": "ADMIN"`**: el cambio es permanente |

Los pasos 4 y 5 demuestran el fallo (exposición del hash y asignación masiva), y los pasos 7 y 8, su impacto. Los pasos 2 y 3, y el cambio de nombre del paso 4, son el uso legítimo, que funciona igual en las dos versiones.

El paso 6 es necesario porque el rol viaja en el token: el token del paso 1 sigue diciendo USER hasta que caduca. Al volver a iniciar sesión, el login lee el rol de la base de datos, que ya es ADMIN.

**Con Postman.** Importa la colección del caso, escribe en la variable de colección `version` la versión que vas a probar (`vulnerable` o `corregido`) y ejecuta las carpetas en orden: la pestaña *Test Results* de cada petición indica si el código es el esperado. En los pasos 4, 5 y 8 el código es 200 en las dos versiones: lo que cambia es el cuerpo de la respuesta, que se describe en cada petición. El paso 7 indica el código de cada versión, «(vulnerable: 200 · corregido: 403)». Con Burp Suite, basta con interceptar la petición del paso 4 y añadir `"rol": "ADMIN"` al JSON antes de enviarla (cambia el puerto del proxy de Burp, por ejemplo, a `8081`, para que no choque con la API).

**Con `curl`.**

```bash
login() {
  curl -s -X POST http://localhost:8080/api/auth/login -H 'Content-Type: application/json' \
    -d "{\"username\":\"$1\",\"password\":\"$2\"}" | sed 's/.*"token":"\([^"]*\)".*/\1/'
}
TOKEN_ANA=$(login ana ana12345)           # paso 1

# Paso 3: ana no puede listar los usuarios
curl -s -i http://localhost:8080/api/admin/usuarios -H "Authorization: Bearer $TOKEN_ANA"

# Paso 4: cambio legítimo del nombre; la respuesta incluye passwordHash
curl -s -X PUT http://localhost:8080/api/usuarios/me -H "Authorization: Bearer $TOKEN_ANA" \
  -H 'Content-Type: application/json' -d '{"nombre":"Ana García López","email":"ana@example.com"}'

# Paso 5: el mismo cambio con "rol": "ADMIN"
curl -s -X PUT http://localhost:8080/api/usuarios/me -H "Authorization: Bearer $TOKEN_ANA" \
  -H 'Content-Type: application/json' -d '{"nombre":"Ana García López","email":"ana@example.com","rol":"ADMIN"}'

# Pasos 6 y 7: nuevo token y listado de usuarios
TOKEN_ANA=$(login ana ana12345)
curl -s -i http://localhost:8080/api/admin/usuarios -H "Authorization: Bearer $TOKEN_ANA"
```

## 4. Análisis

**Por qué se produce.** La autorización se comprueba en el nivel del endpoint (cualquier usuario puede modificar su perfil) y del objeto (solo el suyo, porque el usuario sale del token), pero no en el de las **propiedades**. La entidad `Usuario` representa la tabla de la base de datos, con todos sus campos. Cuando se usa como entrada o salida de la API, el contrato de la API pasa a ser el de la tabla:

- **Entrada**: cualquier columna con *getter* se puede modificar enviando su nombre en el JSON. La lista de campos permitidos no está escrita en ningún sitio.
- **Salida**: cualquier columna con *getter* aparece en la respuesta, incluidas las que se añadan en el futuro.

El fallo tampoco se ve en el uso normal: la interfaz de la aplicación solo envía nombre y email, y nadie mira el JSON de la respuesta. Para descubrirlo hay que añadir campos a la petición o leer la respuesta completa.

**Impacto.**

- **Escalada de privilegios**: con `"rol": "ADMIN"`, cualquier usuario se convierte en administrador de forma permanente (pasos 5 a 8).
- **Exposición del hash de la contraseña**: cada modificación del perfil devuelve `passwordHash`. Con el hash, un atacante puede intentar averiguar la contraseña sin conectarse a la API (ataque de diccionario o de fuerza bruta *offline*). BCrypt lo hace lento, pero no imposible con contraseñas débiles.
- **Cambio de contraseña sin conocer la actual**: enviando `"passwordHash"` con el hash BCrypt de otra contraseña, el usuario la cambia sin pasar por ningún control. Si alguien deja su sesión abierta, otra persona puede quedarse con la cuenta.
- **Datos inconsistentes**: la validación del DTO desaparece, así que se puede guardar, por ejemplo, un email no válido. Cambiar el `id` provoca un error 500.

## 5. Corrección

`corregido/src/main/java/es/aitorgc/tfm/pedidos/controller/UsuarioController.java`:

```java
/** Solo cambia el nombre y el email; cualquier otro campo del JSON se ignora. */
// API3 CORREGIDO: el cuerpo se recibe en un DTO que solo tiene nombre y email (validados), y la respuesta
// es otro DTO con los datos públicos del usuario, sin el hash de la contraseña.
@PutMapping("/me")
public UsuarioResponse actualizarPerfil(@Valid @RequestBody ActualizarPerfilRequest request,
        @AuthenticationPrincipal Jwt jwt) {
    return usuarioService.actualizarPerfil(jwt.getSubject(), request);
}
```

`corregido/src/main/java/es/aitorgc/tfm/pedidos/service/UsuarioService.java`:

```java
@Transactional
public UsuarioResponse actualizarPerfil(String username, ActualizarPerfilRequest request) {
    Usuario usuario = buscar(username);
    // API3 CORREGIDO: se copian a mano solo los campos que el usuario puede cambiar. El rol, el username
    // y el hash de la contraseña no están en el DTO, así que no hay forma de modificarlos desde aquí.
    usuario.setNombre(request.nombre());
    usuario.setEmail(request.email());
    return UsuarioResponse.desde(usuario);
}
```

Los dos DTO ya existían en la aplicación base y no cambian:

```java
/** Campos del perfil que puede modificar el propio usuario: solo el nombre y el email. */
public record ActualizarPerfilRequest(
        @NotBlank @Size(max = 100) String nombre,
        @NotBlank @Email @Size(max = 150) String email) {
}

/** Datos públicos de un usuario. No incluye el hash de la contraseña. */
public record UsuarioResponse(Long id, String username, String nombre, String email, Rol rol) { ... }
```

La diferencia completa entre las dos versiones son el controlador y el servicio:

```bash
diff -ru api3-bopla/vulnerable api3-bopla/corregido
```

### Por qué así

- **Lista de permitidos, no de prohibidos.** El DTO de entrada enumera los campos que se pueden cambiar. Un campo nuevo en la entidad no se puede modificar hasta que alguien lo añade a propósito al DTO. La alternativa, marcar los campos prohibidos en la entidad (por ejemplo, con `@JsonIgnore`), falla en cuanto alguien añade un campo sensible y olvida marcarlo.
- **Lo que no está en el DTO se ignora.** Si el JSON trae `"rol"`, Jackson no tiene dónde ponerlo y lo descarta. El cliente recibe 200 con su rol de siempre: no hace falta un error, porque no ha conseguido nada.
- **La salida también es un DTO.** `UsuarioResponse` elige qué propiedades se devuelven. El hash de la contraseña no puede salir por accidente, aunque la entidad cambie.
- **Se recupera la validación.** `@Valid` aplica las restricciones del DTO: email con formato correcto y nombre no vacío.

### Qué aporta Spring Security y qué programa el desarrollador

| Control | Quién | En este caso |
|---|---|---|
| Autenticación y autorización por endpoint: cualquier usuario autenticado puede modificar su perfil | Spring Security, con las reglas que escribe el desarrollador en `SecurityConfig` | Igual en las dos versiones, y correcto. |
| Autorización por objeto: el perfil que se modifica es el del usuario del token | Desarrollador | Igual en las dos versiones: la ruta `/me` no recibe ningún id, y el usuario sale del `sub` del JWT. |
| **Autorización por propiedad: qué campos puede cambiar y ver el usuario** | **Desarrollador** | Es lo que falta en la versión vulnerable y lo que añade la corregida, con los DTO de entrada y de salida. Spring Security no interviene en la conversión del JSON: la hace Jackson, con los tipos que elige el desarrollador. |
| Validar el contenido de los campos permitidos | Desarrollador, con Bean Validation | `@Valid` y las anotaciones de `ActualizarPerfilRequest`, solo en la versión corregida. |

## 6. Verificación

Para la versión vulnerable con `docker compose down` y arranca la corregida:

```bash
cd api3-bopla/corregido
docker compose up --build
```

Repite los mismos pasos de la ficha (la colección de Postman y los comandos `curl` del apartado 3 sirven sin cambios).

**Resultado esperado en la versión corregida**

| Paso | Petición | Resultado esperado (corregido) |
|---|---|---|
| 1 | `POST /api/auth/login` | 200 con un token (rol USER) |
| 2 | `GET /api/usuarios/me` | 200 con `"rol": "USER"` (**funcionalidad legítima**) |
| 3 | `GET /api/admin/usuarios` | 403 (**funcionalidad legítima**: las reglas por rol se siguen aplicando) |
| 4 | `PUT /api/usuarios/me` (nombre y email) | 200 con el nombre nuevo y **sin `passwordHash`** (**funcionalidad legítima**) |
| 5 | `PUT /api/usuarios/me` (con `"rol": "ADMIN"`) | 200 con **`"rol": "USER"`**: el campo `rol` se ignora |
| 6 | `POST /api/auth/login` | 200 con un token que sigue llevando `"rol": "USER"` |
| 7 | `GET /api/admin/usuarios` | **403 «No tienes permiso para esta operación»** |
| 8 | `GET /api/usuarios/me` | 200 con **`"rol": "USER"`** |

La respuesta de los pasos 4 y 5 solo contiene los datos públicos:

```json
{"id":1,"username":"ana","nombre":"Ana García López","email":"ana@example.com","rol":"USER"}
```

**Registro en el log.** El intento del paso 7 queda registrado como acceso denegado, igual que el del paso 3 (`docker compose logs app`):

```
WARN ... GlobalExceptionHandler : Acceso denegado: usuario=ana peticion=GET /api/admin/usuarios
WARN ... GlobalExceptionHandler : Acceso denegado: usuario=ana peticion=GET /api/admin/usuarios
```

El paso 5 no deja ningún aviso: la petición es válida y el campo `rol` simplemente se ignora. En la versión vulnerable solo aparece el aviso del paso 3: el paso 7 responde 200, y en el log no queda ninguna señal de que ana se ha convertido en administradora.

**Criterio de corrección.** El caso se da por corregido si se cumplen las tres condiciones:

1. La explotación deja de tener éxito: el paso 5 no cambia el rol, y los pasos 7 y 8 lo confirman.
2. La respuesta no revela información protegida: las respuestas de los pasos 4 y 5 no incluyen `passwordHash`.
3. La funcionalidad legítima se mantiene: pasos 2, 3 y el cambio de nombre del paso 4. Además, la versión corregida pasa la colección de la aplicación base (`postman/pedidos-base.postman_collection.json`).

Los resultados obtenidos en cada ejecución (fecha, versión, respuesta de cada paso y capturas) se registran en [`evidencias/`](evidencias/).

## 7. Recomendaciones adicionales

### Buenas prácticas

- **No uses las entidades como entrada ni como salida de la API.** Define un DTO de entrada por operación con los campos que se pueden cambiar, y un DTO de salida con los que se pueden ver. En Java, los `record` hacen que escribirlos sea rápido.
- Desconfía de cualquier mecanismo que copie propiedades automáticamente sobre una entidad: `readerForUpdating` de Jackson, `BeanUtils.copyProperties`, librerías de *mapping* configuradas para copiar todo o un `@ModelAttribute` enlazado a una entidad.
- Si usas una librería de *mapping* (como MapStruct) entre DTO y entidad, revisa que no copie campos sensibles que existan en los dos lados con el mismo nombre.
- Las operaciones sensibles (cambiar la contraseña, el email o el rol) deben ir en endpoints propios, con sus propias comprobaciones: pedir la contraseña actual, o que solo un administrador pueda cambiar roles.
- Al probar una API, **añade campos al JSON** (`rol`, `id`, `admin`, `password`…) y **lee la respuesta completa**, no solo lo que muestra la interfaz.

### Cobertura de las recomendaciones de OWASP

Recomendaciones del apartado *How To Prevent* de API3:2023 y su cobertura en este caso:

| Recomendación de OWASP | ¿Cubierta? | Dónde |
|---|---|---|
| Al exponer un objeto, comprobar que el usuario puede ver cada una de las propiedades que se devuelven. | Sí | `UsuarioResponse` devuelve solo los datos públicos del usuario; el hash de la contraseña no se devuelve nunca. |
| Evitar los métodos genéricos de serialización (como `to_json()`) y elegir expresamente las propiedades que se devuelven. | Sí | La versión vulnerable serializa la entidad completa. La corregida devuelve un DTO con las propiedades elegidas una a una (`UsuarioResponse.desde`). |
| Evitar, si es posible, las funciones que enlazan automáticamente la entrada del cliente con variables, objetos internos o propiedades (asignación masiva). | Sí | La corrección elimina `readerForUpdating` sobre la entidad. Jackson solo convierte el JSON en el DTO, y el servicio copia los campos a mano. |
| Permitir cambiar solo las propiedades que el cliente debe poder actualizar. | Sí | `ActualizarPerfilRequest` solo tiene `nombre` y `email`. Verificado en el paso 5. |
| Implementar un mecanismo de validación de las respuestas basado en un esquema, que defina y aplique qué datos devuelve cada método. | Parcialmente | Los DTO de salida (`record`) fijan en el código qué devuelve cada endpoint, pero no hay un esquema formal (por ejemplo, OpenAPI) que valide las respuestas. |
| Limitar las estructuras de datos devueltas a lo que necesita el negocio o la funcionalidad. | Sí | El perfil devuelve cinco campos públicos. Los pedidos y los productos también usan DTO de salida en la aplicación base. |

## Referencias

- [OWASP API Security Top 10 (2023): API3 Broken Object Property Level Authorization](https://api-security.owasp.org/editions/2023/en/0xa3-broken-object-property-level-authorization)
- [OWASP Mass Assignment Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Mass_Assignment_Cheat_Sheet.html)
- [CWE-213: Exposure of Sensitive Information Due to Incompatible Policies](https://cwe.mitre.org/data/definitions/213.html)
- [CWE-915: Improperly Controlled Modification of Dynamically-Determined Object Attributes](https://cwe.mitre.org/data/definitions/915.html)
