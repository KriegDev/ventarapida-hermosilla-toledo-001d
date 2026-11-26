package com.punto_de_venta.service_auth.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.punto_de_venta.service_auth.model.Rol;

/**
 * Acceso a la tabla de roles.
 *
 * Se agregó para la Evaluación Parcial 3: la entidad Rol existía pero no había
 * forma de consultarla, así que nunca se pudo asignar un rol a un usuario.
 */
@Repository
public interface RolRepository extends JpaRepository<Rol, Long> {

    Optional<Rol> findByNombre(String nombre);
}
