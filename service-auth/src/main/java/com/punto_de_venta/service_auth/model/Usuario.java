package com.punto_de_venta.service_auth.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "ID autoincremental", example = "1")
    @EqualsAndHashCode.Include
    private Long id;

    @Column(name = "nombre_usuario", unique = true, nullable = false)
    @NotBlank(message = "El nombre no puede estar vacío")
    @Size(min = 3, max = 15, message = "El nombre debe tener entre 3 y 15 caracteres")
    @Schema(description = "Nombre de usuario", example = "Cachupin15", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nombreUsuario;

    @NotBlank(message = "La contraseña no puede estar vacía")
    @Column(name = "contrasena", nullable = false)
    private String contrasena;

    /**
     * Rol del usuario (Administrador, Vendedor, Cliente).
     *
     * Se agregó para la Evaluación Parcial 3: antes el rol existía como entidad
     * suelta pero no estaba conectado a nadie, así que el token JWT viajaba
     * siempre con la lista de roles vacía y el backend no podía restringir nada.
     */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_rol")
    @Schema(description = "Rol asignado al usuario", example = "Administrador")
    private Rol rol;

    /**
     * Indica si el usuario está habilitado en el panel.
     *
     * Se agregó para la Evaluación Parcial 3: el panel permitía "desactivar"
     * usuarios, pero la entidad no tenía el campo y el cambio se perdía.
     * El login NO revisa este valor: un usuario desactivado solo queda marcado.
     */
    @Column(name = "activo")
    @Schema(description = "Indica si el usuario está activo en el panel", example = "true")
    private Boolean activo = true;
}
