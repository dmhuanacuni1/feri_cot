package com.umsa.cotizador.app.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Entidad POJO de public.usuarios para el módulo de usuarios y roles. */
public final class Usuario {
    @NonNull
    private final String id;
    @NonNull
    private final String auth0Sub;
    @Nullable
    private final String correo;
    @NonNull
    private final String rol;
    @NonNull
    private final String estado;

    /** Crea un usuario con todos sus campos. */
    public Usuario(@NonNull String id, @NonNull String auth0Sub, @Nullable String correo,
                   @NonNull String rol, @NonNull String estado) {
        this.id = id == null ? "" : id;
        this.auth0Sub = auth0Sub == null ? "" : auth0Sub;
        this.correo = correo;
        this.rol = Rol.seguro(rol);
        this.estado = estado == null || estado.isEmpty() ? "Activo" : estado;
    }

    /** UUID de public.usuarios. */
    @NonNull
    public String getId() {
        return id;
    }

    /** Identificador único de Auth0 (sub). */
    @NonNull
    public String getAuth0Sub() {
        return auth0Sub;
    }

    /** Correo del perfil de Auth0; puede ser nulo. */
    @Nullable
    public String getCorreo() {
        return correo;
    }

    /** Rol efectivo leído de la base de datos. */
    @NonNull
    public String getRol() {
        return rol;
    }

    /** Activo o Suspendido. */
    @NonNull
    public String getEstado() {
        return estado;
    }
}
