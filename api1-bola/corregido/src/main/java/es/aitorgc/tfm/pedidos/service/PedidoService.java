package es.aitorgc.tfm.pedidos.service;

import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.aitorgc.tfm.pedidos.config.PedidoProperties;
import es.aitorgc.tfm.pedidos.domain.EstadoPedido;
import es.aitorgc.tfm.pedidos.domain.LineaPedido;
import es.aitorgc.tfm.pedidos.domain.Pedido;
import es.aitorgc.tfm.pedidos.domain.Producto;
import es.aitorgc.tfm.pedidos.domain.Usuario;
import es.aitorgc.tfm.pedidos.dto.LineaPedidoRequest;
import es.aitorgc.tfm.pedidos.dto.PedidoRequest;
import es.aitorgc.tfm.pedidos.dto.PedidoResponse;
import es.aitorgc.tfm.pedidos.exception.OperacionNoValidaException;
import es.aitorgc.tfm.pedidos.exception.PeticionNoValidaException;
import es.aitorgc.tfm.pedidos.exception.RecursoNoEncontradoException;
import es.aitorgc.tfm.pedidos.repository.PedidoRepository;
import es.aitorgc.tfm.pedidos.repository.ProductoRepository;
import es.aitorgc.tfm.pedidos.repository.UsuarioRepository;

/**
 * Pedidos del usuario autenticado.
 *
 * <p>Todos los métodos reciben el {@code username} del usuario autenticado (el {@code sub} del JWT),
 * nunca un id de usuario enviado por el cliente. Las operaciones sobre un pedido concreto lo buscan
 * por id <strong>y</strong> propietario a la vez: si el pedido es de otro usuario, la respuesta es 404,
 * igual que si no existiera.
 */
@Service
@Transactional(readOnly = true)
public class PedidoService {

    /** Orden fijo de los listados: del pedido más reciente al más antiguo. */
    private static final Sort ORDEN = Sort.by(Sort.Direction.DESC, "fecha", "id");

    private final PedidoRepository pedidoRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PedidoProperties pedidoProperties;

    public PedidoService(PedidoRepository pedidoRepository, ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository, PedidoProperties pedidoProperties) {
        this.pedidoRepository = pedidoRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.pedidoProperties = pedidoProperties;
    }

    /**
     * Una página de pedidos del usuario. Se respetan la página y el tamaño que pide el cliente
     * (como máximo 50), pero no su ordenación: con {@code ?sort=} podría ordenar por cualquier
     * campo, incluso de entidades relacionadas como {@code usuario.passwordHash}.
     */
    public Page<PedidoResponse> listarMisPedidos(String username, Pageable pageable) {
        Pageable conOrdenFijo = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), ORDEN);
        return pedidoRepository.findByUsuarioUsername(username, conOrdenFijo).map(PedidoResponse::desde);
    }

    public PedidoResponse obtener(Long id, String username) {
        return PedidoResponse.desde(buscarPedidoDelUsuario(id, username));
    }

    /**
     * Crea un pedido para el usuario autenticado. El precio de cada línea se toma del catálogo,
     * el total lo calcula el servidor y el pedido empieza siempre en estado PENDIENTE.
     *
     * <p>Dos límites impiden que un usuario acapare el stock:
     * <ul>
     *   <li>como máximo {@code app.pedidos.max-unidades-por-producto} unidades de un mismo producto
     *       por pedido, sumando todas sus líneas (400 al superarlo);</li>
     *   <li>como máximo {@code app.pedidos.max-pendientes} pedidos PENDIENTE a la vez por usuario
     *       (409 al superarlo).</li>
     * </ul>
     */
    @Transactional
    public PedidoResponse crear(PedidoRequest request, String username) {
        comprobarUnidadesPorProducto(request);

        // Se bloquea la fila del usuario: si envía varios pedidos a la vez, se procesan de uno en uno.
        // Sin el bloqueo, todas las peticiones contarían los mismos pendientes y podrían superar el límite.
        Usuario usuario = usuarioRepository.findConBloqueoByUsername(username)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));

        long pendientes = pedidoRepository.countByUsuarioUsernameAndEstado(username, EstadoPedido.PENDIENTE);
        if (pendientes >= pedidoProperties.maxPendientes()) {
            throw new OperacionNoValidaException("Has alcanzado el máximo de " + pedidoProperties.maxPendientes()
                    + " pedidos pendientes. Cancela alguno o espera a que se envíe");
        }

        Pedido pedido = new Pedido(usuario);
        for (LineaPedidoRequest lineaRequest : request.lineas()) {
            Producto producto = productoRepository.findById(lineaRequest.productoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "Producto no encontrado: " + lineaRequest.productoId()));

            if (producto.getStock() < lineaRequest.cantidad()) {
                throw new OperacionNoValidaException("No hay stock suficiente de: " + producto.getNombre());
            }
            producto.retirarStock(lineaRequest.cantidad());
            pedido.anadirLinea(producto, lineaRequest.cantidad());
        }

        return PedidoResponse.desde(pedidoRepository.save(pedido));
    }

    /**
     * Suma las unidades de cada producto en todas las líneas del pedido. Se suman porque, si no,
     * bastaría con repetir el mismo producto en varias líneas para saltarse el límite.
     */
    private void comprobarUnidadesPorProducto(PedidoRequest request) {
        Map<Long, Integer> unidadesPorProducto = request.lineas().stream()
                .collect(Collectors.groupingBy(LineaPedidoRequest::productoId,
                        Collectors.summingInt(LineaPedidoRequest::cantidad)));

        int maximo = pedidoProperties.maxUnidadesPorProducto();
        unidadesPorProducto.forEach((productoId, unidades) -> {
            if (unidades > maximo) {
                throw new PeticionNoValidaException("Como máximo se pueden pedir " + maximo
                        + " unidades de cada producto (producto " + productoId + ": " + unidades + ")");
            }
        });
    }

    /** Cancela un pedido del usuario, solo si está PENDIENTE, y devuelve las unidades al stock. */
    @Transactional
    public PedidoResponse cancelar(Long id, String username) {
        Pedido pedido = buscarPedidoDelUsuario(id, username);

        if (pedido.getEstado() != EstadoPedido.PENDIENTE) {
            throw new OperacionNoValidaException("Solo se pueden cancelar pedidos pendientes");
        }
        for (LineaPedido linea : pedido.getLineas()) {
            linea.getProducto().devolverStock(linea.getCantidad());
        }
        pedido.cancelar();

        return PedidoResponse.desde(pedido);
    }

    /**
     * API1 CORREGIDO: busca el pedido por id <strong>y</strong> propietario en la misma consulta.
     * Si el pedido es de otro usuario, el resultado es vacío y se responde 404, igual que si
     * no existiera: así tampoco se revela qué ids corresponden a pedidos de otros usuarios.
     */
    private Pedido buscarPedidoDelUsuario(Long id, String username) {
        return pedidoRepository.findByIdAndUsuarioUsername(id, username)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido no encontrado"));
    }
}
