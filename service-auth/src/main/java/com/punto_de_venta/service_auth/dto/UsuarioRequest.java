package com.punto_de_venta.service_auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Datos que llegan al crear o modificar un usuario desde el panel.
 */
@Data
public class UsuarioRequest {

    @NotBlank(message = "El nombre no puede estar vacío")
    @Size(min = 3, max = 15, message = "El nombre debe tener entre 3 y 15 caracteres")
    @Schema(description = "Nombre de usuario", example = "vendedor")
    private String nombreUsuario;

    /**
     * Contraseña en texto plano. Al guardar se cifra con BCrypt.
     * En una modificación puede venir vacía: en ese caso se conserva la actual.
     * La longitud se revisa en el controlador y no con @Size, porque un texto
     * vacío debe significar "no cambiarla" y no dar error.
     */
    @Schema(description = "Contraseña (vacía para no cambiarla)", example = "vendedor123")
    private String contrasena;

    @NotBlank(message = "Debe indicar un rol")
    @Schema(description = "Nombre del rol", example = "Vendedor")
    private String rol;

    /**
     * Estado del usuario. Si no viene, en la creación queda activo y en la
     * modificación se conserva el valor que ya tenía.
     */
    @Schema(description = "Indica si el usuario está activo", example = "true")
    private Boolean activo;
}
