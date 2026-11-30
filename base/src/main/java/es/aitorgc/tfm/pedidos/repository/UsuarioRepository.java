package es.aitorgc.tfm.pedidos.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import es.aitorgc.tfm.pedidos.domain.Usuario;
import jakarta.persistence.LockModeType;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsername(String username);

    /**
     * Igual que {@link #findByUsername}, pero bloquea la fila del usuario hasta el final de la
     * transacción ({@code SELECT ... FOR UPDATE}). Si llegan a la vez varias peticiones del mismo
     * usuario, la segunda espera a que termine la primera.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Usuario> findConBloqueoByUsername(String username);
}
