package com.umsa.cotizador.app.data.repository;

import android.app.Activity;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Usuario;

/** Casos de uso de usuarios y roles: login, restauración de sesión y logout. */
public interface UsuarioRepository {
    /** Autentica con Auth0, guarda la sesión y sincroniza el rol desde Supabase. */
    void iniciarSesion(Activity actividad, Callback<Usuario> callback);

    /** Sincroniza la sesión guardada al reabrir la aplicación. */
    void restaurarSesion(Callback<Usuario> callback);

    /** Cierra la sesión de Auth0 y borra la sesión local. */
    void cerrarSesion(Activity actividad, Runnable alTerminar);

    /** true si Auth0 está configurado y el botón de acceso puede habilitarse. */
    boolean proveedorDisponible();

    /** true si hay sesión local iniciada. */
    boolean haySesion();

    /** Rol efectivo guardado tras la última sincronización. */
    String rolActual();
}
