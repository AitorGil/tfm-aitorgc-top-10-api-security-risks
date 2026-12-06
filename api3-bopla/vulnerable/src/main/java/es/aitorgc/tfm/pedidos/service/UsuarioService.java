package es.aitorgc.tfm.pedidos.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.aitorgc.tfm.pedidos.domain.Usuario;
import es.aitorgc.tfm.pedidos.dto.UsuarioResponse;
import es.aitorgc.tfm.pedidos.exception.RecursoNoEncontradoException;
import es.aitorgc.tfm.pedidos.repository.UsuarioRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Perfil del usuario autenticado y listado de usuarios para administración. */
@Service
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final ObjectMapper objectMapper;

    public UsuarioService(UsuarioRepository usuarioRepository, ObjectMapper objectMapper) {
        this.usuarioRepository = usuarioRepository;
        this.objectMapper = objectMapper;
    }

    public UsuarioResponse obtenerPerfil(String username) {
        return UsuarioResponse.desde(buscar(username));
    }

    /** Copia sobre el usuario los campos que llegan en el JSON y devuelve el usuario modificado. */
    @Transactional
    public Usuario actualizarPerfil(String username, JsonNode cambios) {
        Usuario usuario = buscar(username);
        // API3 VULNERABLE: Jackson copia sobre la entidad cualquier propiedad del JSON que exista en ella,
        // no solo el nombre y el email (asignación masiva). Con {"rol": "ADMIN"}, el usuario se convierte en
        // administrador. Aunque Usuario no tiene setRol, Jackson escribe en el campo privado, porque tiene getter.
        objectMapper.readerForUpdating(usuario).readValue(cambios);
        return usuario;
    }

    /**
     * Listado paginado de todos los usuarios, ordenado por id. Solo para ADMIN (lo exige {@code SecurityConfig}).
     * La ordenación es fija, para que el cliente no pueda ordenar por campos internos como {@code passwordHash}.
     */
    public Page<UsuarioResponse> listarTodos(Pageable pageable) {
        Pageable conOrdenFijo = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("id"));
        return usuarioRepository.findAll(conOrdenFijo).map(UsuarioResponse::desde);
    }

    private Usuario buscar(String username) {
        return usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }
}
