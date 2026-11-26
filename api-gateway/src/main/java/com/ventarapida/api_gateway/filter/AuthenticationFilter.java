package com.ventarapida.api_gateway.filter;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import reactor.core.publisher.Mono;

/**
 * Filtro de autenticación y autorización del API Gateway.
 *
 * Antes este filtro solo revisaba que el token existiera y fuera válido
 * (firma y expiración), pero no miraba los roles. Ahora, además:
 *
 *  1. deja pasar sin token las rutas públicas (login, registro y las lecturas
 *     del catálogo que necesita la tienda para mostrarse a un visitante);
 *  2. exige token en todo lo demás;
 *  3. revisa que el rol que viene dentro del JWT esté autorizado para esa
 *     ruta y ese método HTTP.
 *
 * Los roles se llaman igual que en la base de datos: Administrador, Vendedor
 * y Cliente.
 */
@Component
public class AuthenticationFilter extends AbstractGatewayFilterFactory<AuthenticationFilter.Config> {

    private static final String ADMINISTRADOR = "Administrador";
    private static final String VENDEDOR = "Vendedor";
    private static final String CLIENTE = "Cliente";

    /** Solo el administrador puede tocar el catálogo y la configuración. */
    private static final List<String> SOLO_ADMIN = List.of(ADMINISTRADOR);

    /** Administrador y vendedor atienden el punto de venta. */
    private static final List<String> ADMIN_O_VENDEDOR = List.of(ADMINISTRADOR, VENDEDOR);

    /** Cualquier usuario con sesión iniciada. */
    private static final List<String> CUALQUIER_ROL = List.of(ADMINISTRADOR, VENDEDOR, CLIENTE);

    @Value("${jwt.secret}")
    private String secreto;

    public AuthenticationFilter() {
        super(Config.class);
    }

    public static class Config {
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            String ruta = exchange.getRequest().getURI().getPath();
            HttpMethod metodo = exchange.getRequest().getMethod();

            // El navegador pregunta antes de enviar la petición real y esa
            // pregunta no lleva token, así que hay que dejarla pasar.
            if (HttpMethod.OPTIONS.equals(metodo)) {
                return chain.filter(exchange);
            }

            // La documentación Swagger se consulta sin token.
            if (ruta.contains("/v3/api-docs") || ruta.startsWith("/swagger-ui")) {
                return chain.filter(exchange);
            }

            // Rutas abiertas: solo iniciar sesión y registrar una cuenta.
            // El resto de /auth (por ejemplo la lista de usuarios) sí exige
            // token, porque no corresponde que un visitante vea los usuarios.
            if (ruta.equals("/api/v1/auth/login") || ruta.equals("/api/v1/auth/registrar")) {
                return chain.filter(exchange);
            }

            // Lecturas del catálogo: las necesita la tienda pública, que se
            // ve sin haber iniciado sesión.
            if (esLecturaPublica(ruta, metodo)) {
                return chain.filter(exchange);
            }

            String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return onError(exchange, "Token faltante o formato inválido", HttpStatus.UNAUTHORIZED);
            }

            String token = authHeader.substring(7);
            Claims claims;
            try {
                claims = Jwts.parserBuilder()
                        .setSigningKey(Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8)))
                        .build()
                        .parseClaimsJws(token)
                        .getBody();
            } catch (Exception e) {
                return onError(exchange, "Token inválido o expirado", HttpStatus.UNAUTHORIZED);
            }

            List<String> rolesDelUsuario = leerRoles(claims);
            List<String> rolesPermitidos = rolesRequeridos(ruta, metodo);

            boolean autorizado = rolesDelUsuario.stream().anyMatch(rolesPermitidos::contains);
            if (!autorizado) {
                return onError(exchange, "No tienes permiso para esta acción", HttpStatus.FORBIDDEN);
            }

            return chain.filter(exchange);
        };
    }

    /** Rutas que un visitante sin sesión puede consultar. */
    private boolean esLecturaPublica(String ruta, HttpMethod metodo) {
        if (!HttpMethod.GET.equals(metodo)) {
            return false;
        }
        return ruta.startsWith("/api/v1/productos")
                || ruta.startsWith("/api/v1/categorias")
                || ruta.startsWith("/api/v1/metodos-pago")
                || ruta.startsWith("/api/v1/stock");
    }

    /** Roles que pueden entrar a cada ruta. */
    private List<String> rolesRequeridos(String ruta, HttpMethod metodo) {
        // La administración de usuarios es solo del administrador.
        if (ruta.startsWith("/api/v1/auth")) {
            return SOLO_ADMIN;
        }
        // Crear una orden la puede hacer cualquiera con sesión, incluido un
        // cliente comprando desde la tienda.
        if (ruta.startsWith("/api/v1/ordenes")) {
            return CUALQUIER_ROL;
        }
        if (ruta.startsWith("/api/v1/pago")) {
            return CUALQUIER_ROL;
        }
        if (ruta.startsWith("/api/v1/clientes")) {
            return ADMIN_O_VENDEDOR;
        }
        if (ruta.startsWith("/api/v1/movimiento-inventario") || ruta.startsWith("/api/v1/stock")) {
            return ADMIN_O_VENDEDOR;
        }
        if (ruta.startsWith("/api/v1/productos") || ruta.startsWith("/api/v1/categorias")) {
            return SOLO_ADMIN;
        }
        if (ruta.startsWith("/api/v1/facturas")
                || ruta.startsWith("/api/v1/reportes")
                || ruta.startsWith("/api/v1/proveedores")
                || ruta.startsWith("/api/v1/notificaciones")) {
            return SOLO_ADMIN;
        }
        return CUALQUIER_ROL;
    }

    /** El claim "rol" del token es una lista de textos. */
    @SuppressWarnings("unchecked")
    private List<String> leerRoles(Claims claims) {
        Object valor = claims.get("rol");
        if (valor instanceof List<?>) {
            return ((List<?>) valor).stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .toList();
        }
        return List.of();
    }

    private Mono<Void> onError(ServerWebExchange exchange, String err, HttpStatus httpStatus) {
        exchange.getResponse().setStatusCode(httpStatus);
        exchange.getResponse().getHeaders().add("X-Error-Motivo", err);
        return exchange.getResponse().setComplete();
    }
}
