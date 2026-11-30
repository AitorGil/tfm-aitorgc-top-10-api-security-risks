package es.aitorgc.tfm.pedidos.exception;

/**
 * La petición tiene el formato correcto, pero incumple una regla que depende de la configuración
 * y no se puede expresar con Bean Validation (por ejemplo, el máximo de unidades de un mismo
 * producto por pedido). Se responde 400.
 */
public class PeticionNoValidaException extends RuntimeException {

    public PeticionNoValidaException(String mensaje) {
        super(mensaje);
    }
}
