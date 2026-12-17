package es.aitorgc.tfm.pedidos.exception;

import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Gestor global de errores. Todas las respuestas de error usan el formato estándar
 * {@link ProblemDetail} (RFC 9457, {@code application/problem+json}):
 *
 * <pre>
 * { "title": "Not Found", "status": 404, "detail": "Pedido no encontrado" }
 * </pre>
 *
 * Los errores inesperados (500) se registran en el log y el cliente solo recibe un mensaje
 * genérico.
 *
 * <p>Los accesos rechazados (401, 403 y 404) se registran en el log como {@code WARN}, con el usuario,
 * el método y la ruta. Así se puede detectar, por ejemplo, a un usuario que va probando ids de pedidos
 * ajenos, aunque la respuesta que recibe sea la misma que para un pedido inexistente.
 *
 * Al heredar de {@link ResponseEntityExceptionHandler}, los errores propios de Spring MVC
 * (JSON mal formado, método no permitido, etc.) también salen en este formato.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * El recurso no existe o es de otro usuario. La respuesta es la misma en los dos casos,
     * pero queda registrada en el log.
     */
    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ProblemDetail recursoNoEncontrado(RecursoNoEncontradoException ex, HttpServletRequest request) {
        log.warn("Recurso no encontrado o ajeno: usuario={} peticion={} {} detalle=\"{}\"",
                usuario(request), request.getMethod(), paraLog(request.getRequestURI()), ex.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(PeticionNoValidaException.class)
    public ProblemDetail peticionNoValida(PeticionNoValidaException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(OperacionNoValidaException.class)
    public ProblemDetail operacionNoValida(OperacionNoValidaException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    /**
     * Dos peticiones han modificado el mismo producto a la vez (por ejemplo, dos pedidos que compran
     * la última unidad). {@code @Version} en {@code Producto} detecta el conflicto y una de las dos falla.
     */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ProblemDetail modificacionConcurrente(ObjectOptimisticLockingFailureException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Otra petición ha modificado los mismos datos a la vez. Vuelve a intentarlo");
    }

    /** Demasiados intentos de login fallidos: 429 e indicación de cuándo se puede reintentar. */
    @ExceptionHandler(LoginBloqueadoException.class)
    public ProblemDetail loginBloqueado(LoginBloqueadoException ex, HttpServletResponse response) {
        // Se redondea hacia arriba para no invitar a reintentar un segundo antes de tiempo
        long segundos = ex.getTiempoRestante().toSeconds() + 1;
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(segundos));
        return ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
    }

    /** Ordenación por un campo que no existe, por ejemplo {@code ?sort=inventado}. */
    @ExceptionHandler(PropertyReferenceException.class)
    public ProblemDetail ordenacionNoValida(PropertyReferenceException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Campo de ordenación no válido");
    }

    /** Usuario o contraseña incorrectos en el login. No se indica cuál de los dos falla. */
    @ExceptionHandler(BadCredentialsException.class)
    public ProblemDetail credencialesIncorrectas(BadCredentialsException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Usuario o contraseña incorrectos");
    }

    /**
     * Petición sin token o con un token no válido o caducado.
     * La configuración de seguridad redirige aquí estos errores (ver {@code SecurityConfig}).
     */
    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail noAutenticado(AuthenticationException ex, HttpServletRequest request,
            HttpServletResponse response) {
        // El motivo (token ausente, firma no válida, caducado...) se registra; el token nunca
        log.warn("Petición sin autenticar o con token no válido: peticion={} {} motivo=\"{}\"",
                request.getMethod(), paraLog(request.getRequestURI()), ex.getMessage());
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED,
                "Se necesita un token de acceso válido");
    }

    /** Usuario autenticado sin permiso para la ruta (por ejemplo, un USER en una ruta de ADMIN). */
    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail accesoDenegado(AccessDeniedException ex, HttpServletRequest request) {
        log.warn("Acceso denegado: usuario={} peticion={} {}",
                usuario(request), request.getMethod(), paraLog(request.getRequestURI()));
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "No tienes permiso para esta operación");
    }

    /** Cualquier otro error: se registra entero en el log, pero al cliente solo le llega un mensaje genérico. */
    @ExceptionHandler(Exception.class)
    public ProblemDetail errorInesperado(Exception ex) {
        log.error("Error no controlado", ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor");
    }

    /** Errores de Bean Validation: se añade la lista de campos no válidos con su mensaje. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errores = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        error -> error.getDefaultMessage() == null ? "valor no válido" : error.getDefaultMessage(),
                        (primero, segundo) -> primero));

        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "La petición contiene datos no válidos");
        problema.setProperty("errores", errores);
        return handleExceptionInternal(ex, problema, headers, HttpStatus.BAD_REQUEST, request);
    }

    /**
     * API8 VULNERABLE: para «ayudar» al cliente, los errores propios de Spring MVC (JSON mal formado,
     * tipo incorrecto, validación, método no admitido...) devuelven en {@code detail} el mensaje interno
     * de la excepción, en lugar del texto genérico de messages.properties. Ese mensaje lo escribe
     * Spring o Jackson para el desarrollador, y revela nombres de clases, métodos y tipos internos.
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ProblemDetail problema) {
            problema.setDetail(ex.getMessage());
        }
        return super.handleExceptionInternal(ex, body, headers, statusCode, request);
    }

    /** Usuario autenticado de la petición (el {@code sub} del JWT), o «anónimo» si no hay ninguno. */
    private static String usuario(HttpServletRequest request) {
        return request.getRemoteUser() == null ? "anónimo" : paraLog(request.getRemoteUser());
    }

    /**
     * Prepara para el log un dato que envía el cliente: sustituye los saltos de línea para que nadie
     * pueda inyectar líneas falsas en el log (CWE-117).
     */
    private static String paraLog(String valor) {
        return valor == null ? null : valor.replaceAll("[\\r\\n]", "_");
    }
}
