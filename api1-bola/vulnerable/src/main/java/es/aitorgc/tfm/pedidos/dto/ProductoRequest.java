package es.aitorgc.tfm.pedidos.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Datos para crear o modificar un producto. El id no se recibe: lo asigna la base de datos.
 *
 * <p>El precio máximo (10.000,00) garantiza que el total de cualquier pedido válido cabe en la
 * columna {@code pedidos.total} ({@code NUMERIC(10, 2)}). Sin ese límite, un precio muy alto haría
 * que el total de un pedido desbordara la columna y la base de datos rechazara la operación (error 500).
 */
public record ProductoRequest(
        @NotBlank @Size(max = 100) String nombre,
        @Size(max = 500) String descripcion,
        @NotNull @DecimalMin("0.00") @DecimalMax("10000.00") @Digits(integer = 5, fraction = 2) BigDecimal precio,
        @NotNull @PositiveOrZero @Max(100_000) Integer stock) {
}
