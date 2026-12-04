package com.punto_de_venta.service_auth.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.punto_de_venta.service_auth.dto.UsuarioDTO;
import com.punto_de_venta.service_auth.dto.UsuarioRequest;
import com.punto_de_venta.service_auth.model.Rol;
import com.punto_de_venta.service_auth.model.Usuario;
import com.punto_de_venta.service_auth.repository.RolRepository;
import com.punto_de_venta.service_auth.repository.UsuarioRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Administración de usuarios y sus roles.
 *
 * Se agregó para la Evaluación Parcial 3: el panel de administración necesitaba
 * listar, crear y modificar usuarios con rol, y el backend solo tenía login y
 * registro. Nunca devuelve la contraseña.
 */
@RestController
@RequestMapping("api/v1/auth/usuarios")
@Tag(name = "Usuarios", description = "Listado, creación y modificación de usuarios con su rol.")
@CrossOrigin(origins = "*")
public class UsuarioController {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private RolRepository rolRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Operation(summary = "Listar usuarios", description = "Devuelve todos los usuarios con su rol, sin contraseñas.")
    @GetMapping
    public List<UsuarioDTO> listar() {
        return usuarioRepository.findAll().stream().map(this::aDTO).toList();
    }

    @Operation(summary = "Buscar un usuario por id")
    @GetMapping("/{id}")
    public ResponseEntity<UsuarioDTO> buscar(@PathVariable Long id) {
        return usuarioRepository.findById(id)
                .map(usuario -> ResponseEntity.ok(aDTO(usuario)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Operation(summary = "Crear un usuario", description = "Cifra la contraseña con BCrypt y asigna el rol indicado.")
    @PostMapping
    public ResponseEntity<Object> crear(@Valid @RequestBody UsuarioRequest peticion) {
        if (usuarioRepository.findByNombreUsuario(peticion.getNombreUsuario()).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("mensaje", "Ese nombre de usuario ya existe."));
        }

        String problemaClave = revisarContrasena(peticion.getContrasena(), true);
        if (problemaClave != null) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", problemaClave));
        }

        Rol rol = rolRepository.findByNombre(peticion.getRol()).orElse(null);
        if (rol == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", "El rol indicado no existe: " + peticion.getRol()));
        }

        Usuario usuario = new Usuario();
        usuario.setNombreUsuario(peticion.getNombreUsuario());
        usuario.setContrasena(passwordEncoder.encode(peticion.getContrasena()));
        usuario.setRol(rol);
        // Si el panel no manda el estado, el usuario nuevo queda activo.
        usuario.setActivo(peticion.getActivo() == null || peticion.getActivo());

        return ResponseEntity.ok(aDTO(usuarioRepository.save(usuario)));
    }

    @Operation(summary = "Actualizar un usuario", description = "Si la contraseña viene vacía, se conserva la actual.")
    @PutMapping("/{id}")
    public ResponseEntity<Object> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioRequest peticion) {

        Usuario usuario = usuarioRepository.findById(id).orElse(null);
        if (usuario == null) {
            return ResponseEntity.notFound().build();
        }

        boolean cambiaElNombre = !usuario.getNombreUsuario().equals(peticion.getNombreUsuario());
        if (cambiaElNombre && usuarioRepository.findByNombreUsuario(peticion.getNombreUsuario()).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("mensaje", "Ese nombre de usuario ya existe."));
        }

        String problemaClave = revisarContrasena(peticion.getContrasena(), false);
        if (problemaClave != null) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", problemaClave));
        }

        Rol rol = rolRepository.findByNombre(peticion.getRol()).orElse(null);
        if (rol == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", "El rol indicado no existe: " + peticion.getRol()));
        }

        usuario.setNombreUsuario(peticion.getNombreUsuario());
        usuario.setRol(rol);

        // El panel manda "activo" al activar o desactivar; si no viene, se
        // conserva el estado actual.
        if (peticion.getActivo() != null) {
            usuario.setActivo(peticion.getActivo());
        }

        if (peticion.getContrasena() != null && !peticion.getContrasena().isBlank()) {
            usuario.setContrasena(passwordEncoder.encode(peticion.getContrasena()));
        }

        return ResponseEntity.ok(aDTO(usuarioRepository.save(usuario)));
    }

    /**
     * Reglas de la contraseña, alineadas con el registro (8 a 15 caracteres).
     * Devuelve el mensaje de error, o null si está bien.
     */
    private String revisarContrasena(String contrasena, boolean obligatoria) {
        boolean vacia = contrasena == null || contrasena.isBlank();
        if (vacia) {
            return obligatoria ? "La contraseña es obligatoria." : null;
        }
        if (contrasena.length() < 8 || contrasena.length() > 15) {
            return "La contraseña debe tener entre 8 y 15 caracteres.";
        }
        return null;
    }

    private UsuarioDTO aDTO(Usuario usuario) {
        // Un usuario antiguo puede tener el campo en null: se muestra activo.
        Boolean activo = usuario.getActivo() == null || usuario.getActivo();
        return new UsuarioDTO(usuario.getId(), usuario.getNombreUsuario(), usuario.getRol(), activo);
    }
}
