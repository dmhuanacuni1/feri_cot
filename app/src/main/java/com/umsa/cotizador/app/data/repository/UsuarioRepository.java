package com.umsa.cotizador.app.data.repository;

import android.app.Activity;

import androidx.annotation.Nullable;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Usuario;

/** Casos de uso de usuarios, perfil y roles: login directo por rol, restauración y logout. */
public interface UsuarioRepository {
    /** Autentica con Auth0, guarda la sesión y sincroniza el rol desde Supabase. */
    void iniciarSesion(Activity actividad, Callback<Usuario> callback);

    /** Autentica con Auth0 asignando directamente el rol solicitado (Comprador o Vendedor). */
    void iniciarSesion(Activity actividad, @Nullable String rolSolicitado, Callback<Usuario> callback);

    /** Sincroniza la sesión guardada al reabrir la aplicación. */
    void restaurarSesion(Callback<Usuario> callback);

    /** Sincroniza la sesión activa asignando directamente Comprador o Vendedor. */
    void seleccionarRolDirecto(String rolSolicitado, Callback<Usuario> callback);

    /** Actualiza el correo de contacto del usuario autenticado. */
    void actualizarCorreo(String correo, Callback<Usuario> callback);

    /** Cierra la sesión de Auth0 y borra la sesión local. */
    void cerrarSesion(Activity actividad, Runnable alTerminar);

    /** true si Auth0 está configurado y el botón de acceso puede habilitarse. */
    boolean proveedorDisponible();

    /** true si hay sesión local iniciada. */
    boolean haySesion();

    /** Rol efectivo guardado tras la última sincronización. */
    String rolActual();
}
