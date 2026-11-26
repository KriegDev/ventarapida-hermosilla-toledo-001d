package com.punto_de_venta.service_auth.dto;

import com.punto_de_venta.service_auth.model.Rol;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Usuario tal como se devuelve al frontend.
 *
 * Es a propósito un objeto distinto de la entidad: la entidad Usuario lleva la
 * contraseña cifrada y no corresponde enviarla al navegador.
 */
@Data
public class UsuarioDTO {

    @Schema(description = "ID del usuario", example = "1")
    private Long id;

    @Schema(description = "Nombre de usuario", example = "servicios")
    private String nombreUsuario;

    @Schema(description = "Rol asignado", example = "Administrador")
    private Rol rol;

    public UsuarioDTO() {
    }

    public UsuarioDTO(Long id, String nombreUsuario, Rol rol) {
        this.id = id;
        this.nombreUsuario = nombreUsuario;
        this.rol = rol;
    }
}
