package es.aitorgc.tfm.pedidos.config;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jwt.JWT;
import com.nimbusds.jwt.JWTParser;

/**
 * Codificador y decodificador de JWT.
 * El codificador firma los tokens del login con una clave simétrica (HS256); el decodificador
 * procesa el token que llega en cada petición.
 */
@Configuration
public class JwtConfig {

    private final SecretKey clave;

    public JwtConfig(JwtProperties propiedades) {
        this.clave = new SecretKeySpec(propiedades.secreto().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    /** Firma los tokens que se emiten en el login. */
    @Bean
    public JwtEncoder jwtEncoder() {
        return NimbusJwtEncoder.withSecretKey(clave).algorithm(MacAlgorithm.HS256).build();
    }

    /**
     * Lee los tokens recibidos y obtiene sus claims ({@code sub}, {@code rol}, {@code exp}...).
     * Spring Security usa el {@code sub} como usuario autenticado y el {@code rol} para las reglas de acceso.
     */
    @Bean
    public JwtDecoder jwtDecoder() {
        // API2 VULNERABLE: el token solo se decodifica, sin comprobar la firma ni la caducidad.
        // Es lo que hacen muchos filtros JWT escritos a mano: separar el token por los puntos,
        // decodificar el Base64 y fiarse de su contenido. Quien tenga un token puede cambiar su sub
        // o su rol sin conocer la clave, y un token caducado (o sin firma, "alg": "none") sigue valiendo.
        return token -> {
            try {
                JWT jwt = JWTParser.parse(token);
                Map<String, Object> claims = new HashMap<>(jwt.getJWTClaimsSet().getClaims());
                // Las fechas (iat, exp) llegan como Date; Spring Security las espera como Instant
                claims.replaceAll((nombre, valor) -> valor instanceof Date fecha ? fecha.toInstant() : valor);
                return Jwt.withTokenValue(token)
                        .headers(cabecera -> cabecera.putAll(jwt.getHeader().toJSONObject()))
                        .claims(datos -> datos.putAll(claims))
                        .build();
            } catch (ParseException e) {
                // Solo se rechaza lo que ni siquiera tiene formato de JWT
                throw new BadJwtException("El token no tiene formato JWT", e);
            }
        };
    }
}
