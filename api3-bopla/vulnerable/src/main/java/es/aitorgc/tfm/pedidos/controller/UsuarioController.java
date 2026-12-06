package es.aitorgc.tfm.pedidos.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import es.aitorgc.tfm.pedidos.domain.Usuario;
import es.aitorgc.tfm.pedidos.dto.UsuarioResponse;
import es.aitorgc.tfm.pedidos.service.UsuarioService;
import tools.jackson.databind.JsonNode;

/** Perfil del usuario autenticado. Con {@code /me} no hace falta pasar ningún id de usuario. */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/me")
    public UsuarioResponse obtenerPerfil(@AuthenticationPrincipal Jwt jwt) {
        return usuarioService.obtenerPerfil(jwt.getSubject());
    }

    /** Modifica el perfil con los campos que llegan en el JSON y devuelve el usuario modificado. */
    // API3 VULNERABLE: el cuerpo se recibe como un JSON cualquiera, sin un DTO que limite los campos,
    // y la respuesta es la entidad Usuario completa, con el rol y el hash de la contraseña.
    @PutMapping("/me")
    public Usuario actualizarPerfil(@RequestBody JsonNode cambios, @AuthenticationPrincipal Jwt jwt) {
        return usuarioService.actualizarPerfil(jwt.getSubject(), cambios);
    }
}
