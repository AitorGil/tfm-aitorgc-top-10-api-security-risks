package es.aitorgc.tfm.pedidos.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;

/**
 * Propiedades {@code app.pedidos.*} de application.yml.
 *
 * @param maxPendientes          número máximo de pedidos PENDIENTE que puede tener a la vez un usuario.
 *                               Evita que un usuario acapare el stock creando pedidos sin parar.
 * @param maxUnidadesPorProducto número máximo de unidades de un mismo producto en un pedido, sumando
 *                               todas sus líneas. Evita que un usuario se lleve todo el stock de un
 *                               producto con un solo pedido.
 */
@Validated
@ConfigurationProperties(prefix = "app.pedidos")
public record PedidoProperties(
        @Min(1) int maxPendientes,
        @Min(1) int maxUnidadesPorProducto) {
}
